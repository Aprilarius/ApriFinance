package com.aprifinance.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ReceiptParserTest {
  @Test
  fun parsesOcrLinesMerchantAndTotal() {
    val raw = """
      BRAVO SUPERMARKET
      Milk 1L 2.40
      Espresso Coffee 4.50
      ИТОГО 6.90
    """.trimIndent()

    val parsed = ReceiptParser.parseOcrText(raw)
    assertEquals("BRAVO SUPERMARKET", parsed.merchant)
    assertEquals(2, parsed.lines.size)
    assertEquals("Milk 1L", parsed.lines[0].name)
    assertEquals(240L, parsed.lines[0].totalMinor)
    assertEquals("groceries", parsed.lines[0].suggestedCategoryKey)
    assertEquals("Espresso Coffee", parsed.lines[1].name)
    assertEquals(450L, parsed.lines[1].totalMinor)
    assertEquals("cafe", parsed.lines[1].suggestedCategoryKey)
    assertEquals(690L, parsed.totalMinor)
  }

  @Test
  fun parsesQrCodeAmount() {
    val qr = "t=20261213T1015&s=45.80&fn=12345"
    val parsed = ReceiptParser.parseQrCode(qr)
    assertNotNull(parsed)
    assertEquals(4580L, parsed!!.totalMinor)
  }

  @Test
  fun parsesTwoLineThermalReceiptItems() {
    val raw = """
      ARAZ MARKET
      Milk 1L
      2.40
      Bread
      1.20
      ИТОГО
      3.60
    """.trimIndent()

    val parsed = ReceiptParser.parseOcrText(raw)
    assertEquals("ARAZ MARKET", parsed.merchant)
    assertEquals(2, parsed.lines.size)
    assertEquals("Milk 1L", parsed.lines[0].name)
    assertEquals(240L, parsed.lines[0].totalMinor)
    assertEquals("Bread", parsed.lines[1].name)
    assertEquals(120L, parsed.lines[1].totalMinor)
    assertEquals(360L, parsed.totalMinor)
  }

  @Test
  fun parsesRealAzerbaijanBravoReceipt() {
    val raw = """
      DOĞRU SEÇİM
      Bravo
      AZƏRBAYCAN SUPERMARKET MMC
      BAKI, AZƏRBAYCAN
      Obyektin adı: BRAVO
      VÖEN: 1403051411
      Məhsul adı Miqdar Qiymət Toplam
      BASSO POMACE 1L. ədəd 1.00 9.99 9.99
      80140139
      ƏDV 18%
      COCA-COLA PL 0.5 LT. ədəd 1.00 1.00 1.00
      54491472
      ƏDV 18%
      MUSTERI PAKETI 31*55 ədəd 1.00 0.07 0.07
      2000000460345
      ƏDV 18%
      NUR ZAVOD COREYI . ədəd 1.00 0.65 0.65
      4760116699999
      ƏDV 0%
      **********************************
      Yekun məbləğ 11.71
      Ümumi endirim 15.20
      + ƏDV 18% =1.68AZN 11.06
      + ƏDV 0% =0.00AZN 0.65
      ƏDV CƏMİ =1.68 AZN
      ÖDƏNİŞ ÜSULU
      KARTLA ÖDƏNİLİB 11.71
      Ödənilib nağd AZN: 0.00
      www.e-kassa.gov.az
    """.trimIndent()

    val parsed = ReceiptParser.parseOcrText(raw)
    assertEquals("BRAVO", parsed.merchant)
    assertEquals(4, parsed.lines.size)
    assertEquals("BASSO POMACE 1L", parsed.lines[0].name)
    assertEquals(999L, parsed.lines[0].totalMinor)
    assertEquals("COCA-COLA PL 0.5 LT", parsed.lines[1].name)
    assertEquals(100L, parsed.lines[1].totalMinor)
    assertEquals("MUSTERI PAKETI 31*55", parsed.lines[2].name)
    assertEquals(7L, parsed.lines[2].totalMinor)
    assertEquals("NUR ZAVOD COREYI", parsed.lines[3].name)
    assertEquals(65L, parsed.lines[3].totalMinor)
    assertEquals(1171L, parsed.totalMinor)
  }
}
