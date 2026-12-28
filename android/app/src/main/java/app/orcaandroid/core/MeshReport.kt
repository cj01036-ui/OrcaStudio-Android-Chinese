package app.orcaandroid.core

import android.content.Context
import app.orcaandroid.R
import org.json.JSONObject
import java.util.Locale

/** Plain-text report of the engine's `checkMesh` result (the Check mesh dialog and the object_check_mesh MCP tool). */
object MeshReport {
    fun text(r: JSONObject): String = text(r, EnglishWords)

    fun text(r: JSONObject, context: Context): String = text(r, ResourceWords(context))

    private fun text(r: JSONObject, words: Words): String {
        val parts = r.optJSONArray("parts") ?: return words.noParts()
        val thickness = r.optDouble("thickness")
        if (parts.length() == 0) return words.noParts()
        val out = StringBuilder()
        var problems = 0
        for (i in 0 until parts.length()) {
            val p = parts.getJSONObject(i)
            val name = p.optString("name").ifBlank { words.defaultPart(p.optInt("volume") + 1) }
            val open = p.optInt("openEdges")
            val degenerate = p.optInt("degenerate")
            val thin = p.optInt("thinFaces")
            val crossing = p.optInt("intersections")
            val sharp = p.optInt("sharpEdges")
            val volume = p.optDouble("volumeMm3")
            out.appendLine(words.partSummary(
                name,
                words.faces(p.optInt("faces")),
                words.shells(p.optInt("shells")),
                words.volume(volume),
            ))
            if (open > 0) {
                problems++
                out.appendLine("  - " + words.openEdges(open))
            }
            if (degenerate > 0) {
                problems++
                out.appendLine("  - " + words.degenerateFaces(degenerate))
            }
            if (volume < 0) {
                problems++
                out.appendLine("  - " + words.negativeVolume())
            }
            if (crossing > 0) {
                problems++
                out.appendLine("  - " + words.selfIntersections(crossing))
            }
            if (sharp > 0) {
                problems++
                out.appendLine("  - " + words.sharpEdges(sharp))
            }
            if (thin > 0) {
                problems++
                out.appendLine("  - " + words.thinFaces(thin, words.thickness(thickness)))
            }
        }
        out.appendLine(if (problems == 0) words.noProblems() else words.problems(problems))
        return out.toString().trimEnd()
    }

    private interface Words {
        fun noParts(): String
        fun defaultPart(n: Int): String
        fun faces(n: Int): String
        fun shells(n: Int): String
        fun volume(value: Double): String
        fun partSummary(name: String, faces: String, shells: String, volume: String): String
        fun openEdges(n: Int): String
        fun degenerateFaces(n: Int): String
        fun negativeVolume(): String
        fun selfIntersections(n: Int): String
        fun sharpEdges(n: Int): String
        fun thinFaces(n: Int, thickness: String): String
        fun thickness(value: Double): String
        fun problems(n: Int): String
        fun noProblems(): String
    }

    private object EnglishWords : Words {
        override fun noParts() = "No model parts to check."
        override fun defaultPart(n: Int) = "Part $n"
        override fun faces(n: Int) = if (n == 1) "1 face" else "$n faces"
        override fun shells(n: Int) = if (n == 1) "1 shell" else "$n shells"
        override fun volume(value: Double) = "%.0f".format(Locale.ROOT, value)
        override fun partSummary(name: String, faces: String, shells: String, volume: String) =
            "$name: $faces, $shells, volume $volume mm3"
        override fun openEdges(n: Int) =
            if (n == 1) "1 open edge (holes; Repair helps only where duplicate points cause them)"
            else "$n open edges (holes; Repair helps only where duplicate points cause them)"
        override fun degenerateFaces(n: Int) =
            if (n == 1) "1 zero-area face (Repair removes it)"
            else "$n zero-area faces (Repair removes them)"
        override fun negativeVolume() = "negative volume (faces point inward)"
        override fun selfIntersections(n: Int) =
            if (n == 1) "1 pair of faces cuts through each other (self-intersection)"
            else "$n pairs of faces cut through each other (self-intersections)"
        override fun sharpEdges(n: Int) =
            if (n == 1) "1 sharp edge (faces folded back on each other, over 160 degrees)"
            else "$n sharp edges (faces folded back on each other, over 160 degrees)"
        override fun thinFaces(n: Int, thickness: String) =
            if (n == 1) "1 face with a wall thinner than $thickness mm"
            else "$n faces with a wall thinner than $thickness mm"
        override fun thickness(value: Double) = "%.2f".format(Locale.ROOT, value)
        override fun problems(n: Int) = if (n == 1) "1 problem found." else "$n problems found."
        override fun noProblems() = "No problems found."
    }

    private class ResourceWords(private val context: Context) : Words {
        private val res = context.resources
        private val locale = AppLanguage.localeOf(context)

        override fun noParts() = res.getString(R.string.mesh_report_no_parts)
        override fun defaultPart(n: Int) = res.getString(R.string.mesh_report_default_part, n)
        override fun faces(n: Int) = res.getQuantityString(R.plurals.mesh_report_faces, n, n)
        override fun shells(n: Int) = res.getQuantityString(R.plurals.mesh_report_shells, n, n)
        override fun volume(value: Double) = "%.0f".format(locale, value)
        override fun partSummary(name: String, faces: String, shells: String, volume: String) =
            res.getString(R.string.mesh_report_part_summary, name, faces, shells, volume)
        override fun openEdges(n: Int) = res.getQuantityString(R.plurals.mesh_report_open_edges, n, n)
        override fun degenerateFaces(n: Int) = res.getQuantityString(R.plurals.mesh_report_degenerate_faces, n, n)
        override fun negativeVolume() = res.getString(R.string.mesh_report_negative_volume)
        override fun selfIntersections(n: Int) = res.getQuantityString(R.plurals.mesh_report_self_intersections, n, n)
        override fun sharpEdges(n: Int) = res.getQuantityString(R.plurals.mesh_report_sharp_edges, n, n)
        override fun thinFaces(n: Int, thickness: String) =
            res.getQuantityString(R.plurals.mesh_report_thin_faces, n, n, thickness)
        override fun thickness(value: Double) = "%.2f".format(locale, value)
        override fun problems(n: Int) = res.getQuantityString(R.plurals.mesh_report_problems, n, n)
        override fun noProblems() = res.getString(R.string.mesh_report_no_problems)
    }

    /** Marker kinds of the point shader: thin wall, open edge, self-intersection, sharp edge. */
    private val KINDS = listOf("thinPoints" to 5f, "openPoints" to 6f, "crossPoints" to 7f, "sharpPoints" to 8f)

    /** The problem spots of a `checkMesh` result as x, y, z, kind quadruples (empty when it found none). */
    fun markers(r: JSONObject): FloatArray {
        val out = ArrayList<Float>()
        for ((key, kind) in KINDS) {
            val pts = r.optJSONArray(key) ?: continue
            for (i in 0 until pts.length() / 3) {
                for (k in 0 until 3) out += pts.getDouble(i * 3 + k).toFloat()
                out += kind
            }
        }
        return out.toFloatArray()
    }
}
