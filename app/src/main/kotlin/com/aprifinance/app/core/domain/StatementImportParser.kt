package com.aprifinance.app.core.domain

import com.aprifinance.app.core.model.TransactionType
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipInputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
import org.w3c.dom.Element

data class ImportedRow(
  val dateEpochMillis: Long,
  val type: TransactionType,
  val amountMinor: Long,
  val currencyCode: String,
  val merchant: String,
  val suggestedCategoryKey: String,
  val dedupHash: String,
)

data class ColumnMapping(
  val dateCol: Int,
  val amountCol: Int,
  val merchantCol: Int,
  val currencyCol: Int? = null,
)

object StatementImportParser {
  private val hundred = BigDecimal(100)
  private val dateFormatters = listOf(
    DateTimeFormatter.ISO_LOCAL_DATE,
    DateTimeFormatter.ofPattern("dd.MM.yyyy"),
    DateTimeFormatter.ofPattern("dd/MM/yyyy"),
    DateTimeFormatter.ofPattern("MM/dd/yyyy"),
    DateTimeFormatter.ofPattern("dd-MM-yyyy"),
  )

  fun parseCsvTable(rawCsv: String): List<List<String>> {
    val lines = rawCsv.lines().filter { it.isNotBlank() }
    if (lines.isEmpty()) return emptyList()
    val firstLine = lines.first()
    val delimiter = listOf(';', ',', '\t').maxByOrNull { delim -> firstLine.count { it == delim } } ?: ','

    return lines.map { line -> splitCsvLine(line, delimiter) }
  }

  private fun splitCsvLine(line: String, delimiter: Char): List<String> {
    val cells = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    for (ch in line) {
      when {
        ch == '"' -> inQuotes = !inQuotes
        ch == delimiter && !inQuotes -> {
          cells.add(current.toString().trim())
          current.clear()
        }
        else -> current.append(ch)
      }
    }
    cells.add(current.toString().trim())
    return cells
  }

  fun autoDetectMapping(headers: List<String>): ColumnMapping {
    val lower = headers.map { it.lowercase() }
    val dateCol = lower.indexOfFirst {
      it.contains("date") || it.contains("дата") || it.contains("tarix") || it.contains("time")
    }.takeIf { it >= 0 } ?: 0

    val amountCol = lower.indexOfFirst {
      it.contains("amount") || it.contains("sum") || it.contains("сумма") || it.contains("məbləğ")
    }.takeIf { it >= 0 } ?: minOf(1, (headers.size - 1).coerceAtLeast(0))

    val merchantCol = lower.indexOfFirst {
      it.contains("desc") || it.contains("merch") || it.contains("назв") || it.contains("описан") || it.contains("təsvir") || it.contains("detail")
    }.takeIf { it >= 0 } ?: minOf(2, (headers.size - 1).coerceAtLeast(0))

    val currencyCol = lower.indexOfFirst {
      it.contains("curr") || it.contains("валют") || it.contains("valyuta")
    }.takeIf { it >= 0 }

    return ColumnMapping(
      dateCol = dateCol,
      amountCol = amountCol,
      merchantCol = merchantCol,
      currencyCol = currencyCol,
    )
  }

  fun parseTableRows(
    rows: List<List<String>>,
    mapping: ColumnMapping,
    defaultCurrencyCode: String,
    hasHeader: Boolean = true,
  ): List<ImportedRow> {
    val dataRows = if (hasHeader && rows.size > 1) rows.drop(1) else rows
    val zone = ZoneId.systemDefault()
    val results = mutableListOf<ImportedRow>()

    for (row in dataRows) {
      val rawDate = row.getOrNull(mapping.dateCol).orEmpty()
      val rawAmount = row.getOrNull(mapping.amountCol).orEmpty()
      val merchant = row.getOrNull(mapping.merchantCol).orEmpty().trim()
      val currency = mapping.currencyCol?.let { row.getOrNull(it)?.trim()?.uppercase() }
        ?.takeIf { it.length == 3 } ?: defaultCurrencyCode

      val date = parseDate(rawDate) ?: continue
      val signedMinor = parseSignedMinor(rawAmount) ?: continue
      if (signedMinor == 0L) continue

      val type = if (signedMinor < 0L) TransactionType.EXPENSE else TransactionType.INCOME
      val absMinor = abs(signedMinor)
      val dateMillis = date.atStartOfDay(zone).toInstant().toEpochMilli()
      val catKey = if (type == TransactionType.INCOME) "salary" else ReceiptParser.suggestCategoryKey(merchant)
      val hash = BankNotificationParser.sha256("stmt|$date|$type|$absMinor|$currency|${merchant.lowercase()}")

      results.add(
        ImportedRow(
          dateEpochMillis = dateMillis,
          type = type,
          amountMinor = absMinor,
          currencyCode = currency,
          merchant = merchant.ifBlank { "Statement" },
          suggestedCategoryKey = catKey,
          dedupHash = hash,
        ),
      )
    }
    return results
  }

  private const val MAX_XLSX_ENTRIES = 100
  private const val MAX_XLSX_ENTRY_BYTES = 5 * 1024 * 1024
  private const val MAX_XLSX_TOTAL_BYTES = 15 * 1024 * 1024

  /**
   * Pure-stdlib XLSX reader using ZipInputStream + hardened DOM XML parser (XXE & Zip-Bomb protected).
   */
  fun parseXlsxTable(inputStream: InputStream): List<List<String>> {
    val entries = mutableMapOf<String, ByteArray>()
    var entryCount = 0
    var totalUncompressedBytes = 0L

    ZipInputStream(inputStream).use { zip ->
      var entry = zip.nextEntry
      while (entry != null) {
        entryCount++
        if (entryCount > MAX_XLSX_ENTRIES) {
          throw SecurityException("Too many entries in XLSX archive")
        }
        if (!entry.isDirectory) {
          val buffer = ByteArray(8192)
          val out = ByteArrayOutputStream()
          var entryBytes = 0L
          while (true) {
            val read = zip.read(buffer)
            if (read <= 0) break
            entryBytes += read
            totalUncompressedBytes += read
            if (entryBytes > MAX_XLSX_ENTRY_BYTES || totalUncompressedBytes > MAX_XLSX_TOTAL_BYTES) {
              throw SecurityException("XLSX uncompressed size limit exceeded")
            }
            out.write(buffer, 0, read)
          }
          entries[entry.name] = out.toByteArray()
        }
        zip.closeEntry()
        entry = zip.nextEntry
      }
    }

    val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings) ?: emptyList()
    val sheetEntryName = entries.keys.sorted().firstOrNull {
      it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml")
    } ?: return emptyList()
    val sheetBytes = entries[sheetEntryName] ?: return emptyList()
    return parseWorksheetXml(sheetBytes, sharedStrings)
  }

  private fun createSecureDocumentBuilder(): DocumentBuilder {
    val factory = DocumentBuilderFactory.newInstance().apply {
      try {
        setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
      } catch (_: Exception) {
      }
      try {
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
      } catch (_: Exception) {
      }
      try {
        setFeature("http://xml.org/sax/features/external-general-entities", false)
      } catch (_: Exception) {
      }
      try {
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
      } catch (_: Exception) {
      }
      isXIncludeAware = false
      isExpandEntityReferences = false
    }
    return factory.newDocumentBuilder()
  }

  private fun parseSharedStrings(bytes: ByteArray): List<String> {
    val doc = createSecureDocumentBuilder().parse(bytes.inputStream())
    val siNodes = doc.getElementsByTagName("si")
    val list = ArrayList<String>(siNodes.length)
    for (i in 0 until siNodes.length) {
      val el = siNodes.item(i) as? Element ?: continue
      list.add(el.textContent.orEmpty())
    }
    return list
  }

  private fun parseWorksheetXml(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
    val doc = createSecureDocumentBuilder().parse(bytes.inputStream())
    val rowNodes = doc.getElementsByTagName("row")
    val table = ArrayList<List<String>>(rowNodes.length)
    for (r in 0 until rowNodes.length) {
      val rowEl = rowNodes.item(r) as? Element ?: continue
      val cellNodes = rowEl.getElementsByTagName("c")
      val rowValues = mutableListOf<String>()
      for (c in 0 until cellNodes.length) {
        val cell = cellNodes.item(c) as? Element ?: continue
        val type = cell.getAttribute("t")
        val vNode = cell.getElementsByTagName("v").item(0)
        val raw = vNode?.textContent.orEmpty()
        val resolved = if (type == "s") {
          raw.toIntOrNull()?.let { idx -> sharedStrings.getOrNull(idx) }.orEmpty()
        } else {
          raw
        }
        rowValues.add(resolved.trim())
      }
      if (rowValues.any { it.isNotBlank() }) {
        table.add(rowValues)
      }
    }
    return table
  }

  fun parsePdfText(rawPdfText: String, defaultCurrencyCode: String): List<ImportedRow> {
    val dateRegex = Regex("""(\d{4}-\d{2}-\d{2}|\d{2}[./-]\d{2}[./-]\d{4})""")
    val amountRegex = Regex("""([+-]?\s*\d[\d\s]*[.,]\d{2})""")
    val zone = ZoneId.systemDefault()
    val results = mutableListOf<ImportedRow>()

    for (line in rawPdfText.lines()) {
      val trimmed = line.trim()
      val dateMatch = dateRegex.find(trimmed) ?: continue
      val amountMatch = amountRegex.findAll(trimmed).lastOrNull() ?: continue
      val date = parseDate(dateMatch.value) ?: continue
      val signedMinor = parseSignedMinor(amountMatch.value) ?: continue
      if (signedMinor == 0L) continue

      val merchant = trimmed
        .replace(dateMatch.value, "")
        .replace(amountMatch.value, "")
        .replace(Regex("""\s+"""), " ")
        .trim()
        .ifBlank { "PDF Statement" }
      val type = if (signedMinor < 0L) TransactionType.EXPENSE else TransactionType.INCOME
      val absMinor = abs(signedMinor)
      val hash = BankNotificationParser.sha256("pdf|$date|$type|$absMinor|$defaultCurrencyCode|${merchant.lowercase()}")

      results.add(
        ImportedRow(
          dateEpochMillis = date.atStartOfDay(zone).toInstant().toEpochMilli(),
          type = type,
          amountMinor = absMinor,
          currencyCode = defaultCurrencyCode,
          merchant = merchant,
          suggestedCategoryKey = if (type == TransactionType.INCOME) "salary" else ReceiptParser.suggestCategoryKey(merchant),
          dedupHash = hash,
        ),
      )
    }
    return results
  }

  private fun parseDate(raw: String): LocalDate? {
    val token = raw.trim().take(10)
    for (fmt in dateFormatters) {
      try {
        return LocalDate.parse(token, fmt)
      } catch (_: Exception) {
      }
    }
    return null
  }

  private fun parseSignedMinor(raw: String): Long? {
    val cleaned = raw
      .replace("\u00A0", "")
      .replace(" ", "")
      .replace(',', '.')
      .replace(Regex("[^0-9.+\\-]"), "")
    if (cleaned.isBlank() || cleaned == "-" || cleaned == "+") return null
    return try {
      BigDecimal(cleaned).multiply(hundred).setScale(0, RoundingMode.HALF_UP).toLong()
    } catch (_: NumberFormatException) {
      null
    }
  }
}
