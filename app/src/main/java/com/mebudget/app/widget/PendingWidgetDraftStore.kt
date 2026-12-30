package com.mebudget.app.widget

import android.content.Context

/**
 * Persists a single pending widget confirmation draft across process restarts.
 * Uses synchronized atomic read-and-clear on confirm so double-tapping tick never saves twice.
 */
object PendingWidgetDraftStore {
    private const val PREFS_NAME = "mebudget_widget_draft"
    private const val KEY_ID = "draft_id"
    private const val KEY_RAW = "raw_input"
    private const val KEY_TITLE = "title_line"
    private const val KEY_NOTE = "note_line"
    private const val KEY_CREATED = "created_at"

    private val lock = Any()

    fun save(context: Context, draft: PendingWidgetDraft) {
        synchronized(lock) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ID, draft.draftId)
                .putString(KEY_RAW, draft.rawInput)
                .putString(KEY_TITLE, draft.titleLine)
                .putString(KEY_NOTE, draft.noteLine)
                .putLong(KEY_CREATED, draft.createdAtMillis)
                .commit()
        }
    }

    fun get(context: Context): PendingWidgetDraft? {
        synchronized(lock) {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val id = prefs.getString(KEY_ID, null) ?: return null
            val raw = prefs.getString(KEY_RAW, null) ?: return null
            return PendingWidgetDraft(
                draftId = id,
                rawInput = raw,
                titleLine = prefs.getString(KEY_TITLE, null).orEmpty(),
                noteLine = prefs.getString(KEY_NOTE, null).orEmpty(),
                createdAtMillis = prefs.getLong(KEY_CREATED, 0L)
            )
        }
    }

    fun clear(context: Context) {
        synchronized(lock) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
    }

    fun consumeIfMatching(context: Context, draftId: String): PendingWidgetDraft? {
        synchronized(lock) {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val storedId = prefs.getString(KEY_ID, null) ?: return null
            if (storedId != draftId) return null
            val raw = prefs.getString(KEY_RAW, null) ?: return null
            val draft = PendingWidgetDraft(
                draftId = storedId,
                rawInput = raw,
                titleLine = prefs.getString(KEY_TITLE, null).orEmpty(),
                noteLine = prefs.getString(KEY_NOTE, null).orEmpty(),
                createdAtMillis = prefs.getLong(KEY_CREATED, 0L)
            )
            prefs.edit().clear().commit()
            return draft
        }
    }
}
