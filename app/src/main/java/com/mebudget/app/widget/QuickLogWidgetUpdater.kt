package com.mebudget.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.mebudget.app.MeBudgetApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object QuickLogWidgetUpdater {
    suspend fun updateAll(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(appContext, QuickLogWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return@withContext
        val settings = (appContext as MeBudgetApp).container.settingsDataStore.readSettings()
        val views = QuickLogWidgetRenderer.build(appContext, settings)
        for (id in ids) {
            manager.updateAppWidget(id, views)
        }
    }
}
