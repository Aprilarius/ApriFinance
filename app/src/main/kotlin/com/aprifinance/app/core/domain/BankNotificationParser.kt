package com.aprifinance.app.core.domain

import com.aprifinance.app.core.model.SupportedCurrency
import com.aprifinance.app.core.model.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest

data class ParsedBankAlert(
  val type: TransactionType,
  val amountMinor: Long,
  val currencyCode: String,
  val merchant: String,
  val suggestedCategoryKey: String,
  val dedupHash: String,
)

object BankNotificationParser {
  private val hundred = BigDecimal(100)

  private val incomeKeywords = listOf(
    "пополнение", "зачисление", "перевод от", "возврат", "зарплата",
    "mədaxil", "daxil", "qaytarılma",
    "received", "credited", "deposit", "refund", "salary", "cashback",
  )

  private val expenseKeywords = listOf(
    "покупка", "списание", "оплата", "снятие", "перевод",
    "ödəniş", "çıxarış", "xərc",
    "spent", "purchase", "paid", "payment", "debited", "withdrawn", "pos",
  )

  private val amountWithCurrencyRegex = Regex(
    """([+-]?\s*(?:[₼₽$€₺£₸₴]\s*)?\d[\d\s\u00A0]*(?:[.,]\d{1,2})?\s*(?:AZN|RUB|USD|EUR|TRY|GBP|KZT|UAH|[₼₽$€₺£₸₴])?)""",
    RegexOption.IGNORE_CASE,
  )

  private val currencyTokenMap = mapOf(
    "₼" to "AZN", "AZN" to "AZN", "MANAT" to "AZN",
    "₽" to "RUB", "RUB" to "RUB", "РУБ" to "RUB",
    "$" to "USD", "USD" to "USD",
    "€" to "EUR", "EUR" to "EUR",
    "₺" to "TRY", "TRY" to "TRY",
    "£" to "GBP", "GBP" to "GBP",
    "₸" to "KZT", "KZT" to "KZT",
    "₴" to "UAH", "UAH" to "UAH",
  )

  fun parse(
    rawText: String,
    defaultCurrencyCode: String,
    timestampBucket: Long = 0L,
  ): ParsedBankAlert? {
    val text = rawText.trim()
    if (text.isBlank()) return null

    val lower = text.lowercase()
    val isIncome = incomeKeywords.any { lower.contains(it) }
    val isExpense = expenseKeywords.any { lower.contains(it) }
    val type = when {
      isIncome && !isExpense -> TransactionType.INCOME
      isExpense -> TransactionType.EXPENSE
      else -> TransactionType.EXPENSE
    }

    val match = amountWithCurrencyRegex.findAll(text)
      .firstOrNull { candidate ->
        val raw = candidate.value
        val digits = raw.filter { it.isDigit() }
        // Avoid matching 4-digit card last4 like "*1234" unless it has a currency or decimal
        val hasCurrency = currencyTokenMap.keys.any { raw.contains(it, ignoreCase = true) }
        val hasDecimal = raw.contains('.') || raw.contains(',')
        digits.isNotEmpty() && (hasCurrency || hasDecimal || digits.length != 4)
      } ?: return null

    val rawMatch = match.value
    val currency = detectCurrency(rawMatch, text) ?: SupportedCurrency.fromCode(defaultCurrencyCode).code
    val amountMinor = parseAmountToMinor(rawMatch) ?: return null
    if (amountMinor <= 0L) return null

    val merchant = extractMerchant(text, rawMatch)
    val categoryKey = if (type == TransactionType.INCOME) "salary" else ReceiptParser.suggestCategoryKey(merchant.ifBlank { text })
    val dedupHash = sha256("push|$type|$amountMinor|$currency|$merchant|$timestampBucket")

    return ParsedBankAlert(
      type = type,
      amountMinor = amountMinor,
      currencyCode = currency,
      merchant = merchant,
      suggestedCategoryKey = categoryKey,
      dedupHash = dedupHash,
    )
  }

  private fun detectCurrency(snippet: String, fullText: String): String? {
    for ((token, code) in currencyTokenMap) {
      if (snippet.contains(token, ignoreCase = true)) return code
    }
    for ((token, code) in currencyTokenMap) {
      if (fullText.contains(token, ignoreCase = true)) return code
    }
    return null
  }

  private fun parseAmountToMinor(snippet: String): Long? {
    val cleaned = snippet
      .replace("\u00A0", "")
      .replace(" ", "")
      .replace(Regex("[^0-9.,]"), "")
      .replace(',', '.')
    if (cleaned.isBlank()) return null
    return try {
      BigDecimal(cleaned).multiply(hundred).setScale(0, RoundingMode.HALF_UP).toLong()
    } catch (_: NumberFormatException) {
      null
    }
  }

  private fun extractMerchant(fullText: String, amountSnippet: String): String {
    val withoutAmount = fullText.replace(amountSnippet, " ")
      .replace(Regex("""\*\d{4}"""), " ")
      .replace(Regex("""\b(Баланс|Balance|Balans|Доступно|Available)\b.*""", RegexOption.IGNORE_CASE), "")
      .replace(Regex("""\s+"""), " ")
      .trim()
      .trim('-', ':', ';', ',')

    val keywords = (incomeKeywords + expenseKeywords).sortedByDescending { it.length }
    var cleaned = withoutAmount
    for (kw in keywords) {
      cleaned = cleaned.replace(Regex("""(?i)\b${Regex.escape(kw)}\b"""), "").trim()
    }
    return cleaned.take(48).trim('-', ':', ';', ',', ' ')
  }

  internal fun sha256(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }.take(24)
  }
}
