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
 * Builds static or confirmation-bar 4x2 Quick Log [RemoteViews] for all 3 widget styles:
 * - [WidgetStyle.APP_THEME]: follows the in-app Appearance setting (System / Light / Dark)
 * - [WidgetStyle.MINIMAL_LIGHT]: crisp white with warm coffee undertones
 * - [WidgetStyle.MINIMAL_DARK]: plain black with warm coffee & white undertones
 *
 * When idle, displays zero saved data. During confirmation, displays only the single
 * pending entry with tick (confirm) and cross (discard) buttons.
 */
object QuickLogWidgetRenderer {

    private data class WidgetPalette(
        val surface: Int,
        val field: Int,
        val primaryText: Int,
        val secondaryText: Int,
        val accentBg: Int,
        val accentIcon: Int,
        val cancelBg: Int,
        val cancelIcon: Int
    )

    private val APP_LIGHT = WidgetPalette(
        surface = 0xFFF8F4EC.toInt(),
        field = 0xFFFCF9F4.toInt(),
        primaryText = 0xFF2E221B.toInt(),
        secondaryText = 0xFF756256.toInt(),
        accentBg = 0xFF7C5A43.toInt(),
        accentIcon = 0xFFFCF9F4.toInt(),
        cancelBg = 0xFFEAE1D3.toInt(),
        cancelIcon = 0xFF2E221B.toInt()
    )

    private val APP_DARK = WidgetPalette(
        surface = 0xFF1E1A17.toInt(),
        field = 0xFF26201C.toInt(),
        primaryText = 0xFFF3EAE1.toInt(),
        secondaryText = 0xFFC2B2A3.toInt(),
        accentBg = 0xFFC8A98E.toInt(),
        accentIcon = 0xFF2B1B10.toInt(),
        cancelBg = 0xFF322A24.toInt(),
        cancelIcon = 0xFFF3EAE1.toInt()
    )

    private val MINIMAL_LIGHT = WidgetPalette(
        surface = 0xFFFFFFFF.toInt(),
        field = 0xFFF5EFE8.toInt(),
        primaryText = 0xFF241C17.toInt(),
        secondaryText = 0xFF736053.toInt(),
        accentBg = 0xFF7C5A43.toInt(),
        accentIcon = 0xFFFFFFFF.toInt(),
        cancelBg = 0xFFEAE3DA.toInt(),
        cancelIcon = 0xFF3B2A20.toInt()
    )

    private val MINIMAL_DARK = WidgetPalette(
        surface = 0xFF11100F.toInt(),
        field = 0xFF1D1A18.toInt(),
        primaryText = 0xFFFFFFFF.toInt(),
        secondaryText = 0xFFD2C7BC.toInt(),
        accentBg = 0xFFC8A98E.toInt(),
        accentIcon = 0xFF141210.toInt(),
        cancelBg = 0xFF292421.toInt(),
        cancelIcon = 0xFFFFFFFF.toInt()
    )

    fun build(
        context: Context,
        settings: UserSettings,
        style: WidgetStyle,
        pendingDraft: PendingWidgetDraft? = null
    ): RemoteViews {
        val (light, dark) = resolvePalettes(style, settings.themeMode)
        val localized = WidgetLocaleHelper.createLocalizedContext(context, settings.uiLanguageTag)
        val isRtl = WidgetLocaleHelper.isRtl(settings.uiLanguageTag)

        return if (pendingDraft != null) {
            buildConfirmationViews(context, localized, isRtl, light, dark, pendingDraft)
        } else {
            buildIdleViews(context, localized, isRtl, light, dark)
        }
    }

    private fun resolvePalettes(
        style: WidgetStyle,
        themeMode: AppThemeMode
    ): Pair<WidgetPalette, WidgetPalette> = when (style) {
        WidgetStyle.MINIMAL_LIGHT -> MINIMAL_LIGHT to MINIMAL_LIGHT
        WidgetStyle.MINIMAL_DARK -> MINIMAL_DARK to MINIMAL_DARK
        WidgetStyle.APP_THEME -> when (themeMode) {
            AppThemeMode.SYSTEM -> APP_LIGHT to APP_DARK
            AppThemeMode.LIGHT -> APP_LIGHT to APP_LIGHT
            AppThemeMode.DARK -> APP_DARK to APP_DARK
        }
    }

    private fun buildIdleViews(
        context: Context,
        localized: Context,
        isRtl: Boolean,
        light: WidgetPalette,
        dark: WidgetPalette
    ): RemoteViews {
        val layoutId = if (isRtl) R.layout.widget_quick_log_rtl else R.layout.widget_quick_log
        val views = RemoteViews(context.packageName, layoutId)

        views.setTextViewText(R.id.widget_text_button, localized.getString(R.string.widget_add_expense))
        views.setContentDescription(R.id.widget_text_button, localized.getString(R.string.widget_add_expense_cd))
        views.setContentDescription(R.id.widget_mic_button, localized.getString(R.string.widget_voice_cd))

        applyCommonChrome(views, light, dark)

        views.setColorStateList(
            R.id.widget_text_button,
            "setBackgroundTintList",
            ColorStateList.valueOf(light.field),
            ColorStateList.valueOf(dark.field)
        )
        views.setColorStateList(
            R.id.widget_text_button,
            "setTextColor",
            ColorStateList.valueOf(light.secondaryText),
            ColorStateList.valueOf(dark.secondaryText)
        )
        views.setColorStateList(
            R.id.widget_mic_button,
            "setBackgroundTintList",
            ColorStateList.valueOf(light.accentBg),
            ColorStateList.valueOf(dark.accentBg)
        )
        views.setColorStateList(
            R.id.widget_mic_button,
            "setImageTintList",
            ColorStateList.valueOf(light.accentIcon),
            ColorStateList.valueOf(dark.accentIcon)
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

    private fun buildConfirmationViews(
        context: Context,
        localized: Context,
        isRtl: Boolean,
        light: WidgetPalette,
        dark: WidgetPalette,
        draft: PendingWidgetDraft
    ): RemoteViews {
        val layoutId = if (isRtl) {
            R.layout.widget_quick_log_confirm_rtl
        } else {
            R.layout.widget_quick_log_confirm
        }
        val views = RemoteViews(context.packageName, layoutId)

        views.setTextViewText(R.id.widget_confirm_title, draft.titleLine)
        views.setTextViewText(R.id.widget_confirm_note, draft.noteLine)
        views.setContentDescription(R.id.widget_cancel_button, localized.getString(R.string.action_cancel))
        views.setContentDescription(R.id.widget_confirm_button, localized.getString(R.string.action_confirm))

        applyCommonChrome(views, light, dark)

        views.setColorStateList(
            R.id.widget_confirm_title,
            "setTextColor",
            ColorStateList.valueOf(light.primaryText),
            ColorStateList.valueOf(dark.primaryText)
        )
        views.setColorStateList(
            R.id.widget_confirm_note,
            "setTextColor",
            ColorStateList.valueOf(light.secondaryText),
            ColorStateList.valueOf(dark.secondaryText)
        )
        views.setColorStateList(
            R.id.widget_cancel_button,
            "setBackgroundTintList",
            ColorStateList.valueOf(light.cancelBg),
            ColorStateList.valueOf(dark.cancelBg)
        )
        views.setColorStateList(
            R.id.widget_cancel_button,
            "setImageTintList",
            ColorStateList.valueOf(light.cancelIcon),
            ColorStateList.valueOf(dark.cancelIcon)
        )
        views.setColorStateList(
            R.id.widget_confirm_button,
            "setBackgroundTintList",
            ColorStateList.valueOf(light.accentBg),
            ColorStateList.valueOf(dark.accentBg)
        )
        views.setColorStateList(
            R.id.widget_confirm_button,
            "setImageTintList",
            ColorStateList.valueOf(light.accentIcon),
            ColorStateList.valueOf(dark.accentIcon)
        )

        views.setOnClickPendingIntent(
            R.id.widget_confirm_button,
            createActionBroadcast(
                context = context,
                action = QuickLogActions.ACTION_WIDGET_CONFIRM,
                draftId = draft.draftId,
                requestCode = QuickLogActions.REQUEST_CODE_CONFIRM
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_cancel_button,
            createActionBroadcast(
                context = context,
                action = QuickLogActions.ACTION_WIDGET_DISCARD,
                draftId = draft.draftId,
                requestCode = QuickLogActions.REQUEST_CODE_DISCARD
            )
        )
        return views
    }

    private fun applyCommonChrome(
        views: RemoteViews,
        light: WidgetPalette,
        dark: WidgetPalette
    ) {
        views.setColorStateList(
            R.id.widget_root,
            "setBackgroundTintList",
            ColorStateList.valueOf(light.surface),
            ColorStateList.valueOf(dark.surface)
        )
        views.setColorStateList(
            R.id.widget_app_icon_container,
            "setBackgroundTintList",
            ColorStateList.valueOf(light.accentBg),
            ColorStateList.valueOf(dark.accentBg)
        )
        views.setColorStateList(
            R.id.widget_app_icon,
            "setImageTintList",
            ColorStateList.valueOf(light.accentIcon),
            ColorStateList.valueOf(dark.accentIcon)
        )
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

    private fun createActionBroadcast(
        context: Context,
        action: String,
        draftId: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, QuickLogWidgetActionReceiver::class.java).apply {
            this.action = action
            putExtra(QuickLogActions.EXTRA_DRAFT_ID, draftId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
