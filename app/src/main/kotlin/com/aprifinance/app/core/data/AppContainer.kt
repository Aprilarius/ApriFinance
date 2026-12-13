package com.aprifinance.app.core.data

import android.content.Context
import androidx.room.Room
import com.aprifinance.app.core.data.local.ApriFinanceDatabase
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.security.BackupManager

class AppContainer(context: Context) {
  private val appContext = context.applicationContext

  val database: ApriFinanceDatabase by lazy {
    Room.databaseBuilder(
      appContext,
      ApriFinanceDatabase::class.java,
      "aprifinance.db",
    )
      .addMigrations(
        ApriFinanceDatabase.MIGRATION_1_2,
        ApriFinanceDatabase.MIGRATION_2_3,
        ApriFinanceDatabase.MIGRATION_3_4,
        ApriFinanceDatabase.MIGRATION_4_5,
      )
      .build()
  }

  val preferencesRepository: UserPreferencesRepository by lazy {
    UserPreferencesRepository(appContext)
  }

  val financeRepository: FinanceRepository by lazy {
    FinanceRepository(
      database = database,
      preferencesRepository = preferencesRepository,
    )
  }

  val backupManager: BackupManager by lazy {
    BackupManager(
      database = database,
      preferencesRepository = preferencesRepository,
    )
  }
}
