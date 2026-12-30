package com.mebudget.app.widget

/** Single pending entry displayed on all Quick Log widgets while awaiting tick/cross confirmation. */
data class PendingWidgetDraft(
    val draftId: String,
    val rawInput: String,
    val titleLine: String,
    val noteLine: String,
    val createdAtMillis: Long
)
