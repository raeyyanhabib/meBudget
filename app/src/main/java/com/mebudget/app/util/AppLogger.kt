package com.mebudget.app.util

import android.util.Log

/**
 * Lightweight local Logcat logger for tracing user actions and diagnostics.
 * Strictly local — zero network calls, zero file writes.
 */
object AppLogger {
    private const val TAG = "meBudget"

    fun action(name: String, details: String = "") {
        val message = if (details.isBlank()) "ACTION: $name" else "ACTION: $name | $details"
        Log.d(TAG, message)
    }

    fun warn(message: String) {
        Log.w(TAG, message)
    }

    fun error(message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.e(TAG, message, throwable)
        } else {
            Log.e(TAG, message)
        }
    }
}
