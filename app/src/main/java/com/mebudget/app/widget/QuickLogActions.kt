package com.mebudget.app.widget

/** Intent action constants and unique PendingIntent request codes for all Quick Log widgets. */
object QuickLogActions {
    const val ACTION_QUICK_LOG_TEXT = "com.mebudget.app.action.QUICK_LOG_TEXT"
    const val ACTION_QUICK_LOG_VOICE = "com.mebudget.app.action.QUICK_LOG_VOICE"
    const val ACTION_WIDGET_CONFIRM = "com.mebudget.app.action.WIDGET_CONFIRM"
    const val ACTION_WIDGET_DISCARD = "com.mebudget.app.action.WIDGET_DISCARD"
    const val EXTRA_DRAFT_ID = "com.mebudget.app.extra.DRAFT_ID"

    const val REQUEST_CODE_TEXT = 1001
    const val REQUEST_CODE_VOICE = 1002
    const val REQUEST_CODE_CONFIRM = 1003
    const val REQUEST_CODE_DISCARD = 1004
}
