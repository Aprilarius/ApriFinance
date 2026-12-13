package com.aprifinance.app.core.data.repository

import androidx.room.withTransaction
import com.aprifinance.app.core.data.local.ApriFinanceDatabase
import com.aprifinance.app.core.data.local.DefaultSeedData
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.ExchangeRateEntity
import com.aprifinance.app.core.data.local.entity.GoalEntity
import com.aprifinance.app.core.data.local.entity.PendingCaptureEntity
import com.aprifinance.app.core.data.local.entity.QuickTemplateEntity
import com.aprifinance.app.core.data.local.entity.ReceiptItemEntity
import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.data.local.entity.SplitExpenseEntity
import com.aprifinance.app.core.data.local.entity.SplitGroupEntity
import com.aprifinance.app.core.data.local.entity.SplitMemberEntity
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.domain.AutoSaveEngine
import com.aprifinance.app.core.domain.CashFlowForecastEngine
import com.aprifinance.app.core.domain.ImportedRow
import com.aprifinance.app.core.domain.ParsedBankAlert
import com.aprifinance.app.core.domain.ParsedReceiptLine
import com.aprifinance.app.core.domain.SplitSettlementEngine
import com.aprifinance.app.core.model.AccountType
import com.aprifinance.app.core.model.PendingCaptureStatus
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.model.TransactionSource
import com.aprifinance.app.core.model.TransactionType
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.Flow

class FinanceRepository(
  private val database: ApriFinanceDatabase,
  private val preferencesRepository: UserPreferencesRepository,
) {
  private val accountDao = database.accountDao()
  private val categoryDao = database.categoryDao()
  private val transactionDao = database.transactionDao()
  private val quickTemplateDao = database.quickTemplateDao()
  private val exchangeRateDao = database.exchangeRateDao()
  private val goalDao = database.goalDao()
  private val recurringRuleDao = database.recurringRuleDao()
  private val receiptItemDao = database.receiptItemDao()
  private val splitDao = database.splitDao()
  private val pendingCaptureDao = database.pendingCaptureDao()

  fun observeAccounts(): Flow<List<AccountEntity>> = accountDao.observeAll()
  fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()
  fun observeTransactions(): Flow<List<TransactionEntity>> = transactionDao.observeAll()
  fun observeRecentTransactions(limit: Int = 15): Flow<List<TransactionEntity>> =
    transactionDao.observeRecent(limit)

  fun observeTopTemplates(): Flow<List<QuickTemplateEntity>> =
    quickTemplateDao.observeTopTemplates()

  fun observeExchangeRates(): Flow<List<ExchangeRateEntity>> = exchangeRateDao.observeAll()
  fun observeActiveGoals(): Flow<List<GoalEntity>> = goalDao.observeActiveGoals()
  fun observeActiveRecurringRules(): Flow<List<RecurringRuleEntity>> = recurringRuleDao.observeActiveRules()
  fun observeAllRecurringRules(): Flow<List<RecurringRuleEntity>> = recurringRuleDao.observeAllRules()
  fun observeSplitGroups(): Flow<List<SplitGroupEntity>> = splitDao.observeGroups()
  fun observeSplitMembers(groupId: Long): Flow<List<SplitMemberEntity>> = splitDao.observeMembers(groupId)
  fun observeSplitExpenses(groupId: Long): Flow<List<SplitExpenseEntity>> = splitDao.observeExpenses(groupId)
  fun observePendingCaptures(): Flow<List<PendingCaptureEntity>> = pendingCaptureDao.observePending()
  fun observePendingCaptureCount(): Flow<Int> = pendingCaptureDao.observePendingCount()

  fun observeSpentTodayBaseMinor(): Flow<Long> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val startMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val endMillis = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return transactionDao.observeDailyBaseSum(
      type = TransactionType.EXPENSE,
      startOfDayMillis = startMillis,
      endOfDayMillis = endMillis,
    )
  }

  suspend fun ensureSeeded() {
    if (categoryDao.count() == 0) {
      categoryDao.insertAll(DefaultSeedData.categories)
    }
    if (exchangeRateDao.count() == 0) {
      exchangeRateDao.insertAll(DefaultSeedData.exchangeRates)
    }
  }

  suspend fun completeOnboarding(
    languageTag: String,
    baseCurrencyCode: String,
    initialAccountName: String,
    initialBalanceMinor: Long,
  ) {
    ensureSeeded()
    preferencesRepository.setLanguageTag(languageTag)
    preferencesRepository.setBaseCurrency(baseCurrencyCode)

    if (accountDao.count() == 0) {
      accountDao.insert(
        AccountEntity(
          name = initialAccountName.ifBlank { "Main Card" },
          type = AccountType.CARD,
          currencyCode = baseCurrencyCode,
          balanceMinor = initialBalanceMinor,
          includeInSafeToSpend = true,
          colorHex = 0xFFC85A17,
          iconKey = "card",
        ),
      )
    }
    preferencesRepository.setOnboardingCompleted(true)
  }

  suspend fun createAccount(
    name: String,
    type: AccountType,
    currencyCode: String,
    balanceMinor: Long,
    includeInSafeToSpend: Boolean,
  ) {
    val iconKey = when (type) {
      AccountType.CARD -> "card"
      AccountType.CASH -> "cash"
      AccountType.SAVINGS -> "savings"
    }
    val colorHex = when (type) {
      AccountType.CARD -> 0xFFC85A17
      AccountType.CASH -> 0xFF15803D
      AccountType.SAVINGS -> 0xFF2563EB
    }
    accountDao.insert(
      AccountEntity(
        name = name.trim(),
        type = type,
        currencyCode = currencyCode,
        balanceMinor = balanceMinor,
        includeInSafeToSpend = includeInSafeToSpend,
        colorHex = colorHex,
        iconKey = iconKey,
      ),
    )
  }

  suspend fun addTransaction(
    accountId: Long,
    targetAccountId: Long? = null,
    categoryId: Long?,
    type: TransactionType,
    amountMinor: Long,
    baseCurrencyCode: String,
    merchant: String = "",
    note: String = "",
    source: TransactionSource = TransactionSource.MANUAL,
    saveAsTemplate: Boolean = false,
    templateTitle: String = "",
    templateIconKey: String = "other",
  ) {
    if (amountMinor <= 0L) return
    if (type == TransactionType.TRANSFER && (targetAccountId == null || targetAccountId == accountId)) {
      return
    }

    database.withTransaction {
      val sourceAccount = accountDao.getById(accountId) ?: return@withTransaction
      val rates = exchangeRateDao.getAll().associateBy { it.currencyCode }
      val rateToBase = computeRate(sourceAccount.currencyCode, baseCurrencyCode, rates)
      val baseAmountMinor = (amountMinor * rateToBase).roundToLong()

      val transaction = TransactionEntity(
        accountId = accountId,
        targetAccountId = if (type == TransactionType.TRANSFER) targetAccountId else null,
        categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
        type = type,
        amountMinor = amountMinor,
        currencyCode = sourceAccount.currencyCode,
        exchangeRateToBase = rateToBase,
        baseAmountMinor = baseAmountMinor,
        merchant = merchant.trim(),
        note = note.trim(),
        source = source,
      )
      transactionDao.insert(transaction)

      when (type) {
        TransactionType.EXPENSE -> {
          accountDao.adjustBalance(accountId, -amountMinor)
        }
        TransactionType.INCOME -> {
          accountDao.adjustBalance(accountId, amountMinor)
        }
        TransactionType.TRANSFER -> {
          accountDao.adjustBalance(accountId, -amountMinor)
          if (targetAccountId != null && targetAccountId != accountId) {
            val targetAccount = accountDao.getById(targetAccountId)
            if (targetAccount != null) {
              val transferRate = computeRate(
                sourceAccount.currencyCode,
                targetAccount.currencyCode,
                rates,
              )
              val targetDelta = (amountMinor * transferRate).roundToLong()
              accountDao.adjustBalance(targetAccountId, targetDelta)
            }
          }
        }
      }

      if (saveAsTemplate && type != TransactionType.TRANSFER) {
        val title = templateTitle.ifBlank { merchant.ifBlank { "Quick" } }
        quickTemplateDao.insert(
          QuickTemplateEntity(
            title = title,
            type = type,
            amountMinor = amountMinor,
            currencyCode = sourceAccount.currencyCode,
            accountId = accountId,
            categoryId = categoryId,
            iconKey = templateIconKey,
          ),
        )
      }

      // Auto-Save rules on Expense (round-up) and Income (% allocation)
      applyAutoSaveRules(
        type = type,
        amountMinor = amountMinor,
        txCurrencyCode = sourceAccount.currencyCode,
        rates = rates,
      )
    }
  }

  private suspend fun applyAutoSaveRules(
    type: TransactionType,
    amountMinor: Long,
    txCurrencyCode: String,
    rates: Map<String, ExchangeRateEntity>,
  ) {
    val activeGoals = goalDao.getActiveGoals()
    if (type == TransactionType.EXPENSE) {
      activeGoals.filter { it.roundUpStepMinor > 0L }.forEach { goal ->
        val stepInTxCurrency = if (goal.currencyCode.equals(txCurrencyCode, ignoreCase = true)) {
          goal.roundUpStepMinor
        } else {
          val rate = computeRate(goal.currencyCode, txCurrencyCode, rates)
          (goal.roundUpStepMinor * rate).roundToLong().coerceAtLeast(1L)
        }
        val roundUpTx = AutoSaveEngine.computeRoundUpMinor(amountMinor, stepInTxCurrency)
        if (roundUpTx > 0L) {
          val deltaGoal = (roundUpTx * computeRate(txCurrencyCode, goal.currencyCode, rates)).roundToLong()
          if (deltaGoal > 0L) {
            goalDao.adjustCurrentAmount(goal.id, deltaGoal)
          }
        }
      }
    } else if (type == TransactionType.INCOME) {
      activeGoals.filter { it.incomePercentRule > 0 }.forEach { goal ->
        val allocTx = AutoSaveEngine.computeIncomeAllocationMinor(amountMinor, goal.incomePercentRule)
        if (allocTx > 0L) {
          val deltaGoal = (allocTx * computeRate(txCurrencyCode, goal.currencyCode, rates)).roundToLong()
          if (deltaGoal > 0L) {
            goalDao.adjustCurrentAmount(goal.id, deltaGoal)
          }
        }
      }
    }
  }

  suspend fun logTemplate(template: QuickTemplateEntity, baseCurrencyCode: String) {
    addTransaction(
      accountId = template.accountId,
      categoryId = template.categoryId,
      type = template.type,
      amountMinor = template.amountMinor,
      baseCurrencyCode = baseCurrencyCode,
      merchant = template.title,
      source = TransactionSource.MANUAL,
    )
    quickTemplateDao.incrementUsage(template.id)
  }

  suspend fun deleteTransaction(transaction: TransactionEntity) {
    database.withTransaction {
      when (transaction.type) {
        TransactionType.EXPENSE -> {
          accountDao.adjustBalance(transaction.accountId, transaction.amountMinor)
        }
        TransactionType.INCOME -> {
          accountDao.adjustBalance(transaction.accountId, -transaction.amountMinor)
        }
        TransactionType.TRANSFER -> {
          accountDao.adjustBalance(transaction.accountId, transaction.amountMinor)
          val targetId = transaction.targetAccountId
          if (targetId != null && targetId != transaction.accountId) {
            val targetAccount = accountDao.getById(targetId)
            if (targetAccount != null) {
              val rates = exchangeRateDao.getAll().associateBy { it.currencyCode }
              val transferRate = computeRate(
                transaction.currencyCode,
                targetAccount.currencyCode,
                rates,
              )
              val targetDelta = (transaction.amountMinor * transferRate).roundToLong()
              accountDao.adjustBalance(targetId, -targetDelta)
            }
          }
        }
      }
      receiptItemDao.deleteByTransaction(transaction.id)
      transactionDao.delete(transaction)
    }
  }

  suspend fun updateTransaction(
    original: TransactionEntity,
    newAccountId: Long,
    newCategoryId: Long?,
    newAmountMinor: Long,
    newMerchant: String,
    newNote: String,
    baseCurrencyCode: String,
  ) {
    if (newAmountMinor <= 0L) return
    database.withTransaction {
      val rates = exchangeRateDao.getAll().associateBy { it.currencyCode }
      // 1. Reverse original balance effect
      when (original.type) {
        TransactionType.EXPENSE -> accountDao.adjustBalance(original.accountId, original.amountMinor)
        TransactionType.INCOME -> accountDao.adjustBalance(original.accountId, -original.amountMinor)
        TransactionType.TRANSFER -> {
          accountDao.adjustBalance(original.accountId, original.amountMinor)
          val oldTargetId = original.targetAccountId
          if (oldTargetId != null && oldTargetId != original.accountId) {
            val oldTarget = accountDao.getById(oldTargetId)
            if (oldTarget != null) {
              val oldTransferRate = computeRate(original.currencyCode, oldTarget.currencyCode, rates)
              val oldTargetDelta = (original.amountMinor * oldTransferRate).roundToLong()
              accountDao.adjustBalance(oldTargetId, -oldTargetDelta)
            }
          }
        }
      }

      // 2. Apply new balance effect
      val newAccount = accountDao.getById(newAccountId) ?: return@withTransaction
      val newCurrencyCode = newAccount.currencyCode
      val newRateToBase = computeRate(newCurrencyCode, baseCurrencyCode, rates)
      val newBaseAmountMinor = (newAmountMinor * newRateToBase).roundToLong()

      when (original.type) {
        TransactionType.EXPENSE -> accountDao.adjustBalance(newAccountId, -newAmountMinor)
        TransactionType.INCOME -> accountDao.adjustBalance(newAccountId, newAmountMinor)
        TransactionType.TRANSFER -> {
          accountDao.adjustBalance(newAccountId, -newAmountMinor)
          val targetId = original.targetAccountId
          if (targetId != null && targetId != newAccountId) {
            val targetAccount = accountDao.getById(targetId)
            if (targetAccount != null) {
              val transferRate = computeRate(newCurrencyCode, targetAccount.currencyCode, rates)
              val targetDelta = (newAmountMinor * transferRate).roundToLong()
              accountDao.adjustBalance(targetId, targetDelta)
            }
          }
        }
      }

      transactionDao.update(
        original.copy(
          accountId = newAccountId,
          categoryId = newCategoryId,
          amountMinor = newAmountMinor,
          currencyCode = newCurrencyCode,
          exchangeRateToBase = newRateToBase,
          baseAmountMinor = newBaseAmountMinor,
          merchant = newMerchant.trim(),
          note = newNote.trim(),
        ),
      )
    }
  }

  suspend fun updateAccount(account: AccountEntity) {
    if (account.name.isBlank()) return
    accountDao.update(account.copy(name = account.name.trim()))
  }

  suspend fun deleteAccount(account: AccountEntity): Boolean {
    if (accountDao.count() <= 1) return false
    accountDao.delete(account)
    return true
  }

  suspend fun addCustomCategory(
    name: String,
    type: TransactionType,
    iconKey: String,
    colorHex: Long,
  ) {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return
    categoryDao.insert(
      CategoryEntity(
        nameEn = trimmed,
        nameRu = trimmed,
        type = type,
        iconKey = iconKey,
        colorHex = colorHex,
        isSystem = false,
      ),
    )
  }

  suspend fun deleteCustomCategory(category: CategoryEntity) {
    if (category.isSystem) return
    categoryDao.delete(category)
  }

  suspend fun updateExchangeRate(currencyCode: String, ratePerUsd: Double) {
    if (ratePerUsd <= 0.0) return
    exchangeRateDao.upsert(
      ExchangeRateEntity(
        currencyCode = currencyCode.uppercase(),
        ratePerUsd = ratePerUsd,
        updatedAt = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun createGoal(
    title: String,
    targetAmountMinor: Long,
    currencyCode: String,
    deadlineEpochDay: Long?,
    roundUpStepMinor: Long,
    incomePercentRule: Int,
  ) {
    if (title.isBlank() || targetAmountMinor <= 0L) return
    goalDao.insert(
      GoalEntity(
        title = title.trim(),
        targetAmountMinor = targetAmountMinor,
        currencyCode = currencyCode,
        deadlineEpochDay = deadlineEpochDay,
        roundUpStepMinor = roundUpStepMinor,
        incomePercentRule = incomePercentRule,
      ),
    )
  }

  suspend fun contributeToGoal(goalId: Long, deltaMinor: Long) {
    if (deltaMinor <= 0L) return
    goalDao.adjustCurrentAmount(goalId, deltaMinor)
  }

  suspend fun deleteGoal(goal: GoalEntity) {
    goalDao.delete(goal)
  }

  suspend fun createRecurringRule(
    title: String,
    type: TransactionType,
    amountMinor: Long,
    accountId: Long,
    categoryId: Long?,
    periodUnit: RecurrencePeriod,
    nextDueEpochDay: Long,
  ) {
    if (title.isBlank() || amountMinor <= 0L) return
    val account = accountDao.getById(accountId) ?: return
    recurringRuleDao.insert(
      RecurringRuleEntity(
        title = title.trim(),
        type = type,
        amountMinor = amountMinor,
        currencyCode = account.currencyCode,
        accountId = accountId,
        categoryId = categoryId,
        periodUnit = periodUnit,
        nextDueEpochDay = nextDueEpochDay,
      ),
    )
  }

  suspend fun markRecurringPaid(rule: RecurringRuleEntity, baseCurrencyCode: String) {
    database.withTransaction {
      addTransaction(
        accountId = rule.accountId,
        categoryId = rule.categoryId,
        type = rule.type,
        amountMinor = rule.amountMinor,
        baseCurrencyCode = baseCurrencyCode,
        merchant = rule.title,
        note = rule.note,
        source = TransactionSource.MANUAL,
      )
      val today = LocalDate.now()
      val baseDate = maxOf(today, LocalDate.ofEpochDay(rule.nextDueEpochDay))
      val nextDue = CashFlowForecastEngine.advanceDate(baseDate, rule.periodUnit)
      recurringRuleDao.update(
        rule.copy(
          nextDueEpochDay = nextDue.toEpochDay(),
          lastNotifiedDueDay = 0L,
          lastNotifiedOffsetDays = -1,
        ),
      )
    }
  }

  suspend fun upsertRecurringRule(rule: RecurringRuleEntity): Long {
    val account = accountDao.getById(rule.accountId)
    val sanitized = rule.copy(
      title = rule.title.trim(),
      currencyCode = account?.currencyCode ?: rule.currencyCode,
      note = rule.note.trim(),
    )
    return if (sanitized.id == 0L) {
      recurringRuleDao.insert(sanitized)
    } else {
      recurringRuleDao.update(sanitized)
      sanitized.id
    }
  }

  suspend fun toggleRecurringRuleActive(rule: RecurringRuleEntity) {
    recurringRuleDao.update(rule.copy(isActive = !rule.isActive))
  }

  suspend fun markRecurringRulePaidById(ruleId: Long, baseCurrencyCode: String) {
    val rule = recurringRuleDao.getById(ruleId) ?: return
    markRecurringPaid(rule, baseCurrencyCode)
  }

  suspend fun recordSubscriptionNotified(ruleId: Long, dueDay: Long, offsetDays: Int) {
    recurringRuleDao.updateNotificationState(ruleId, dueDay, offsetDays)
  }

  suspend fun deleteRecurringRule(rule: RecurringRuleEntity) {
    recurringRuleDao.delete(rule)
  }

  suspend fun addReceiptTransaction(
    accountId: Long,
    baseCurrencyCode: String,
    merchant: String,
    lines: List<Pair<ParsedReceiptLine, Long?>>,
  ) {
    val totalMinor = lines.sumOf { it.first.totalMinor }
    if (totalMinor <= 0L) return

    database.withTransaction {
      val sourceAccount = accountDao.getById(accountId) ?: return@withTransaction
      val rates = exchangeRateDao.getAll().associateBy { it.currencyCode }
      val rateToBase = computeRate(sourceAccount.currencyCode, baseCurrencyCode, rates)
      val baseAmountMinor = (totalMinor * rateToBase).roundToLong()
      val primaryCategoryId = lines.firstNotNullOfOrNull { it.second }

      val txId = transactionDao.insert(
        TransactionEntity(
          accountId = accountId,
          categoryId = primaryCategoryId,
          type = TransactionType.EXPENSE,
          amountMinor = totalMinor,
          currencyCode = sourceAccount.currencyCode,
          exchangeRateToBase = rateToBase,
          baseAmountMinor = baseAmountMinor,
          merchant = merchant.trim(),
          note = "${lines.size} items",
          source = TransactionSource.RECEIPT,
        ),
      )

      accountDao.adjustBalance(accountId, -totalMinor)

      val itemEntities = lines.map { (line, categoryId) ->
        ReceiptItemEntity(
          transactionId = txId,
          name = line.name,
          quantity = line.quantity,
          totalMinor = line.totalMinor,
          categoryId = categoryId,
        )
      }
      receiptItemDao.insertAll(itemEntities)
      applyAutoSaveRules(
        type = TransactionType.EXPENSE,
        amountMinor = totalMinor,
        txCurrencyCode = sourceAccount.currencyCode,
        rates = rates,
      )
    }
  }

  suspend fun createSplitGroup(
    name: String,
    currencyCode: String,
    memberNames: List<String>,
  ): Long {
    val cleanMembers = memberNames.map { it.trim() }.filter { it.isNotBlank() }
    if (name.isBlank() || cleanMembers.isEmpty()) return 0L
    return database.withTransaction {
      val groupId = splitDao.insertGroup(
        SplitGroupEntity(
          name = name.trim(),
          currencyCode = currencyCode,
        ),
      )
      val entities = cleanMembers.mapIndexed { idx, memberName ->
        SplitMemberEntity(
          groupId = groupId,
          name = memberName,
          isMe = idx == 0,
        )
      }
      splitDao.insertMembers(entities)
      groupId
    }
  }

  suspend fun addSplitExpense(
    groupId: Long,
    title: String,
    totalMinor: Long,
    paidByMemberId: Long,
    shares: Map<Long, Long>,
  ) {
    if (title.isBlank() || totalMinor <= 0L || shares.isEmpty()) return
    splitDao.insertExpense(
      SplitExpenseEntity(
        groupId = groupId,
        title = title.trim(),
        totalMinor = totalMinor,
        paidByMemberId = paidByMemberId,
        sharesEncoded = SplitSettlementEngine.encodeShares(shares),
      ),
    )
  }

  suspend fun addSplitMember(groupId: Long, name: String): Long {
    val clean = name.trim()
    if (clean.isBlank()) return 0L
    return splitDao.insertMember(
      SplitMemberEntity(
        groupId = groupId,
        name = clean,
        isMe = false,
      ),
    )
  }

  suspend fun recordSplitSettlement(
    groupId: Long,
    fromMemberId: Long,
    toMemberId: Long,
    amountMinor: Long,
    title: String,
  ) {
    if (amountMinor <= 0L) return
    splitDao.insertExpense(
      SplitExpenseEntity(
        groupId = groupId,
        title = title,
        totalMinor = amountMinor,
        paidByMemberId = fromMemberId,
        sharesEncoded = SplitSettlementEngine.encodeShares(mapOf(toMemberId to amountMinor)),
      ),
    )
  }

  suspend fun deleteSplitGroup(group: SplitGroupEntity) {
    database.withTransaction {
      splitDao.deleteExpensesByGroup(group.id)
      splitDao.deleteMembersByGroup(group.id)
      splitDao.deleteGroup(group)
    }
  }

  suspend fun deleteSplitExpense(expense: SplitExpenseEntity) {
    splitDao.deleteExpense(expense)
  }

  suspend fun recordPendingCapture(
    packageName: String,
    appLabel: String,
    rawText: String,
    alert: ParsedBankAlert,
  ): Boolean {
    if (pendingCaptureDao.existsByDedupHash(alert.dedupHash) ||
      transactionDao.existsByDedupHash(alert.dedupHash)
    ) {
      return false
    }
    pendingCaptureDao.insert(
      PendingCaptureEntity(
        packageName = packageName,
        appLabel = appLabel,
        rawText = rawText,
        detectedType = alert.type,
        parsedAmountMinor = alert.amountMinor,
        parsedCurrencyCode = alert.currencyCode,
        parsedMerchant = alert.merchant,
        suggestedCategoryKey = alert.suggestedCategoryKey,
        dedupHash = alert.dedupHash,
      ),
    )
    return true
  }

  suspend fun confirmPendingCapture(
    capture: PendingCaptureEntity,
    accountId: Long,
    categoryId: Long?,
    baseCurrencyCode: String,
  ) {
    database.withTransaction {
      val sourceAccount = accountDao.getById(accountId) ?: return@withTransaction
      val rates = exchangeRateDao.getAll().associateBy { it.currencyCode }
      val rateToBase = computeRate(capture.parsedCurrencyCode, baseCurrencyCode, rates)
      val baseAmountMinor = (capture.parsedAmountMinor * rateToBase).roundToLong()

      val accountDelta = if (capture.parsedCurrencyCode.equals(sourceAccount.currencyCode, ignoreCase = true)) {
        capture.parsedAmountMinor
      } else {
        (capture.parsedAmountMinor * computeRate(capture.parsedCurrencyCode, sourceAccount.currencyCode, rates)).roundToLong()
      }

      transactionDao.insert(
        TransactionEntity(
          accountId = accountId,
          categoryId = categoryId,
          type = capture.detectedType,
          amountMinor = accountDelta,
          currencyCode = sourceAccount.currencyCode,
          exchangeRateToBase = computeRate(sourceAccount.currencyCode, baseCurrencyCode, rates),
          baseAmountMinor = baseAmountMinor,
          timestamp = capture.detectedAt,
          merchant = capture.parsedMerchant.ifBlank { capture.appLabel },
          source = TransactionSource.PUSH,
          dedupHash = capture.dedupHash,
        ),
      )

      when (capture.detectedType) {
        TransactionType.EXPENSE -> accountDao.adjustBalance(accountId, -accountDelta)
        TransactionType.INCOME -> accountDao.adjustBalance(accountId, accountDelta)
        TransactionType.TRANSFER -> Unit
      }

      pendingCaptureDao.updateStatus(capture.id, PendingCaptureStatus.CONFIRMED)
      if (capture.detectedType == TransactionType.EXPENSE || capture.detectedType == TransactionType.INCOME) {
        applyAutoSaveRules(
          type = capture.detectedType,
          amountMinor = accountDelta,
          txCurrencyCode = sourceAccount.currencyCode,
          rates = rates,
        )
      }
    }
  }

  suspend fun ignorePendingCapture(captureId: Long) {
    pendingCaptureDao.updateStatus(captureId, PendingCaptureStatus.IGNORED)
  }

  suspend fun importStatementRows(
    accountId: Long,
    baseCurrencyCode: String,
    rows: List<ImportedRow>,
  ): Pair<Int, Int> {
    if (rows.isEmpty()) return 0 to 0
    var imported = 0
    var skipped = 0

    database.withTransaction {
      val account = accountDao.getById(accountId) ?: return@withTransaction
      val rates = exchangeRateDao.getAll().associateBy { it.currencyCode }
      val categories = categoryDao.getAll()

      for (row in rows) {
        if (transactionDao.existsByDedupHash(row.dedupHash)) {
          skipped++
          continue
        }
        val txCurrency = row.currencyCode
        val rateToBase = computeRate(txCurrency, baseCurrencyCode, rates)
        val baseAmountMinor = (row.amountMinor * rateToBase).roundToLong()
        val accountDelta = if (txCurrency.equals(account.currencyCode, ignoreCase = true)) {
          row.amountMinor
        } else {
          (row.amountMinor * computeRate(txCurrency, account.currencyCode, rates)).roundToLong()
        }

        val resolvedCatId = categories.firstOrNull {
          it.type == row.type && it.iconKey == row.suggestedCategoryKey
        }?.id ?: categories.firstOrNull { it.type == row.type }?.id

        transactionDao.insert(
          TransactionEntity(
            accountId = accountId,
            categoryId = resolvedCatId,
            type = row.type,
            amountMinor = accountDelta,
            currencyCode = account.currencyCode,
            exchangeRateToBase = computeRate(account.currencyCode, baseCurrencyCode, rates),
            baseAmountMinor = baseAmountMinor,
            timestamp = row.dateEpochMillis,
            merchant = row.merchant,
            source = TransactionSource.IMPORT,
            dedupHash = row.dedupHash,
          ),
        )

        when (row.type) {
          TransactionType.EXPENSE -> accountDao.adjustBalance(accountId, -accountDelta)
          TransactionType.INCOME -> accountDao.adjustBalance(accountId, accountDelta)
          TransactionType.TRANSFER -> Unit
        }
        imported++
      }
    }
    return imported to skipped
  }

  fun convertToBase(
    amountMinor: Long,
    fromCurrency: String,
    baseCurrency: String,
    rates: List<ExchangeRateEntity>,
  ): Long {
    if (fromCurrency.equals(baseCurrency, ignoreCase = true)) return amountMinor
    val map = rates.associateBy { it.currencyCode }
    val rate = computeRate(fromCurrency, baseCurrency, map)
    return (amountMinor * rate).roundToLong()
  }

  private fun computeRate(
    fromCurrency: String,
    toCurrency: String,
    rates: Map<String, ExchangeRateEntity>,
  ): Double {
    if (fromCurrency.equals(toCurrency, ignoreCase = true)) return 1.0
    val fromUsd = rates[fromCurrency.uppercase()]?.ratePerUsd ?: 1.0
    val toUsd = rates[toCurrency.uppercase()]?.ratePerUsd ?: 1.0
    if (fromUsd <= 0.0) return 1.0
    return toUsd / fromUsd
  }
}
