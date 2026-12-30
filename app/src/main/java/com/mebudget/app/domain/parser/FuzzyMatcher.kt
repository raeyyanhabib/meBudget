package com.mebudget.app.domain.parser

import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

object FuzzyMatcher {
    /**
     * Space-optimized Levenshtein distance using two rolling 1D rows.
     */
    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            val ca = a[i - 1]
            for (j in 1..b.length) {
                val cost = if (ca == b[j - 1]) 0 else 1
                curr[j] = min(min(prev[j] + 1, curr[j - 1] + 1), prev[j - 1] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    /** Fast path for already-lowercased tokens with length-difference early exit. */
    fun isFuzzyMatchNormalized(w: String, k: String): Boolean {
        if (w == k) return true
        val maxDist = when {
            k.length <= 3 -> 0
            k.length <= 6 -> 1
            else -> 2
        }
        if (maxDist == 0 || abs(w.length - k.length) > maxDist) return false
        return levenshtein(w, k) <= maxDist
    }

    /** Returns true if word is an exact match or within allowed typo threshold. */
    fun isFuzzyMatch(word: String, keyword: String): Boolean =
        isFuzzyMatchNormalized(word.lowercase(Locale.ROOT), keyword.lowercase(Locale.ROOT))
}
