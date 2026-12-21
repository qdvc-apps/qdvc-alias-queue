package qdvc.aliasqueue.android.app.util

/** User-facing sentences built from counts, kept here so the wording is testable. */
object Messages {

    fun count(n: Int, one: String, many: String): String = "$n ${if (n == 1) one else many}"

    fun aliases(n: Int): String = count(n, "alias", "aliases")

    /** After adding aliases: "Added 3 aliases. Skipped 1 already in your list." */
    fun added(added: Int, duplicates: Int, unrecognised: Int): String {
        val parts = ArrayList<String>()
        parts.add(if (added == 0) "No aliases added." else "Added ${aliases(added)}.")
        if (duplicates > 0) parts.add("Skipped ${duplicates} already in your list.")
        if (unrecognised > 0) {
            parts.add("${count(unrecognised, "entry wasn't", "entries weren't")} recognised.")
        }
        return parts.joinToString(" ")
    }

    /** The live summary under the Add field: "3 ready to add, 1 not recognised". */
    fun addPreview(ready: Int, alreadyListed: Int, unrecognised: Int): String {
        if (ready == 0 && alreadyListed == 0 && unrecognised == 0) return ""
        val parts = ArrayList<String>()
        parts.add("$ready ready to add")
        if (alreadyListed > 0) parts.add("$alreadyListed already in your list")
        if (unrecognised > 0) parts.add("$unrecognised not recognised")
        return parts.joinToString(", ")
    }

    fun imported(added: Int, skipped: Int): String {
        val first = if (added == 0) "Nothing new to import." else "Imported ${aliases(added)}."
        return if (skipped > 0) "$first Skipped $skipped already in your list." else first
    }

    fun markedUsed(service: String?): String =
        if (service.isNullOrBlank()) "Marked as used." else "Marked as used for ${service.trim()}."

    /** The Next screen's banner, or null when stock isn't low. 0 disables it. */
    fun lowStock(queued: Int, warnAt: Int): String? = when {
        warnAt <= 0 || queued > warnAt -> null
        queued == 0 -> null // the empty state covers this
        queued == 1 -> "Only 1 alias left in the queue."
        else -> "Only $queued aliases left in the queue."
    }
}
