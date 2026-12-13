package com.aprifinance.app.core.domain

import java.math.BigDecimal
import java.math.RoundingMode

data class ParsedReceiptLine(
  val id: Long,
  val name: String,
  val quantity: Double = 1.0,
  val totalMinor: Long,
  val suggestedCategoryKey: String = "groceries",
)

data class ParsedReceipt(
  val merchant: String,
  val totalMinor: Long,
  val lines: List<ParsedReceiptLine>,
  val qrRawValue: String? = null,
)

object ReceiptParser {
  private val hundred = BigDecimal(100)

  private val summarySectionMarkers = listOf(
    "YEKUN MƏBLƏĞ", "YEKUN MEBLEG", "YEKUN", "ÜMUMİ ENDİRİM", "UMUMI ENDIRIM",
    "ƏDV CƏMİ", "EDV CEMI", "ÖDƏNİŞ ÜSULU", "ODENIS USULU", "KARTLA ÖDƏNİLİB", "KARTLA ODENILIB",
    "ÖDƏNİLİB NAĞD", "ODENILIB NAGD", "CƏMİ", "CEMI",
    "ИТОГО", "ИТОГ", "ВСЕГО", "К ОПЛАТЕ", "СКИДКА", "СУММА", "НАЛИЧНЫМИ", "КАРТОЙ", "СДАЧА",
    "TOTAL", "SUBTOTAL", "DISCOUNT", "AMOUNT DUE", "BALANCE DUE", "CHANGE", "CASH", "CARD",
  )

  private val grandTotalKeywords = listOf(
    "YEKUN MƏBLƏĞ", "YEKUN MEBLEG", "YEKUN", "KARTLA ÖDƏNİLİB", "KARTLA ODENILIB",
    "CƏMİ", "CEMI", "ИТОГО", "ИТОГ", "ВСЕГО", "К ОПЛАТЕ", "TOTAL", "AMOUNT DUE", "BALANCE DUE",
  )

  private val excludeFromTotalKeywords = listOf(
    "ENDİRİM", "ENDIRIM", "DISCOUNT", "СКИДКА",
    "ƏDV", "EDV", "VAT", "TAX", "НДС", "SUBTOTAL", "NAĞD", "NAGD", "СДАЧА", "CHANGE",
  )

  private val metadataKeywords = listOf(
    "MƏHSUL ADI", "MEHSUL ADI", "MİQDAR", "MIQDAR", "QİYMƏT", "QIYMET", "TOPLAM",
    "VÖEN", "VOEN", "OBYEKT", "KASSİR", "KASSIR", "SATIŞ ÇEKİ", "SATIS CEKI",
    "ÇEK NÖMRƏSİ", "CEK NOMRESI", "MAĞAZA", "MAGAZA", "TARİX", "TARIX",
    "TEL.", "TEL:", "FİSKAL", "FISKAL", "NKA", "NMQ", "RRN", "NÖVBƏ", "NOVBE",
    "E-KASSA", "QR OXUDUN", "ALINAN", "QAYTARILMASI", "ÜNVANI", "UNVANI",
    "ƏDV 18%", "ƏDV 0%", "EDV 18%", "EDV 0%", "НДС", "КАССА", "ЧЕК", "ИНН",
  )

  private val merchantPrefixRegex = Regex(
    """^(?:Obyektin\s+ad[ıi]|Ma[ğg]aza|Store|Merchant)\s*:\s*(.+)$""",
    RegexOption.IGNORE_CASE,
  )

  private val trailingPriceRegex = Regex("""^(.+?)\s+(\d{1,7}[.,]\d{2})\s*(?:AZN|RUB|USD|EUR|TRY|GBP|KZT|UAH|[₼₽$€₺£])?\s*$""", RegexOption.IGNORE_CASE)
  private val standalonePriceRegex = Regex("""^(\d{1,7}[.,]\d{2})\s*(?:AZN|RUB|USD|EUR|TRY|GBP|KZT|UAH|[₼₽$€₺£])?\s*$""", RegexOption.IGNORE_CASE)
  private val anyMoneyRegex = Regex("""(\d{1,7}[.,]\d{2})""")
  private val qrAmountRegex = Regex("""(?:^|[?&])(?:s|sum|total|amount)=([0-9]+(?:[.,][0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
  private val unitAndTrailingNumbersRegex = Regex(
    """(?:\s+(?:ədəd|eded|əd|kq|kg|qr|gr|lt|l|шт|кг|г|л|pcs|x|\d+(?:[.,]\d+)?))+\s*$""",
    RegexOption.IGNORE_CASE,
  )

  fun parseQrCode(rawQr: String): ParsedReceipt? {
    val match = qrAmountRegex.find(rawQr) ?: return null
    val amountMinor = parseMoneyToMinor(match.groupValues[1]) ?: return null
    if (amountMinor <= 0L) return null
    return ParsedReceipt(
      merchant = "",
      totalMinor = amountMinor,
      lines = listOf(
        ParsedReceiptLine(
          id = 1L,
          name = "Receipt (QR)",
          totalMinor = amountMinor,
          suggestedCategoryKey = "groceries",
        ),
      ),
      qrRawValue = rawQr,
    )
  }

  fun parseOcrText(rawText: String): ParsedReceipt {
    val rawLines = rawText
      .lines()
      .map { it.trim() }
      .filter { it.isNotBlank() }

    val merchant = extractMerchant(rawLines)

    val parsedLines = mutableListOf<ParsedReceiptLine>()
    var explicitTotalMinor: Long? = null
    var inSummarySection = false
    var nextId = 1L
    var index = 0

    while (index < rawLines.size) {
      val line = rawLines[index]
      val upper = line.uppercase()

      if (isSeparatorOrBarcode(line)) {
        index++
        continue
      }

      val isSummaryLine = summarySectionMarkers.any { upper.contains(it) }
      if (isSummaryLine) {
        inSummarySection = true
      }

      if (inSummarySection) {
        val isGrandTotal = grandTotalKeywords.any { upper.contains(it) } &&
          excludeFromTotalKeywords.none { upper.contains(it) }
        if (isGrandTotal) {
          val lastAmount = anyMoneyRegex.findAll(line).lastOrNull()?.groupValues?.get(1)
          val nextStandalone = rawLines.getOrNull(index + 1)?.let {
            standalonePriceRegex.matchEntire(it)?.groupValues?.get(1)
          }
          val candidate = (lastAmount ?: nextStandalone)?.let(::parseMoneyToMinor)
          if (candidate != null && candidate > 0L) {
            explicitTotalMinor = candidate
            if (lastAmount == null && nextStandalone != null) {
              index += 2
              continue
            }
          }
        }
        index++
        continue
      }

      if (metadataKeywords.any { upper.contains(it) }) {
        index++
        continue
      }

      val match = trailingPriceRegex.find(line)
      if (match != null) {
        val rawLeft = match.groupValues[1]
        val itemName = cleanItemName(rawLeft)
        val amountMinor = parseMoneyToMinor(match.groupValues[2])
        if (itemName.isNotBlank() && itemName.any { it.isLetter() } && amountMinor != null && amountMinor > 0L) {
          parsedLines.add(
            ParsedReceiptLine(
              id = nextId++,
              name = itemName,
              totalMinor = amountMinor,
              suggestedCategoryKey = suggestCategoryKey(itemName),
            ),
          )
        }
        index++
        continue
      }

      // 2-line thermal receipt fallback: item name on line i, standalone price on line i + 1
      val nextLine = rawLines.getOrNull(index + 1)
      val nextPriceMatch = nextLine?.let { standalonePriceRegex.matchEntire(it) }
      if (nextPriceMatch != null && line.any { it.isLetter() }) {
        val itemName = cleanItemName(line)
        val amountMinor = parseMoneyToMinor(nextPriceMatch.groupValues[1])
        if (itemName.isNotBlank() && amountMinor != null && amountMinor > 0L) {
          parsedLines.add(
            ParsedReceiptLine(
              id = nextId++,
              name = itemName,
              totalMinor = amountMinor,
              suggestedCategoryKey = suggestCategoryKey(itemName),
            ),
          )
          index += 2
          continue
        }
      }

      index++
    }

    val linesSum = parsedLines.sumOf { it.totalMinor }
    val finalTotal = explicitTotalMinor ?: linesSum

    val finalLines = if (parsedLines.isEmpty() && finalTotal > 0L) {
      listOf(
        ParsedReceiptLine(
          id = 1L,
          name = merchant.ifBlank { "Receipt" },
          totalMinor = finalTotal,
          suggestedCategoryKey = suggestCategoryKey(merchant),
        ),
      )
    } else {
      parsedLines
    }

    return ParsedReceipt(
      merchant = merchant,
      totalMinor = finalTotal,
      lines = finalLines,
    )
  }

  private fun extractMerchant(rawLines: List<String>): String {
    for (line in rawLines) {
      val match = merchantPrefixRegex.find(line)
      if (match != null) {
        val value = match.groupValues[1].trim()
        if (value.isNotBlank()) return value
      }
    }
    return rawLines.firstOrNull { line ->
      val upper = line.uppercase()
      line.length >= 3 &&
        line.any { it.isLetter() } &&
        !anyMoneyRegex.containsMatchIn(line) &&
        !upper.contains("DOĞRU SEÇİM") &&
        !upper.contains("DOGRU SECIM") &&
        metadataKeywords.none { upper.contains(it) }
    }.orEmpty()
  }

  private fun isSeparatorOrBarcode(line: String): Boolean {
    val compact = line.replace(" ", "")
    if (compact.all { it.isDigit() }) return true
    if (compact.all { it in charArrayOf('*', '-', '+', '=', '_', '.') }) return true
    return false
  }

  private fun cleanItemName(raw: String): String {
    var cleaned = raw.trim()
    // Iteratively strip trailing quantity, unit price, and unit tokens (e.g. "ədəd 1.00 9.99")
    var prev: String
    do {
      prev = cleaned
      cleaned = cleaned.replace(unitAndTrailingNumbersRegex, "").trim()
    } while (cleaned != prev)
    return cleaned.trimEnd('-', ':', '.', '*', ' ')
  }

  fun suggestCategoryKey(text: String): String {
    val lower = text.lowercase()
    return when {
      listOf("coffee", "кофе", "latte", "cafe", "кафе", "burger", "pizza", "rest", "ресторан", "tea", "чай", "kofe").any { lower.contains(it) } -> "cafe"
      listOf("taxi", "uber", "bolt", "metro", "метро", "bus", "fuel", "бензин", "azs", "азс", "yanacaq").any { lower.contains(it) } -> "transport"
      listOf("pharm", "аптека", "med", "clinic", "клиника", "лекар", "aptek").any { lower.contains(it) } -> "health"
      listOf("netflix", "spotify", "youtube", "icloud", "apple", "подписк", "abunə").any { lower.contains(it) } -> "subscriptions"
      listOf("zara", "h&m", "nike", "ozon", "wildberries", "shop", "одежд", "geyim").any { lower.contains(it) } -> "shopping"
      else -> "groceries"
    }
  }

  private fun parseMoneyToMinor(raw: String): Long? {
    val normalized = raw.replace(',', '.').trim()
    return try {
      BigDecimal(normalized)
        .multiply(hundred)
        .setScale(0, RoundingMode.HALF_UP)
        .toLong()
    } catch (_: NumberFormatException) {
      null
    }
  }
}
