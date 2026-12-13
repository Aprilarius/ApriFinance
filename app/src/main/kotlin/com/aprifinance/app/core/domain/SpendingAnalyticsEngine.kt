package com.aprifinance.app.core.domain

import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.model.TransactionType
import kotlin.math.max

data class CategorySpendSummary(
  val categoryId: Long?,
  val categoryName: String,
  val colorHex: Long,
  val totalMinor: Long,
  val sharePercent: Float,
)

data class SpendingAnomaly(
  val transactionId: Long,
  val merchant: String,
  val categoryName: String,
  val amountMinor: Long,
  val categoryAverageMinor: Long,
  val multiplier: Double,
)

data class HiddenLeak(
  val merchant: String,
  val occurrencesCount: Int,
  val totalMinor: Long,
  val averageMinor: Long,
)

data class AnalyticsSnapshot(
  val totalExpense30dMinor: Long,
  val totalIncome30dMinor: Long,
  val savingsRatePercent: Int,
  val projectedMonthEndExpenseMinor: Long,
  val categoryBreakdown: List<CategorySpendSummary>,
  val anomalies: List<SpendingAnomaly>,
  val hiddenLeaks: List<HiddenLeak>,
)

object SpendingAnalyticsEngine {
  private const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L

  fun analyze(
    transactions: List<TransactionEntity>,
    categories: Map<Long, CategoryEntity>,
    isRussian: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ): AnalyticsSnapshot {
    val cutoff = nowMillis - THIRTY_DAYS_MS
    val recent = transactions.filter { it.timestamp >= cutoff }

    val expenses = recent.filter { it.type == TransactionType.EXPENSE }
    val incomes = recent.filter { it.type == TransactionType.INCOME }

    val totalExpense = expenses.sumOf { it.baseAmountMinor }
    val totalIncome = incomes.sumOf { it.baseAmountMinor }

    val savingsRate = if (totalIncome > 0L) {
      (((totalIncome - totalExpense).toDouble() / totalIncome.toDouble()) * 100.0)
        .toInt()
        .coerceIn(-100, 100)
    } else {
      0
    }

    val breakdown = expenses
      .groupBy { it.categoryId }
      .map { (catId, list) ->
        val cat = catId?.let { categories[it] }
        val sum = list.sumOf { it.baseAmountMinor }
        val share = if (totalExpense > 0L) (sum.toFloat() / totalExpense.toFloat()) else 0f
        CategorySpendSummary(
          categoryId = catId,
          categoryName = cat?.displayName(isRussian) ?: if (isRussian) "Другое" else "Other",
          colorHex = cat?.colorHex ?: 0xFF64748B,
          totalMinor = sum,
          sharePercent = share,
        )
      }
      .sortedByDescending { it.totalMinor }

    // Detect anomalies: single expense >= 2.0x category average when category has >= 3 expenses
    val anomalies = mutableListOf<SpendingAnomaly>()
    expenses.groupBy { it.categoryId }.forEach { (catId, list) ->
      if (list.size >= 3) {
        val avg = list.sumOf { it.baseAmountMinor } / list.size.toLong()
        if (avg > 0L) {
          val catName = catId?.let { categories[it]?.displayName(isRussian) }
            ?: if (isRussian) "Другое" else "Other"
          list.filter { it.baseAmountMinor >= avg * 2L && it.baseAmountMinor >= 500L }
            .forEach { tx ->
              anomalies.add(
                SpendingAnomaly(
                  transactionId = tx.id,
                  merchant = tx.merchant.ifBlank { catName },
                  categoryName = catName,
                  amountMinor = tx.baseAmountMinor,
                  categoryAverageMinor = avg,
                  multiplier = tx.baseAmountMinor.toDouble() / avg.toDouble(),
                ),
              )
            }
        }
      }
    }

    // Detect hidden leaks: frequent small/medium spends at the same merchant (>= 3 times in 30d)
    val hiddenLeaks = expenses
      .filter { it.merchant.isNotBlank() }
      .groupBy { it.merchant.trim().lowercase() }
      .mapNotNull { (_, list) ->
        if (list.size >= 3) {
          val sum = list.sumOf { it.baseAmountMinor }
          HiddenLeak(
            merchant = list.first().merchant.trim(),
            occurrencesCount = list.size,
            totalMinor = sum,
            averageMinor = max(1L, sum / list.size.toLong()),
          )
        } else {
          null
        }
      }
      .sortedByDescending { it.totalMinor }

    return AnalyticsSnapshot(
      totalExpense30dMinor = totalExpense,
      totalIncome30dMinor = totalIncome,
      savingsRatePercent = savingsRate,
      projectedMonthEndExpenseMinor = totalExpense,
      categoryBreakdown = breakdown,
      anomalies = anomalies.sortedByDescending { it.amountMinor }.take(5),
      hiddenLeaks = hiddenLeaks.take(5),
    )
  }
}
