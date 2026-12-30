package com.mebudget.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.mebudget.app.MeBudgetApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class BaseQuickLogWidgetProvider(
    private val style: WidgetStyle,
    private val formFactor: WidgetFormFactor = WidgetFormFactor.BAR_4X1
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val settings = (appContext as MeBudgetApp).container.settingsDataStore.readSettings()
                val draft = PendingWidgetDraftStore.get(appContext)
                val views = QuickLogWidgetRenderer.build(appContext, settings, style, formFactor, draft)
                for (id in appWidgetIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
