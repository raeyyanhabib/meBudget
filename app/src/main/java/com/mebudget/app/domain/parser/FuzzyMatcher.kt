package com.mebudget.app.domain.parser

import kotlin.math.min

object FuzzyMatcher {
    fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = min(min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost)
            }
        }
        return dp[a.length][b.length]
    }

    /** Returns true if word is an exact match or within allowed typo threshold */
    fun isFuzzyMatch(word: String, keyword: String): Boolean {
        val w = word.lowercase()
        val k = keyword.lowercase()
        if (w == k) return true
        val maxDist = when {
            k.length <= 3 -> 0
            k.length <= 6 -> 1
            else -> 2
        }
        return levenshtein(w, k) <= maxDist
    }
}
