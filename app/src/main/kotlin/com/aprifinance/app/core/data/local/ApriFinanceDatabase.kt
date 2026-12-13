package com.aprifinance.app.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aprifinance.app.core.data.local.dao.AccountDao
import com.aprifinance.app.core.data.local.dao.CategoryDao
import com.aprifinance.app.core.data.local.dao.ExchangeRateDao
import com.aprifinance.app.core.data.local.dao.GoalDao
import com.aprifinance.app.core.data.local.dao.PendingCaptureDao
import com.aprifinance.app.core.data.local.dao.QuickTemplateDao
import com.aprifinance.app.core.data.local.dao.ReceiptItemDao
import com.aprifinance.app.core.data.local.dao.RecurringRuleDao
import com.aprifinance.app.core.data.local.dao.SplitDao
import com.aprifinance.app.core.data.local.dao.TransactionDao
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

@Database(
  entities = [
    AccountEntity::class,
    CategoryEntity::class,
    TransactionEntity::class,
    QuickTemplateEntity::class,
    ExchangeRateEntity::class,
    GoalEntity::class,
    RecurringRuleEntity::class,
    ReceiptItemEntity::class,
    SplitGroupEntity::class,
    SplitMemberEntity::class,
    SplitExpenseEntity::class,
    PendingCaptureEntity::class,
  ],
  version = 5,
  exportSchema = false,
)
abstract class ApriFinanceDatabase : RoomDatabase() {
  abstract fun accountDao(): AccountDao
  abstract fun categoryDao(): CategoryDao
  abstract fun transactionDao(): TransactionDao
  abstract fun quickTemplateDao(): QuickTemplateDao
  abstract fun exchangeRateDao(): ExchangeRateDao
  abstract fun goalDao(): GoalDao
  abstract fun recurringRuleDao(): RecurringRuleDao
  abstract fun receiptItemDao(): ReceiptItemDao
  abstract fun splitDao(): SplitDao
  abstract fun pendingCaptureDao(): PendingCaptureDao

  companion object {
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `savings_goals` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `title` TEXT NOT NULL,
            `targetAmountMinor` INTEGER NOT NULL,
            `currentAmountMinor` INTEGER NOT NULL,
            `currencyCode` TEXT NOT NULL,
            `deadlineEpochDay` INTEGER,
            `iconKey` TEXT NOT NULL,
            `colorHex` INTEGER NOT NULL,
            `roundUpStepMinor` INTEGER NOT NULL,
            `incomePercentRule` INTEGER NOT NULL,
            `monthlyTargetReserveMinor` INTEGER NOT NULL,
            `isArchived` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `recurring_rules` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `title` TEXT NOT NULL,
            `type` TEXT NOT NULL,
            `amountMinor` INTEGER NOT NULL,
            `currencyCode` TEXT NOT NULL,
            `accountId` INTEGER NOT NULL,
            `categoryId` INTEGER,
            `periodUnit` TEXT NOT NULL,
            `nextDueEpochDay` INTEGER NOT NULL,
            `remindDaysBefore` INTEGER NOT NULL,
            `isActive` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
      }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `receipt_items` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `transactionId` INTEGER NOT NULL,
            `name` TEXT NOT NULL,
            `quantity` REAL NOT NULL,
            `totalMinor` INTEGER NOT NULL,
            `categoryId` INTEGER
          )
          """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_receipt_items_transactionId` ON `receipt_items` (`transactionId`)")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `split_groups` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `name` TEXT NOT NULL,
            `currencyCode` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `split_members` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `groupId` INTEGER NOT NULL,
            `name` TEXT NOT NULL,
            `isMe` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_split_members_groupId` ON `split_members` (`groupId`)")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `split_expenses` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `groupId` INTEGER NOT NULL,
            `title` TEXT NOT NULL,
            `totalMinor` INTEGER NOT NULL,
            `paidByMemberId` INTEGER NOT NULL,
            `sharesEncoded` TEXT NOT NULL,
            `timestamp` INTEGER NOT NULL,
            `isSettled` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_split_expenses_groupId` ON `split_expenses` (`groupId`)")
      }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `pending_captures` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `packageName` TEXT NOT NULL,
            `appLabel` TEXT NOT NULL,
            `rawText` TEXT NOT NULL,
            `detectedType` TEXT NOT NULL,
            `parsedAmountMinor` INTEGER NOT NULL,
            `parsedCurrencyCode` TEXT NOT NULL,
            `parsedMerchant` TEXT NOT NULL,
            `suggestedCategoryKey` TEXT NOT NULL,
            `dedupHash` TEXT NOT NULL,
            `detectedAt` INTEGER NOT NULL,
            `status` TEXT NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_captures_status` ON `pending_captures` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_captures_dedupHash` ON `pending_captures` (`dedupHash`)")
      }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `recurring_rules` ADD COLUMN `reminderMode` TEXT NOT NULL DEFAULT 'DEFAULT'")
        db.execSQL("ALTER TABLE `recurring_rules` ADD COLUMN `customReminderDaysCsv` TEXT NOT NULL DEFAULT '7,3,1'")
        db.execSQL("ALTER TABLE `recurring_rules` ADD COLUMN `iconKey` TEXT NOT NULL DEFAULT 'subscriptions'")
        db.execSQL("ALTER TABLE `recurring_rules` ADD COLUMN `colorHex` INTEGER NOT NULL DEFAULT 4292106778")
        db.execSQL("ALTER TABLE `recurring_rules` ADD COLUMN `isTrial` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `recurring_rules` ADD COLUMN `note` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `recurring_rules` ADD COLUMN `lastNotifiedDueDay` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `recurring_rules` ADD COLUMN `lastNotifiedOffsetDays` INTEGER NOT NULL DEFAULT -1")
      }
    }
  }
}
