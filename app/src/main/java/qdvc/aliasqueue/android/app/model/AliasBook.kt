package qdvc.aliasqueue.android.app.model

/**
 * Every change the app can make to the alias list, as pure functions.
 *
 * Each operation takes the whole list and returns the new list, or `null` when
 * the change does not apply (the alias is gone, or is already in the requested
 * state). Returning `null` rather than the unchanged list lets the caller skip a
 * pointless write and tell the user nothing happened.
 *
 * Nothing here touches Android, so all of it is covered by plain JVM unit tests.
 */
object AliasBook {

    /** The unused aliases, in the order they will be handed out. */
    fun queue(all: List<Alias>): List<Alias> = all.filter { !it.isUsed }

    /** The used aliases, most recently used first. */
    fun used(all: List<Alias>): List<Alias> =
        all.filter { it.isUsed }.sortedByDescending { it.usedAt }

    /** The alias's position in the queue, or -1 if it is not queued. */
    fun queueIndexOf(all: List<Alias>, id: String): Int =
        queue(all).indexOfFirst { it.id == id }

    data class AddResult(
        val list: List<Alias>,
        val added: List<Alias>,
        /** Addresses skipped because the list already holds them (used or not). */
        val duplicates: List<String>,
    )

    /**
     * Appends [addresses] to the back of the queue. An address that is already in
     * the list (compared case-insensitively, queued or used) is skipped, so the
     * same alias can never be handed out twice.
     */
    fun add(
        all: List<Alias>,
        addresses: List<String>,
        now: Long,
        newId: () -> String,
    ): AddResult {
        val known = all.mapTo(HashSet()) { key(it.address) }
        val added = ArrayList<Alias>()
        val duplicates = ArrayList<String>()
        for (address in addresses) {
            if (!known.add(key(address))) {
                duplicates.add(address)
                continue
            }
            added.add(Alias(id = newId(), address = address, addedAt = now))
        }
        return AddResult(all + added, added, duplicates)
    }

    /** Records a queued alias as used, for [service] (blank means "not recorded"). */
    fun markUsed(
        all: List<Alias>,
        id: String,
        service: String?,
        note: String?,
        now: Long,
    ): List<Alias>? {
        val target = all.firstOrNull { it.id == id } ?: return null
        if (target.isUsed) return null
        return all.map {
            if (it.id == id) it.copy(usedAt = now, service = clean(service), note = clean(note))
            else it
        }
    }

    /**
     * Puts a used alias back into the queue at [queueIndex] (0 = next; anything
     * past the end means the back), clearing its record. Used both for Undo,
     * which restores the alias to where it was, and for "Return to queue".
     */
    fun returnToQueue(all: List<Alias>, id: String, queueIndex: Int): List<Alias>? {
        val target = all.firstOrNull { it.id == id } ?: return null
        if (!target.isUsed) return null
        val restored = target.copy(usedAt = null, service = null, note = null)
        return insertIntoQueue(all.filter { it.id != id }, restored, queueIndex)
    }

    /** Moves a queued alias to [queueIndex] (clamped to the queue). */
    fun moveInQueue(all: List<Alias>, id: String, queueIndex: Int): List<Alias>? {
        val target = all.firstOrNull { it.id == id } ?: return null
        if (target.isUsed) return null
        if (queueIndexOf(all, id) == queueIndex.coerceIn(0, queue(all).size - 1)) return null
        return insertIntoQueue(all.filter { it.id != id }, target, queueIndex)
    }

    fun moveToFront(all: List<Alias>, id: String): List<Alias>? = moveInQueue(all, id, 0)

    fun moveToBack(all: List<Alias>, id: String): List<Alias>? =
        moveInQueue(all, id, Int.MAX_VALUE)

    /** Changes the record of a used alias. */
    fun editRecord(all: List<Alias>, id: String, service: String?, note: String?): List<Alias>? {
        val target = all.firstOrNull { it.id == id } ?: return null
        if (!target.isUsed) return null
        val updated = target.copy(service = clean(service), note = clean(note))
        if (updated == target) return null
        return all.map { if (it.id == id) updated else it }
    }

    fun delete(all: List<Alias>, id: String): List<Alias>? =
        if (all.none { it.id == id }) null else all.filter { it.id != id }

    data class MergeResult(val list: List<Alias>, val added: Int, val skipped: Int)

    /**
     * Adds the entries of a backup to the current list. An entry whose address is
     * already present is skipped, and the local copy wins: importing never
     * overwrites a record the user has on this phone. Imported entries keep their
     * used/unused state; imported queue entries join the back of the queue, in the
     * backup's order. An id that clashes with a local one is replaced.
     */
    fun merge(all: List<Alias>, incoming: List<Alias>, newId: () -> String): MergeResult {
        val knownAddresses = all.mapTo(HashSet()) { key(it.address) }
        val knownIds = all.mapTo(HashSet()) { it.id }
        val added = ArrayList<Alias>()
        var skipped = 0
        for (entry in incoming) {
            if (!knownAddresses.add(key(entry.address))) {
                skipped++
                continue
            }
            val id = if (knownIds.add(entry.id)) entry.id else newId().also { knownIds.add(it) }
            added.add(entry.copy(id = id))
        }
        return MergeResult(all + added, added.size, skipped)
    }

    /** Trims user text; blank becomes `null` ("not recorded"). */
    fun clean(text: String?): String? = text?.trim()?.takeIf { it.isNotEmpty() }

    private fun key(address: String) = address.trim().lowercase()

    /**
     * Inserts [item] so that it becomes the [queueIndex]-th unused entry. Used
     * entries keep their positions; their order carries no meaning anyway.
     */
    private fun insertIntoQueue(rest: List<Alias>, item: Alias, queueIndex: Int): List<Alias> {
        val k = queueIndex.coerceAtLeast(0)
        var seen = 0
        for ((i, a) in rest.withIndex()) {
            if (a.isUsed) continue
            if (seen == k) return rest.subList(0, i) + item + rest.subList(i, rest.size)
            seen++
        }
        return rest + item
    }
}
