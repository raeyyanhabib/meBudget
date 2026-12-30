package com.mebudget.app.widget

data class PendingWidgetDraft(
    val draftId: String,
    val rawInput: String,
    val titleLine: String,
    val noteLine: String,
    val createdAtMillis: Long
)
