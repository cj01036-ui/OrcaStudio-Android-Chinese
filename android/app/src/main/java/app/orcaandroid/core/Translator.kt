package app.orcaandroid.core

import android.content.Context
import java.util.Locale
import org.json.JSONObject

/**
 * Translates option labels, tooltips and settings page names with the desktop app's catalogs
 * (assets/i18n/<lang>.json, generated from localization/i18n/<lang>/OrcaSlicer_<lang>.po).
 * English is the app's default locale and needs no catalog, so [load] returns [NONE] for it.
 */
class Translator private constructor(private val entries: Map<String, String>) {

    fun tr(text: String): String = if (text.isEmpty()) text else entries[text] ?: text

    /** A plate type's name: OrcaSlicer's "High Temp Plate" is the smooth PEI plate (the Engineering Plate is another one). */
    fun plate(type: String): String = when {
        type == "High Temp Plate" && entries.isEmpty() -> "Smooth PEI Plate"
        // The desktop plate selector calls the SuperTack plate "Cool Plate (SuperTack)"; "Supertack Plate" next to a separate Cool Plate confused.
        type == "Supertack Plate" -> tr("Cool Plate (SuperTack)")
        else -> tr(type)
    }

    companion object {
        val NONE = Translator(emptyMap())

        fun load(context: Context, locale: Locale = context.resources.configuration.locales[0]): Translator {
            val available = context.assets.list("i18n")?.map { it.removeSuffix(".json") }?.toSet().orEmpty()
            // Catalog names are "de", "pt_BR", "zh_CN", ...
            val candidates = listOf("${locale.language}_${locale.country}", locale.language)
            val lang = candidates.firstOrNull { it in available }
                ?: available.firstOrNull { it.startsWith(locale.language + "_") }
                ?: return NONE
            if (lang == "en") return NONE
            val json = context.assets.open("i18n/$lang.json").bufferedReader().use { it.readText() }
            val obj = JSONObject(json)
            val map = HashMap<String, String>(obj.length() * 2)
            obj.keys().forEach { map[it] = obj.getString(it) }
            return Translator(if (lang == "zh_CN") map.mapValues { normalizeZh(it.value) } else map)
        }

        /**
         * OrcaSlicer's zh_CN catalog uses a few terms that differ from this app's fixed 3D-printing
         * glossary. Normalising the values here keeps every engine label consistent with the native
         * Android strings without touching the src-orca submodule.
         */
        private val zhTerms = listOf(
            "耗材丝" to "耗材",
            "打印板" to "打印平台",
            "打印配置文件" to "打印配置",
            "工艺预设" to "打印配置",
            "流量比例" to "流量比",
            "Brim" to "裙边",
            "brim" to "裙边",
        )

        private fun normalizeZh(text: String): String {
            var out = text
            for ((from, to) in zhTerms) out = out.replace(from, to)
            return out
        }
    }
}
