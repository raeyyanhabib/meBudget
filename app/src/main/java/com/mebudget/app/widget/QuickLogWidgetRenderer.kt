package com.mebudget.app.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.widget.RemoteViews
import com.mebudget.app.R
import com.mebudget.app.data.prefs.AppThemeMode
import com.mebudget.app.data.prefs.UserSettings

/**
 * Builds static 4x2 Quick Log [RemoteViews].
 * Never renders amounts, totals, categories, history, or any saved data.
 * Uses API 31+ light/night ColorStateList overloads so rounded drawables retain corners.
 */
object QuickLogWidgetRenderer {

    private const val LIGHT_SURFACE = 0xFFF8F4EC.toInt()
    private const val LIGHT_FIELD = 0xFFFCF9F4.toInt()
    private const val LIGHT_HINT = 0xFF756256.toInt()
    private const val LIGHT_MIC_BG = 0xFF7C5A43.toInt()
    private const val LIGHT_MIC_ICON = 0xFFFCF9F4.toInt()

    private const val DARK_SURFACE = 0xFF1E1A17.toInt()
    private const val DARK_FIELD = 0xFF26201C.toInt()
    private const val DARK_HINT = 0xFFC2B2A3.toInt()
    private const val DARK_MIC_BG = 0xFFC8A98E.toInt()
    private const val DARK_MIC_ICON = 0xFF2B1B10.toInt()

    fun build(context: Context, settings: UserSettings): RemoteViews {
        val localized = WidgetLocaleHelper.createLocalizedContext(context, settings.uiLanguageTag)
        val isRtl = WidgetLocaleHelper.isRtl(settings.uiLanguageTag)
        val layoutId = if (isRtl) R.layout.widget_quick_log_rtl else R.layout.widget_quick_log
        val views = RemoteViews(context.packageName, layoutId)

        val addExpenseText = localized.getString(R.string.widget_add_expense)
        val addExpenseCd = localized.getString(R.string.widget_add_expense_cd)
        val voiceCd = localized.getString(R.string.widget_voice_cd)

        views.setTextViewText(R.id.widget_text_button, addExpenseText)
        views.setContentDescription(R.id.widget_text_button, addExpenseCd)
        views.setContentDescription(R.id.widget_mic_button, voiceCd)

        val (surfaceLight, surfaceDark) = resolvePair(settings.themeMode, LIGHT_SURFACE, DARK_SURFACE)
        val (fieldLight, fieldDark) = resolvePair(settings.themeMode, LIGHT_FIELD, DARK_FIELD)
        val (hintLight, hintDark) = resolvePair(settings.themeMode, LIGHT_HINT, DARK_HINT)
        val (micBgLight, micBgDark) = resolvePair(settings.themeMode, LIGHT_MIC_BG, DARK_MIC_BG)
        val (micIconLight, micIconDark) = resolvePair(settings.themeMode, LIGHT_MIC_ICON, DARK_MIC_ICON)

        views.setColorStateList(
            R.id.widget_root,
            "setBackgroundTintList",
            ColorStateList.valueOf(surfaceLight),
            ColorStateList.valueOf(surfaceDark)
        )
        views.setColorStateList(
            R.id.widget_text_button,
            "setBackgroundTintList",
            ColorStateList.valueOf(fieldLight),
            ColorStateList.valueOf(fieldDark)
        )
        views.setColorStateList(
            R.id.widget_text_button,
            "setTextColor",
            ColorStateList.valueOf(hintLight),
            ColorStateList.valueOf(hintDark)
        )
        views.setColorStateList(
            R.id.widget_mic_button,
            "setBackgroundTintList",
            ColorStateList.valueOf(micBgLight),
            ColorStateList.valueOf(micBgDark)
        )
        views.setColorStateList(
            R.id.widget_mic_button,
            "setImageTintList",
            ColorStateList.valueOf(micIconLight),
            ColorStateList.valueOf(micIconDark)
        )

        views.setOnClickPendingIntent(
            R.id.widget_text_button,
            createLaunchIntent(
                context = context,
                action = QuickLogActions.ACTION_QUICK_LOG_TEXT,
                requestCode = QuickLogActions.REQUEST_CODE_TEXT
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_mic_button,
            createLaunchIntent(
                context = context,
                action = QuickLogActions.ACTION_QUICK_LOG_VOICE,
                requestCode = QuickLogActions.REQUEST_CODE_VOICE
            )
        )

        return views
    }

    private fun resolvePair(mode: AppThemeMode, light: Int, dark: Int): Pair<Int, Int> = when (mode) {
        AppThemeMode.SYSTEM -> light to dark
        AppThemeMode.LIGHT -> light to light
        AppThemeMode.DARK -> dark to dark
    }

    private fun createLaunchIntent(
        context: Context,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, QuickLogActivity::class.java).apply {
            this.action = action
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
