package qdvc.aliasqueue.android.app.data

import org.json.JSONArray
import org.json.JSONObject
import qdvc.aliasqueue.android.app.model.Alias

/**
 * The on-disk and backup format: one JSON document holding every alias.
 *
 * ```json
 * { "format": "qdvc-alias-queue", "version": 1,
 *   "aliases": [ { "id": "…", "address": "…", "addedAt": 1766300000000,
 *                  "usedAt": null, "service": null, "note": null } ] }
 * ```
 *
 * The array order is the list order, so the unused entries, in order, are the
 * queue. Times are milliseconds since the epoch. The same document is used for
 * the app's own file and for exported backups, so a backup is simply a copy.
 */
object AliasJson {

    const val FORMAT = "qdvc-alias-queue"
    const val VERSION = 1

    /** Thrown when a document is valid JSON but not one of ours, or is too new. */
    class NotOurFormat(message: String) : Exception(message)

    fun encode(list: List<Alias>): String {
        val array = JSONArray()
        for (a in list) {
            array.put(
                JSONObject()
                    .put("id", a.id)
                    .put("address", a.address)
                    .put("addedAt", a.addedAt)
                    .put("usedAt", a.usedAt ?: JSONObject.NULL)
                    .put("service", a.service ?: JSONObject.NULL)
                    .put("note", a.note ?: JSONObject.NULL)
            )
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("aliases", array)
            .toString(2)
    }

    /**
     * Parses a document. Throws (rather than returning an empty list) when the
     * text can't be read, so a damaged file is never mistaken for an empty one
     * and then overwritten.
     */
    fun decode(text: String): List<Alias> {
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT) {
            throw NotOurFormat("Not a QDVC Alias Queue document")
        }
        val version = root.optInt("version", 0)
        if (version > VERSION) {
            throw NotOurFormat("Written by a newer version of the app (format $version)")
        }
        val array = root.getJSONArray("aliases")
        val out = ArrayList<Alias>(array.length())
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val address = o.stringOrNull("address") ?: continue
            out.add(
                Alias(
                    id = o.stringOrNull("id") ?: "import-$i-${address.hashCode()}",
                    address = address,
                    addedAt = o.longOrNull("addedAt") ?: 0L,
                    usedAt = o.longOrNull("usedAt"),
                    service = o.stringOrNull("service"),
                    note = o.stringOrNull("note"),
                )
            )
        }
        return out
    }

    private fun JSONObject.stringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun JSONObject.longOrNull(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)
}
