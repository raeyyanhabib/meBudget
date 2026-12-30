package com.mebudget.app.widget

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/** Builds a localized Context and checks RTL direction from the user's in-app language setting. */
object WidgetLocaleHelper {
    fun createLocalizedContext(base: Context, languageTag: String): Context {
        val locale = Locale.forLanguageTag(languageTag.ifBlank { "en-US" })
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun isRtl(languageTag: String): Boolean {
        val lang = Locale.forLanguageTag(languageTag.ifBlank { "en-US" }).language.lowercase(Locale.ROOT)
        return lang == "ar" || lang == "ur" || lang == "fa" || lang == "he"
    }
}
