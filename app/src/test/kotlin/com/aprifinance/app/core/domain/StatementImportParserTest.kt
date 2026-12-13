package com.aprifinance.app.core.domain

import com.aprifinance.app.core.model.TransactionType
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class StatementImportParserTest {
  @Test
  fun parsesCsvTableWithAutoDetectedColumns() {
    val csv = """
      Date;Amount;Description;Currency
      2026-12-10;-12.50;Coffee Shop;AZN
      2026-12-11;500.00;Freelance Payout;USD
    """.trimIndent()

    val table = StatementImportParser.parseCsvTable(csv)
    val mapping = StatementImportParser.autoDetectMapping(table.first())
    val rows = StatementImportParser.parseTableRows(table, mapping, "AZN", hasHeader = true)

    assertEquals(2, rows.size)
    assertEquals(TransactionType.EXPENSE, rows[0].type)
    assertEquals(1250L, rows[0].amountMinor)
    assertEquals("AZN", rows[0].currencyCode)
    assertEquals("Coffee Shop", rows[0].merchant)

    assertEquals(TransactionType.INCOME, rows[1].type)
    assertEquals(500_00L, rows[1].amountMinor)
    assertEquals("USD", rows[1].currencyCode)
  }

  @Test
  fun parsesPdfTextLines() {
    val pdfText = """
      10.12.2026 Bravo Market -24.80
      12.12.2026 Salary +1200.00
    """.trimIndent()

    val rows = StatementImportParser.parsePdfText(pdfText, "AZN")
    assertEquals(2, rows.size)
    assertEquals(TransactionType.EXPENSE, rows[0].type)
    assertEquals(2480L, rows[0].amountMinor)
    assertEquals(TransactionType.INCOME, rows[1].type)
    assertEquals(1200_00L, rows[1].amountMinor)
  }

  @Test
  fun rejectsXlsxWithTooManyEntries() {
    val baos = ByteArrayOutputStream()
    ZipOutputStream(baos).use { zip ->
      for (i in 0..105) {
        zip.putNextEntry(ZipEntry("entry_$i.txt"))
        zip.write("x".toByteArray())
        zip.closeEntry()
      }
    }
    assertThrows(SecurityException::class.java) {
      StatementImportParser.parseXlsxTable(baos.toByteArray().inputStream())
    }
  }
}
