package com.mebudget.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.mebudget.app.MeBudgetApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Refreshes every active instance of all 6 Quick Log widgets (4x1 and 2x2 in 3 styles). */
object QuickLogWidgetUpdater {
    private val providers = listOf(
        Triple(QuickLogWidgetProvider::class.java, WidgetStyle.APP_THEME, WidgetFormFactor.BAR_4X1),
        Triple(QuickLogLightWidgetProvider::class.java, WidgetStyle.MINIMAL_LIGHT, WidgetFormFactor.BAR_4X1),
        Triple(QuickLogDarkWidgetProvider::class.java, WidgetStyle.MINIMAL_DARK, WidgetFormFactor.BAR_4X1),
        Triple(QuickLogSquareWidgetProvider::class.java, WidgetStyle.APP_THEME, WidgetFormFactor.SQUARE_2X2),
        Triple(QuickLogSquareLightWidgetProvider::class.java, WidgetStyle.MINIMAL_LIGHT, WidgetFormFactor.SQUARE_2X2),
        Triple(QuickLogSquareDarkWidgetProvider::class.java, WidgetStyle.MINIMAL_DARK, WidgetFormFactor.SQUARE_2X2)
    )

    suspend fun updateAll(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val settings = (appContext as MeBudgetApp).container.settingsDataStore.readSettings()
        val draft = PendingWidgetDraftStore.get(appContext)

        for ((providerClass, style, formFactor) in providers) {
            val component = ComponentName(appContext, providerClass)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) continue
            val views = QuickLogWidgetRenderer.build(appContext, settings, style, formFactor, draft)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }
    }
}
