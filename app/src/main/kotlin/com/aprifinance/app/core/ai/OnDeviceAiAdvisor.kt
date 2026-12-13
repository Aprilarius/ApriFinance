package com.aprifinance.app.core.ai

import com.aprifinance.app.core.domain.AnalyticsSnapshot
import com.aprifinance.app.core.model.CurrencyFormatter
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel

enum class AiSource {
  GEMINI_NANO,
  LOCAL_ENGINE,
}

data class AiInsightResult(
  val text: String,
  val source: AiSource,
)

class OnDeviceAiAdvisor {
  private var model: GenerativeModel? = null

  suspend fun generateInsight(
    snapshot: AnalyticsSnapshot,
    baseCurrencyCode: String,
    isRussian: Boolean,
  ): AiInsightResult {
    val localFallback = buildDeterministicInsight(snapshot, baseCurrencyCode, isRussian)

    return try {
      val client = model ?: Generation.getClient().also { model = it }
      val status = client.checkStatus()
      if (status != FeatureStatus.AVAILABLE) {
        return AiInsightResult(text = localFallback, source = AiSource.LOCAL_ENGINE)
      }

      val prompt = buildPrompt(snapshot, baseCurrencyCode, isRussian)
      val response = client.generateContent(prompt)
      val generated = response.candidates.firstOrNull()?.text?.trim()
      if (!generated.isNullOrBlank()) {
        AiInsightResult(text = generated, source = AiSource.GEMINI_NANO)
      } else {
        AiInsightResult(text = localFallback, source = AiSource.LOCAL_ENGINE)
      }
    } catch (_: Throwable) {
      AiInsightResult(text = localFallback, source = AiSource.LOCAL_ENGINE)
    }
  }

  fun close() {
    try {
      model?.close()
    } catch (_: Throwable) {
    }
    model = null
  }

  private fun buildPrompt(
    snapshot: AnalyticsSnapshot,
    currency: String,
    isRussian: Boolean,
  ): String {
    val exp = CurrencyFormatter.formatMinor(snapshot.totalExpense30dMinor, currency)
    val inc = CurrencyFormatter.formatMinor(snapshot.totalIncome30dMinor, currency)
    val topCat = snapshot.categoryBreakdown.firstOrNull()?.categoryName ?: "-"
    val leaksCount = snapshot.hiddenLeaks.size
    return if (isRussian) {
      "Ты финансовый ассистент. За 30 дней: доходы $inc, расходы $exp, норма сбережений ${snapshot.savingsRatePercent}%, " +
        "главная категория: $topCat, повторяющихся мелких трат: $leaksCount. " +
        "Дай 2 коротких конкретных совета на русском языке (до 45 слов)."
    } else {
      "You are a concise personal finance coach. 30-day summary: income $inc, expenses $exp, " +
        "savings rate ${snapshot.savingsRatePercent}%, top category: $topCat, recurring small leaks: $leaksCount. " +
        "Give 2 short actionable tips in under 45 words."
    }
  }

  private fun buildDeterministicInsight(
    snapshot: AnalyticsSnapshot,
    currency: String,
    isRussian: Boolean,
  ): String {
    if (snapshot.totalExpense30dMinor == 0L && snapshot.totalIncome30dMinor == 0L) {
      return if (isRussian) {
        "Добавьте операции за месяц, чтобы локальный ИИ-движок нашёл скрытые утечки и аномалии."
      } else {
        "Log a few transactions so the local engine can detect hidden leaks and anomalies."
      }
    }

    val topCat = snapshot.categoryBreakdown.firstOrNull()
    val topLeak = snapshot.hiddenLeaks.firstOrNull()
    val anomaly = snapshot.anomalies.firstOrNull()

    return if (isRussian) {
      buildString {
        append("Норма сбережений: ${snapshot.savingsRatePercent}%. ")
        if (topCat != null) {
          val amt = CurrencyFormatter.formatMinor(topCat.totalMinor, currency)
          append("Лидер трат — «${topCat.categoryName}» ($amt). ")
        }
        if (topLeak != null) {
          val leakAmt = CurrencyFormatter.formatMinor(topLeak.totalMinor, currency)
          append("Тихая утечка: ${topLeak.merchant} (${topLeak.occurrencesCount}× за 30 дн. = $leakAmt). ")
        }
        if (anomaly != null) {
          val anomAmt = CurrencyFormatter.formatMinor(anomaly.amountMinor, currency)
          append("Замечена аномалия в «${anomaly.categoryName}»: $anomAmt.")
        }
      }.trim()
    } else {
      buildString {
        append("Savings rate: ${snapshot.savingsRatePercent}%. ")
        if (topCat != null) {
          val amt = CurrencyFormatter.formatMinor(topCat.totalMinor, currency)
          append("Top category: ${topCat.categoryName} ($amt). ")
        }
        if (topLeak != null) {
          val leakAmt = CurrencyFormatter.formatMinor(topLeak.totalMinor, currency)
          append("Frequent leak: ${topLeak.merchant} (${topLeak.occurrencesCount}× in 30d = $leakAmt). ")
        }
        if (anomaly != null) {
          val anomAmt = CurrencyFormatter.formatMinor(anomaly.amountMinor, currency)
          append("Spike in ${anomaly.categoryName}: $anomAmt.")
        }
      }.trim()
    }
  }
}
