package app.orcaandroid.core

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** UI language choice. [SYSTEM] follows the device; the explicit choices persist in app_settings. */
enum class AppLanguage(val stored: String, private val tag: String?) {
    SYSTEM("system", null),
    ZH_CN("zh_CN", "zh-CN"),
    EN("en", "en");

    val locale: Locale? get() = tag?.let(Locale::forLanguageTag)

    companion object {
        const val PREF_KEY = "language"
        private const val PREFS = "app_settings"

        fun fromStored(value: String?): AppLanguage = entries.firstOrNull { it.stored == value } ?: SYSTEM

        fun current(context: Context): AppLanguage =
            fromStored(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(PREF_KEY, null))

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
