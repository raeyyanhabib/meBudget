package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable
import com.mebudget.app.data.local.DeletedTransactionEntity
import com.mebudget.app.data.prefs.UserSettings

@Immutable
data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val categoryCount: Int = 0,
    val recentlyDeletedTransactions: List<DeletedTransactionEntity> = emptyList()
)
