package com.mebudget.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.mebudget.app.MeBudgetApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object QuickLogWidgetUpdater {
    private val providers = listOf(
        QuickLogWidgetProvider::class.java to WidgetStyle.APP_THEME,
        QuickLogLightWidgetProvider::class.java to WidgetStyle.MINIMAL_LIGHT,
        QuickLogDarkWidgetProvider::class.java to WidgetStyle.MINIMAL_DARK
    )

    suspend fun updateAll(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val settings = (appContext as MeBudgetApp).container.settingsDataStore.readSettings()
        val draft = PendingWidgetDraftStore.get(appContext)

        for ((providerClass, style) in providers) {
            val component = ComponentName(appContext, providerClass)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) continue
            val views = QuickLogWidgetRenderer.build(appContext, settings, style, draft)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }
    }
}
