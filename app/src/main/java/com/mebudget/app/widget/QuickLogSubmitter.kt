package com.mebudget.app.widget

import com.mebudget.app.domain.entry.SaveEntryResult
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Guarantees at most one in-flight or completed save per submission attempt
 * across double-taps, silence timers, onResults, and manual OK taps.
 */
class QuickLogSubmitter(
    private val saveAction: suspend (String) -> SaveEntryResult
) {
    private val inFlightOrSaved = AtomicBoolean(false)

    suspend fun submit(rawInput: String): SaveEntryResult? {
        if (!inFlightOrSaved.compareAndSet(false, true)) {
            return null
        }
        return try {
            val result = saveAction(rawInput)
            if (result !is SaveEntryResult.Saved) {
                inFlightOrSaved.set(false)
            }
            result
        } catch (t: Throwable) {
            inFlightOrSaved.set(false)
            throw t
        }
    }
}
