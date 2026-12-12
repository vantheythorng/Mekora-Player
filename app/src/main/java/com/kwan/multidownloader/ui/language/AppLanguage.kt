package com.kwan.multidownloader.ui.language

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import java.util.Locale

/**
 * The app's language: English (the default) or Khmer. The app always sets its own, so the phone's
 * language never shows through; Android 13's per-app language isn't used (it would follow the phone
 * by default and add a second control in phone Settings).
 *
 * Applied in three places: each activity and service wraps its context ([wrap]), and the application's
 * own resources, used by notifications, workers and shortcuts, are updated in place ([applyTo]).
 */
enum class AppLanguage(val tag: String, val flag: String, val nativeName: String) {
    ENGLISH("en", "🇬🇧", "English"),
    KHMER("km", "🇰🇭", "ខ្មែរ");

    val locale: Locale get() = Locale.forLanguageTag(tag)

    /** How the Language dialog lists it: flag, then the name in the language itself (not translated). */
    val label: String get() = "$flag  $nativeName"

    companion object {
        val DEFAULT = ENGLISH

        // SharedPreferences, not DataStore: read synchronously while a screen or service starts.
        private const val PREFS = "app_language"
        private const val KEY = "language"

        fun fromTag(tag: String?): AppLanguage = entries.firstOrNull { it.tag == tag } ?: DEFAULT

        fun current(context: Context): AppLanguage =
            fromTag(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

        /** Saves the choice; the caller then refreshes what already shows text (see `MultiDownloaderApp.applyLanguage`). */
        fun save(context: Context, language: AppLanguage) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language.tag).commit()
        }

        /** For `attachBaseContext`: [base] in the app's language. Only the locale is overridden, so the rest still follows the phone. */
        fun wrap(base: Context): Context {
            val language = current(base)
            Locale.setDefault(language.locale)
            val override = Configuration().apply { setLocales(LocaleList(language.locale)) }
            return base.createConfigurationContext(override)
        }

        /**
         * Puts [resources] (the application's) in the app's language, and makes it the default locale for
         * dates and numbers. Android resets the application's resources to the phone's language on every
         * configuration change, so this runs again then too.
         */
        @Suppress("DEPRECATION") // No replacement for updating the application's own resources in place.
        fun applyTo(context: Context, resources: Resources) {
            val language = current(context)
            Locale.setDefault(language.locale)
            val config = Configuration(resources.configuration)
            if (config.locales[0] == language.locale) return
            config.setLocales(LocaleList(language.locale))
            resources.updateConfiguration(config, resources.displayMetrics)
        }
    }
}
