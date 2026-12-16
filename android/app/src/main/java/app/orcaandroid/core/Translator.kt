package app.orcaandroid.core

import android.content.Context
import java.util.Locale
import org.json.JSONObject

/**
 * Translates option labels, tooltips and settings page names with the desktop app's catalogs
 * (assets/i18n/<lang>.json, generated from localization/i18n/<lang>/OrcaSlicer_<lang>.po).
 * English is the app's default locale and needs no catalog, so [load] returns [NONE] for it.
 */
class Translator private constructor(
    private val entries: Map<String, String>,
    private val language: String? = null,
) {

    fun tr(text: String): String = if (text.isEmpty()) text else entries[text] ?: text

    /** A plate type's name: OrcaSlicer's "High Temp Plate" is the smooth PEI plate (the Engineering Plate is another one). */
    fun plate(type: String): String {
        if (language == "zh_CN") zhPlates[type]?.let { return it }
        return when {
            type == "High Temp Plate" && entries.isEmpty() -> "Smooth PEI Plate"
            // The desktop plate selector calls the SuperTack plate "Cool Plate (SuperTack)"; "Supertack Plate" next to a separate Cool Plate confused.
            type == "Supertack Plate" -> tr("Cool Plate (SuperTack)")
            else -> tr(type)
        }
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
            return Translator(if (lang == "zh_CN") map.mapValues { normalizeZh(it.value) } else map, lang)
        }

        /**
         * Bambu Studio's official Chinese labels, which this fork follows for physical plates.
         * OrcaSlicer's own zh_CN catalog calls several of these "…热床" and also has no
         * translation for the High Temp / Smooth PEI keys, so the names are resolved here.
         */
        private val zhPlates = mapOf(
            "Engineering Plate" to "工程材料打印板",
            "High Temp Plate" to "高温打印板",
            "High temperature Plate" to "高温打印板",
            "Cool Plate" to "低温打印板",
            "Textured PEI Plate" to "纹理 PEI 打印板",
            "Smooth PEI Plate" to "光面 PEI 打印板",
            "Smooth PEI Plate / High Temp Plate" to "光面 PEI 打印板 / 高温打印板",
            "Cool Plate (SuperTack)" to "增稳低温打印板",
            "Cool Plate SuperTack" to "增稳低温打印板",
            "Bambu Cool Plate SuperTack" to "增稳低温打印板",
            "Supertack Plate" to "增稳低温打印板",
            "3D Effect Plate" to "转印板",
        )

        /**
         * OrcaSlicer's zh_CN catalog uses a few terms that differ from this fork's fixed glossary.
         * Normalising the values here keeps every engine label consistent with the native Android
         * strings without touching the src-orca submodule. The plate phrases are the Bambu Studio
         * labels: physical plates are "打印板", while plates inside a project are "盘".
         */
        private val zhTerms = listOf(
            "光滑PEI热床/高温打印热床" to "光面 PEI 打印板 / 高温打印板",
            "低温打印热床（超强粘附）" to "增稳低温打印板",
            "工程材料热床" to "工程材料打印板",
            "高温打印热床" to "高温打印板",
            "低温打印热床" to "低温打印板",
            "纹理PEI热床" to "纹理 PEI 打印板",
            "光滑PEI热床" to "光面 PEI 打印板",
            "光面PEI热床" to "光面 PEI 打印板",
            "热床类型" to "打印板类型",
            "打印热床" to "打印板",
            "擦拭塔" to "擦料塔",
            "冲洗体积" to "冲刷体积",
            "耗材丝" to "耗材",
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
