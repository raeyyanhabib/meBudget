package com.mebudget.app

import android.content.Context
import com.mebudget.app.data.backup.CsvExporter
import com.mebudget.app.data.backup.CsvImporter
import com.mebudget.app.data.local.CategoryDao
import com.mebudget.app.data.local.DeletedTransactionDao
import com.mebudget.app.data.local.ExchangeRateDao
import com.mebudget.app.data.local.LoanDao
import com.mebudget.app.data.local.MeBudgetDatabase
import com.mebudget.app.data.local.TransactionDao
import com.mebudget.app.data.prefs.SettingsDataStore
import com.mebudget.app.domain.entry.SaveEntryUseCase

/**
 * Manual Dependency Injection container.
 * Uses lazy initialization to keep cold startup fast (~600 ms) and avoid Hilt/Dagger overhead.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val database: MeBudgetDatabase by lazy {
        MeBudgetDatabase.create(appContext)
    }

    val categoryDao: CategoryDao by lazy {
        database.categoryDao()
    }

    val transactionDao: TransactionDao by lazy {
        database.transactionDao()
    }

    val exchangeRateDao: ExchangeRateDao by lazy {
        database.exchangeRateDao()
    }

    val loanDao: LoanDao by lazy {
        database.loanDao()
    }

    val deletedTransactionDao: DeletedTransactionDao by lazy {
        database.deletedTransactionDao()
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val csvExporter: CsvExporter by lazy {
        CsvExporter()
    }

    val csvImporter: CsvImporter by lazy {
        CsvImporter(categoryDao, transactionDao)
    }

    val saveEntryUseCase: SaveEntryUseCase by lazy {
        SaveEntryUseCase(
            settingsReader = settingsDataStore,
            categoryDao = categoryDao,
            transactionDao = transactionDao,
            loanDao = loanDao
        )
    }
}
