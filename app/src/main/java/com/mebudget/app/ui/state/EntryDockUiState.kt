package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable

@Immutable
data class EntryDockUiState(
    val entryInput: String = "",
    val isListening: Boolean = false,
    val partialVoiceText: String = ""
)
