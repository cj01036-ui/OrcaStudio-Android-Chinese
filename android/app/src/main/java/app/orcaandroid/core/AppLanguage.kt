package app.orcaandroid.core

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * One selectable app language. The list is loaded from assets/languages.json rather than compiled
 * into an enum, so adding a language does not require editing Kotlin code.
 *
 * [stored] is the stable value written to app_settings; it deliberately keeps the old values for
 * English and Simplified Chinese so existing installations keep their choice.
 */
data class AppLanguage(
    val stored: String,
    val label: String,
    val tag: String?,
    val engine: String?,
    val hms: String?,
    val android: String?,
) {
    val locale: Locale? get() = tag?.let(Locale::forLanguageTag)
    val isSystem: Boolean get() = tag == null

    companion object {
        const val PREF_KEY = "language"
        private const val PREFS = "app_settings"

        /** Synthetic choice: follow the device locale. */
        val SYSTEM = AppLanguage("system", "", null, null, null, null)

        fun fromStored(value: String?, context: Context): AppLanguage {
            if (value.isNullOrEmpty() || value == SYSTEM.stored) return SYSTEM
            return LanguageRegistry.get(context).find(value) ?: SYSTEM
        }

        fun current(context: Context): AppLanguage =
            fromStored(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(PREF_KEY, null), context)

        /** System first, then the languages in manifest order. */
        fun options(context: Context): List<AppLanguage> =
            listOf(SYSTEM) + LanguageRegistry.get(context).languages

        /** The language used for engine/HMS data; null only when the manifest itself is unreadable. */
        fun resolved(context: Context): AppLanguage? {
            val selected = current(context)
            if (!selected.isSystem) return selected
            return LanguageRegistry.get(context).match(context.resources.configuration.locales)
        }

        /** The locale the app should present data in: the saved choice, else the device locale. */
        fun localeOf(context: Context): Locale = current(context).locale ?: context.resources.configuration.locales[0]

        /**
         * Wraps a component's base context with the selected app locale. The process is restarted
         * after a change, so every component (activity, services, the application) sees the same
         * locale. [SYSTEM] leaves the device configuration untouched.
         */
        fun wrap(base: Context): Context {
            val locale = current(base).locale ?: return base
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            return base.createConfigurationContext(config)
        }
    }
}
