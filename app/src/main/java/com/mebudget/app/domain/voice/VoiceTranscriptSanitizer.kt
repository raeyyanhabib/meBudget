package com.mebudget.app.domain.voice

import com.mebudget.app.domain.parser.TriggerDictionary
import java.util.Locale

/**
 * Strips currency symbols ($, €, £) that Android's on-device SpeechRecognizer
 * automatically injects via inverse text normalization (e.g., "spent 500" -> "spent $500")
 * unless one of the recognition hypotheses explicitly contains a spoken currency word.
 *
 * Typed input is never passed through this sanitizer, so typing "$5 coffee" still uses USD.
 */
object VoiceTranscriptSanitizer {
    private val whitespaceRegex = Regex("""\s+""")
    private val prefixSymbolRegex = Regex("""(?<![A-Za-z0-9])[$€£]\s*(?=\d)""")
    private val suffixSymbolRegex = Regex("""(?<=\d)\s*[$€£](?![A-Za-z0-9])""")
    private val trimChars = charArrayOf('.', ',', '!', '?', ';', ':', '\'', '\u2019')

    fun sanitize(hypotheses: List<String>): String {
        val nonBlank = hypotheses.map { it.trim() }.filter { it.isNotEmpty() }
        if (nonBlank.isEmpty()) return ""

        val explicitWordHypothesis = nonBlank.firstOrNull { containsSpokenCurrencyWord(it) }
        if (explicitWordHypothesis != null) {
            return explicitWordHypothesis
        }

        val symbolFree = nonBlank.firstOrNull { !containsCurrencySymbol(it) }
        if (symbolFree != null) {
            return symbolFree
        }

        return nonBlank.first()
            .replace(prefixSymbolRegex, "")
            .replace(suffixSymbolRegex, "")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    private fun containsSpokenCurrencyWord(text: String): Boolean =
        text.split(whitespaceRegex).any { token ->
            val cleaned = token.trim(*trimChars).lowercase(Locale.ROOT)
            cleaned in TriggerDictionary.spokenCurrencyWords
        }

    private fun containsCurrencySymbol(text: String): Boolean =
        text.any { it == '$' || it == '€' || it == '£' }
}
