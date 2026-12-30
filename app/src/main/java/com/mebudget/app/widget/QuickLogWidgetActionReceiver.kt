package com.mebudget.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.mebudget.app.MeBudgetApp
import com.mebudget.app.R
import com.mebudget.app.domain.entry.SaveEntryResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Handles inline tick (confirm) and cross (discard) taps on all 3 Quick Log widgets.
 * Uses [PendingWidgetDraftStore.consumeIfMatching] so double-tapping tick never saves twice.
 */
class QuickLogWidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val draftId = intent.getStringExtra(QuickLogActions.EXTRA_DRAFT_ID)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                when (action) {
                    QuickLogActions.ACTION_WIDGET_DISCARD -> {
                        PendingWidgetDraftStore.clear(appContext)
                        QuickLogWidgetUpdater.updateAll(appContext)
                    }

                    QuickLogActions.ACTION_WIDGET_CONFIRM -> {
                        val draft = if (draftId != null) {
                            PendingWidgetDraftStore.consumeIfMatching(appContext, draftId)
                        } else {
                            null
                        }
                        if (draft == null) {
                            QuickLogWidgetUpdater.updateAll(appContext)
                            return@launch
                        }

                        val container = (appContext as MeBudgetApp).container
                        val result = container.saveEntryUseCase.execute(draft.rawInput)
                        QuickLogWidgetUpdater.updateAll(appContext)

                        withContext(Dispatchers.Main) {
                            val msgRes = when (result) {
                                is SaveEntryResult.Saved -> R.string.quick_log_saved
                                SaveEntryResult.NoAmount -> R.string.quick_log_no_amount
                                is SaveEntryResult.Failed -> R.string.quick_log_save_failed
                            }
                            Toast.makeText(appContext, msgRes, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
