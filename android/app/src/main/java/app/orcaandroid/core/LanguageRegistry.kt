package app.orcaandroid.core

import android.content.Context
import android.os.LocaleList
import android.util.Log
import android.icu.util.ULocale
import org.json.JSONObject
import java.util.Locale

/**
 * The app's supported-language table, read once from assets/languages.json.
 *
 * Android resource folders, OrcaSlicer catalogs and Bambu HMS catalogs use different language
 * identifiers, so the manifest carries the mapping explicitly. Runtime code must use this table
 * instead of guessing from available asset directories.
 */
internal class LanguageRegistry private constructor(
    val default: AppLanguage?,
    val languages: List<AppLanguage>,
) {
    private val byStored = languages.associateBy { it.stored }
    private val supportedLocales = languages.mapNotNull { language ->
        language.tag?.let { Locale.forLanguageTag(it) to language }
    }

    fun find(stored: String?): AppLanguage? = byStored[stored]

    fun match(locale: Locale): AppLanguage? = match(listOf(locale))

    fun match(locales: LocaleList): AppLanguage? {
        val requested = ArrayList<Locale>(locales.size())
        for (index in 0 until locales.size()) locales[index]?.let(requested::add)
        return match(requested)
    }

    /**
     * Mirrors LocaleList.getFirstMatch's language/script matching, but returns the supported
     * manifest entry rather than the caller's locale. The latter can be a regional variant such
     * as en-US and is not enough to identify the supported entry.
     */
    private fun match(requested: List<Locale>): AppLanguage? {
        var bestIndex = Int.MAX_VALUE
        var best: AppLanguage? = null
        for ((supportedLocale, language) in supportedLocales) {
            for ((index, desired) in requested.withIndex()) {
                if (index >= bestIndex) break
                if (matchesLanguageAndScript(supportedLocale, desired)) {
                    if (index < bestIndex) {
                        bestIndex = index
                        best = language
                    }
                    break
                }
            }
        }
        return best ?: default
    }

    private fun matchesLanguageAndScript(supported: Locale, desired: Locale): Boolean {
        if (supported == desired) return true
        if (supported.language != desired.language) return false
        val supportedScript = likelyScript(supported)
        if (supportedScript.isEmpty()) {
            val supportedRegion = supported.country
            return supportedRegion.isEmpty() || supportedRegion == desired.country
        }
        return supportedScript == likelyScript(desired)
    }

    private fun likelyScript(locale: Locale): String =
        locale.script.takeIf { it.isNotEmpty() }
            ?: ULocale.addLikelySubtags(ULocale.forLocale(locale)).script
    }

    companion object {
        private const val MANIFEST = "languages.json"

        @Volatile
        private var cached: LanguageRegistry? = null

        fun get(context: Context): LanguageRegistry {
            cached?.let { return it }
            return synchronized(this) {
                cached ?: load(context).also { cached = it }
            }
        }

        private fun load(context: Context): LanguageRegistry {
            return try {
                val json = context.assets.open(MANIFEST).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(json)
                val array = root.optJSONArray("languages")
                if (array == null) {
                    Log.e("LanguageRegistry", "$MANIFEST has no languages array")
                    return LanguageRegistry(null, emptyList())
                }
                val entries = ArrayList<AppLanguage>()
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val stored = item.optString("id")
                    val tag = item.optString("tag").takeIf { it.isNotBlank() }
                    if (stored.isBlank() || tag == null) continue
                    entries += AppLanguage(
                        stored = stored,
                        label = item.optString("label").ifBlank { tag },
                        tag = tag,
                        engine = item.optionalString("engine"),
                        hms = item.optionalString("hms"),
                        android = item.optionalString("android"),
                    )
                }
                val defaultId = root.optString("default")
                val default = entries.firstOrNull { it.stored == defaultId } ?: entries.firstOrNull()
                LanguageRegistry(default, entries)
            } catch (e: Exception) {
                Log.e("LanguageRegistry", "cannot read $MANIFEST", e)
                LanguageRegistry(null, emptyList())
            }
        }

        private fun JSONObject.optionalString(name: String): String? =
            if (has(name) && !isNull(name)) optString(name).takeIf { it.isNotBlank() } else null

    }
}
