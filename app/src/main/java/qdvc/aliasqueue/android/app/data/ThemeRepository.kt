package qdvc.aliasqueue.android.app.data

import android.content.Context
import org.json.JSONObject

/** A theme spec loaded from an assets JSON file. */
data class ThemeSpec(
    val id: String,
    val name: String,
    val dark: Boolean,
    val colors: Map<String, String>,
)

/**
 * Loads and caches JSON themes from `assets/themes/` (spec B5). Adding a theme is
 * a data change: drop in a file and it appears in Settings. Malformed files are
 * skipped.
 */
class ThemeRepository(context: Context) {

    private val appContext = context.applicationContext
    private var cache: List<ThemeSpec>? = null

    fun all(): List<ThemeSpec> {
        cache?.let { return it }
        val out = ArrayList<ThemeSpec>()
        val files = try {
            appContext.assets.list("themes") ?: emptyArray()
        } catch (_: Exception) {
            emptyArray()
        }
        for (f in files) {
            if (!f.endsWith(".json")) continue
            try {
                val text = appContext.assets.open("themes/$f").bufferedReader().use { it.readText() }
                val obj = JSONObject(text)
                val colorsObj = obj.getJSONObject("colors")
                val colors = HashMap<String, String>()
                for (key in colorsObj.keys()) colors[key] = colorsObj.getString(key)
                out.add(
                    ThemeSpec(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        dark = obj.getBoolean("dark"),
                        colors = colors,
                    )
                )
            } catch (_: Exception) {
                // Skip a malformed theme file.
            }
        }
        val sorted = out.sortedBy { it.name.lowercase() }
        cache = sorted
        return sorted
    }

    fun light(): List<ThemeSpec> = all().filter { !it.dark }
    fun dark(): List<ThemeSpec> = all().filter { it.dark }

    /** The chosen theme, or the default for that mode ("Daylight" / "Midnight"). */
    fun resolve(dark: Boolean, chosenId: String?): ThemeSpec? {
        val pool = if (dark) dark() else light()
        return pool.firstOrNull { it.id == chosenId }
            ?: pool.firstOrNull { it.id == if (dark) "dark" else "light" }
            ?: pool.firstOrNull()
    }
}
