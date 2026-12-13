package com.aprifinance.app.core.security

import androidx.room.withTransaction
import com.aprifinance.app.core.data.local.ApriFinanceDatabase
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.ExchangeRateEntity
import com.aprifinance.app.core.data.local.entity.GoalEntity
import com.aprifinance.app.core.data.local.entity.QuickTemplateEntity
import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.data.local.entity.SplitExpenseEntity
import com.aprifinance.app.core.data.local.entity.SplitGroupEntity
import com.aprifinance.app.core.data.local.entity.SplitMemberEntity
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.model.AccountType
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.model.TransactionSource
import com.aprifinance.app.core.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupPayloadDto(
  val schemaVersion: Int = 1,
  val baseCurrencyCode: String,
  val languageTag: String,
  val safeSpendCycleDay: Int,
  val accounts: List<AccountDto>,
  val categories: List<CategoryDto>,
  val transactions: List<TransactionDto>,
  val quickTemplates: List<QuickTemplateDto>,
  val goals: List<GoalDto>,
  val recurringRules: List<RecurringRuleDto>,
  val splitGroups: List<SplitGroupDto>,
  val splitMembers: List<SplitMemberDto>,
  val splitExpenses: List<SplitExpenseDto>,
  val exchangeRates: List<ExchangeRateDto>,
)

@Serializable data class AccountDto(val id: Long, val name: String, val type: String, val currencyCode: String, val balanceMinor: Long, val includeInSafeToSpend: Boolean, val colorHex: Long, val iconKey: String, val createdAt: Long)
@Serializable data class CategoryDto(val id: Long, val nameEn: String, val nameRu: String, val type: String, val iconKey: String, val colorHex: Long, val monthlyBudgetMinor: Long, val isSystem: Boolean)
@Serializable data class TransactionDto(val id: Long, val accountId: Long, val targetAccountId: Long? = null, val categoryId: Long? = null, val type: String, val amountMinor: Long, val currencyCode: String, val exchangeRateToBase: Double, val baseAmountMinor: Long, val timestamp: Long, val merchant: String, val note: String, val source: String, val dedupHash: String)
@Serializable data class QuickTemplateDto(val id: Long, val title: String, val type: String, val amountMinor: Long, val currencyCode: String, val accountId: Long, val categoryId: Long? = null, val iconKey: String, val usageCount: Int)
@Serializable data class GoalDto(val id: Long, val title: String, val targetAmountMinor: Long, val currentAmountMinor: Long, val currencyCode: String, val deadlineEpochDay: Long? = null, val iconKey: String, val colorHex: Long, val roundUpStepMinor: Long, val incomePercentRule: Int, val monthlyTargetReserveMinor: Long, val isArchived: Boolean, val createdAt: Long)
@Serializable data class RecurringRuleDto(
  val id: Long,
  val title: String,
  val type: String,
  val amountMinor: Long,
  val currencyCode: String,
  val accountId: Long,
  val categoryId: Long? = null,
  val periodUnit: String,
  val nextDueEpochDay: Long,
  val remindDaysBefore: Int,
  val isActive: Boolean,
  val createdAt: Long,
  val reminderMode: String = "DEFAULT",
  val customReminderDaysCsv: String = "7,3,1",
  val iconKey: String = "subscriptions",
  val colorHex: Long = 0xFFD45A1AL,
  val isTrial: Boolean = false,
  val note: String = "",
)
@Serializable data class SplitGroupDto(val id: Long, val name: String, val currencyCode: String, val createdAt: Long)
@Serializable data class SplitMemberDto(val id: Long, val groupId: Long, val name: String, val isMe: Boolean)
@Serializable data class SplitExpenseDto(val id: Long, val groupId: Long, val title: String, val totalMinor: Long, val paidByMemberId: Long, val sharesEncoded: String, val timestamp: Long, val isSettled: Boolean)
@Serializable data class ExchangeRateDto(val currencyCode: String, val ratePerUsd: Double, val updatedAt: Long)

class BackupManager(
  private val database: ApriFinanceDatabase,
  private val preferencesRepository: UserPreferencesRepository,
) {
  private val json = Json { ignoreUnknownKeys = true }

  suspend fun exportEncrypted(password: String): ByteArray = withContext(Dispatchers.IO) {
    val prefs = preferencesRepository.userPreferences.first()
    val payload = BackupPayloadDto(
      baseCurrencyCode = prefs.baseCurrencyCode,
      languageTag = prefs.languageTag,
      safeSpendCycleDay = prefs.safeSpendCycleDay,
      accounts = database.accountDao().getAll().map {
        AccountDto(it.id, it.name, it.type.name, it.currencyCode, it.balanceMinor, it.includeInSafeToSpend, it.colorHex, it.iconKey, it.createdAt)
      },
      categories = database.categoryDao().getAll().map {
        CategoryDto(it.id, it.nameEn, it.nameRu, it.type.name, it.iconKey, it.colorHex, it.monthlyBudgetMinor, it.isSystem)
      },
      transactions = database.transactionDao().getAll().map {
        TransactionDto(it.id, it.accountId, it.targetAccountId, it.categoryId, it.type.name, it.amountMinor, it.currencyCode, it.exchangeRateToBase, it.baseAmountMinor, it.timestamp, it.merchant, it.note, it.source.name, it.dedupHash)
      },
      quickTemplates = database.quickTemplateDao().getAll().map {
        QuickTemplateDto(it.id, it.title, it.type.name, it.amountMinor, it.currencyCode, it.accountId, it.categoryId, it.iconKey, it.usageCount)
      },
      goals = database.goalDao().getAll().map {
        GoalDto(it.id, it.title, it.targetAmountMinor, it.currentAmountMinor, it.currencyCode, it.deadlineEpochDay, it.iconKey, it.colorHex, it.roundUpStepMinor, it.incomePercentRule, it.monthlyTargetReserveMinor, it.isArchived, it.createdAt)
      },
      recurringRules = database.recurringRuleDao().getAll().map {
        RecurringRuleDto(
          id = it.id,
          title = it.title,
          type = it.type.name,
          amountMinor = it.amountMinor,
          currencyCode = it.currencyCode,
          accountId = it.accountId,
          categoryId = it.categoryId,
          periodUnit = it.periodUnit.name,
          nextDueEpochDay = it.nextDueEpochDay,
          remindDaysBefore = it.remindDaysBefore,
          isActive = it.isActive,
          createdAt = it.createdAt,
          reminderMode = it.reminderMode,
          customReminderDaysCsv = it.customReminderDaysCsv,
          iconKey = it.iconKey,
          colorHex = it.colorHex,
          isTrial = it.isTrial,
          note = it.note,
        )
      },
      splitGroups = database.splitDao().getAllGroups().map {
        SplitGroupDto(it.id, it.name, it.currencyCode, it.createdAt)
      },
      splitMembers = database.splitDao().getAllMembers().map {
        SplitMemberDto(it.id, it.groupId, it.name, it.isMe)
      },
      splitExpenses = database.splitDao().getAllExpenses().map {
        SplitExpenseDto(it.id, it.groupId, it.title, it.totalMinor, it.paidByMemberId, it.sharesEncoded, it.timestamp, it.isSettled)
      },
      exchangeRates = database.exchangeRateDao().getAll().map {
        ExchangeRateDto(it.currencyCode, it.ratePerUsd, it.updatedAt)
      },
    )
    val rawBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
    EncryptedBackupCrypto.encrypt(rawBytes, password)
  }

  suspend fun importEncrypted(encryptedBytes: ByteArray, password: String) = withContext(Dispatchers.IO) {
    val rawBytes = EncryptedBackupCrypto.decrypt(encryptedBytes, password)
    val payload = json.decodeFromString<BackupPayloadDto>(rawBytes.toString(Charsets.UTF_8))

    database.withTransaction {
      database.receiptItemDao().deleteAll()
      database.pendingCaptureDao().deleteAll()
      database.splitDao().deleteAllExpenses()
      database.splitDao().deleteAllMembers()
      database.splitDao().deleteAllGroups()
      database.recurringRuleDao().deleteAll()
      database.goalDao().deleteAll()
      database.quickTemplateDao().deleteAll()
      database.transactionDao().deleteAll()
      database.categoryDao().deleteAll()
      database.accountDao().deleteAll()

      payload.accounts.forEach {
        database.accountDao().insert(
          AccountEntity(
            it.id,
            it.name,
            AccountType.entries.firstOrNull { e -> e.name == it.type } ?: AccountType.CARD,
            it.currencyCode,
            it.balanceMinor,
            it.includeInSafeToSpend,
            it.colorHex,
            it.iconKey,
            it.createdAt,
          ),
        )
      }
      database.categoryDao().insertAll(
        payload.categories.map {
          CategoryEntity(
            it.id,
            it.nameEn,
            it.nameRu,
            TransactionType.entries.firstOrNull { e -> e.name == it.type } ?: TransactionType.EXPENSE,
            it.iconKey,
            it.colorHex,
            it.monthlyBudgetMinor,
            it.isSystem,
          )
        },
      )
      payload.transactions.forEach {
        database.transactionDao().insert(
          TransactionEntity(
            it.id,
            it.accountId,
            it.targetAccountId,
            it.categoryId,
            TransactionType.entries.firstOrNull { e -> e.name == it.type } ?: TransactionType.EXPENSE,
            it.amountMinor,
            it.currencyCode,
            it.exchangeRateToBase,
            it.baseAmountMinor,
            it.timestamp,
            it.merchant,
            it.note,
            TransactionSource.entries.firstOrNull { e -> e.name == it.source } ?: TransactionSource.MANUAL,
            it.dedupHash,
          ),
        )
      }
      payload.quickTemplates.forEach {
        database.quickTemplateDao().insert(
          QuickTemplateEntity(
            it.id,
            it.title,
            TransactionType.entries.firstOrNull { e -> e.name == it.type } ?: TransactionType.EXPENSE,
            it.amountMinor,
            it.currencyCode,
            it.accountId,
            it.categoryId,
            it.iconKey,
            it.usageCount,
          ),
        )
      }
      payload.goals.forEach {
        database.goalDao().insert(
          GoalEntity(it.id, it.title, it.targetAmountMinor, it.currentAmountMinor, it.currencyCode, it.deadlineEpochDay, it.iconKey, it.colorHex, it.roundUpStepMinor, it.incomePercentRule, it.monthlyTargetReserveMinor, it.isArchived, it.createdAt),
        )
      }
      payload.recurringRules.forEach {
        database.recurringRuleDao().insert(
          RecurringRuleEntity(
            id = it.id,
            title = it.title,
            type = TransactionType.entries.firstOrNull { e -> e.name == it.type } ?: TransactionType.EXPENSE,
            amountMinor = it.amountMinor,
            currencyCode = it.currencyCode,
            accountId = it.accountId,
            categoryId = it.categoryId,
            periodUnit = RecurrencePeriod.entries.firstOrNull { e -> e.name == it.periodUnit } ?: RecurrencePeriod.MONTHLY,
            nextDueEpochDay = it.nextDueEpochDay,
            remindDaysBefore = it.remindDaysBefore,
            isActive = it.isActive,
            createdAt = it.createdAt,
            reminderMode = it.reminderMode,
            customReminderDaysCsv = it.customReminderDaysCsv,
            iconKey = it.iconKey,
            colorHex = it.colorHex,
            isTrial = it.isTrial,
            note = it.note,
          ),
        )
      }
      payload.splitGroups.forEach {
        database.splitDao().insertGroup(SplitGroupEntity(it.id, it.name, it.currencyCode, it.createdAt))
      }
      database.splitDao().insertMembers(
        payload.splitMembers.map { SplitMemberEntity(it.id, it.groupId, it.name, it.isMe) },
      )
      payload.splitExpenses.forEach {
        database.splitDao().insertExpense(
          SplitExpenseEntity(it.id, it.groupId, it.title, it.totalMinor, it.paidByMemberId, it.sharesEncoded, it.timestamp, it.isSettled),
        )
      }
      database.exchangeRateDao().insertAll(
        payload.exchangeRates.map { ExchangeRateEntity(it.currencyCode, it.ratePerUsd, it.updatedAt) },
      )
    }

    preferencesRepository.setBaseCurrency(payload.baseCurrencyCode)
    preferencesRepository.setLanguageTag(payload.languageTag)
    preferencesRepository.setCycleDay(payload.safeSpendCycleDay)
    preferencesRepository.setOnboardingCompleted(true)
  }
}
