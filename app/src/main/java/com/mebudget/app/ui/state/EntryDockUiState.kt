package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable

/** Live typing and voice capture state scoped strictly to the bottom [QuickEntryDock]. */
@Immutable
data class EntryDockUiState(
    val entryInput: String = "",
    val isListening: Boolean = false,
    val partialVoiceText: String = ""
)
