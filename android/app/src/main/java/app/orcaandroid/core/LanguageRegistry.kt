package app.orcaandroid.core

import android.content.Context
import android.os.LocaleList
import android.util.Log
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
    private val byLocaleTag = languages.mapNotNull { language ->
        language.tag?.let { canonicalTag(it) to language }
    }.toMap()
    private val supportedTags = languages.mapNotNull { it.tag }.toTypedArray()

    fun find(stored: String?): AppLanguage? = byStored[stored]

    fun match(locale: Locale): AppLanguage? {
        if (supportedTags.isEmpty()) return default
        return match(LocaleList.forLanguageTags(locale.toLanguageTag()))
    }

    fun match(locales: LocaleList): AppLanguage? {
        if (supportedTags.isEmpty()) return default
        val matched = locales.getFirstMatch(supportedTags) ?: return default
        return byLocaleTag[canonicalTag(matched.toLanguageTag())] ?: default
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

        private fun canonicalTag(tag: String): String = Locale.forLanguageTag(tag).toLanguageTag()
    }
}
