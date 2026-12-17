package app.orcaandroid.net

import android.content.Context
import app.orcaandroid.core.AppLanguage
import java.util.Locale

/**
 * Builds the sign-in page target and the language marker in its WebView User-Agent.
 *
 * The account region decides the host (OBN supplies it); these helpers only fill in the UI
 * language. Keeping them separate is what lets a Chinese UI use a global account and vice versa.
 * The desktop login uses the same split: the country is set on the network agent, while the path
 * and `BBL-Language` come from the current UI language.
 */
internal object BambuLoginPage {
    /** Used only when OBN has no host yet, matching the previous global fallback. */
    const val FALLBACK_HOST = "https://bambulab.com"

    /** The supported language actually in use; defaults to English when the manifest is unreadable. */
    fun languageTag(context: Context): String = AppLanguage.resolved(context)?.tag ?: "en"

    /** `<host>/<language-tag>/sign-in`; host is already region-selected by OBN. */
    fun signInUrl(host: String, languageTag: String): String {
        val base = host.trimEnd('/').ifEmpty { FALLBACK_HOST }
        val language = languageTag.trim().ifEmpty { "en" }
        return if (base.endsWith("/sign-in")) base else "$base/$language/sign-in"
    }

    /**
     * BBL's WebView marker uses the primary language subtag (zh-CN -> zh), like the desktop
     * slicer's `BBL-Language/%s` User-Agent. It carries no account-region information.
     */
    fun userAgentLanguage(languageTag: String): String =
        Locale.forLanguageTag(languageTag.trim()).language.ifEmpty { "en" }
}
