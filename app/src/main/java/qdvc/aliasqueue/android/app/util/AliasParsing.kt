package qdvc.aliasqueue.android.app.util

/**
 * Turns pasted text into alias addresses.
 *
 * People paste from all sorts of places (an alias service's web page, a note, an
 * email), so entries may be separated by new lines, spaces, commas or
 * semicolons, and may carry `mailto:` or angle brackets. Anything that still does
 * not look like an address afterwards is reported back rather than dropped
 * silently, so a typo is noticed before the alias is needed.
 */
object AliasParsing {

    data class Result(
        /** Recognised addresses, in input order, without repeats. */
        val valid: List<String>,
        /** Entries that did not look like an address, as typed. */
        val invalid: List<String>,
        /** How many recognised entries repeated an earlier one in the same input. */
        val repeated: Int,
    )

    private val SEPARATORS = Regex("""[\s,;]+""")

    // A practical address check rather than the full RFC 5322 grammar: a local
    // part of the characters alias services actually generate, one @, and a
    // dotted domain whose labels don't start or end with a hyphen.
    private val ADDRESS = Regex(
        """^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+$"""
    )

    private const val WRAPPERS = "<>()[]\"'"

    fun parse(text: String): Result {
        val valid = ArrayList<String>()
        val invalid = ArrayList<String>()
        val seen = HashSet<String>()
        var repeated = 0
        for (raw in text.split(SEPARATORS)) {
            if (raw.isEmpty()) continue
            val token = normalise(raw)
            if (token.isEmpty()) continue
            if (!isAddress(token)) {
                invalid.add(raw)
                continue
            }
            if (!seen.add(token.lowercase())) {
                repeated++
                continue
            }
            valid.add(token)
        }
        return Result(valid, invalid, repeated)
    }

    /** Strips `mailto:`, wrapping brackets or quotes, and trailing sentence punctuation. */
    fun normalise(token: String): String {
        // Peel repeatedly, because the layers come in any order: "<mailto:x@y.com>."
        // has a full stop outside the bracket, "(x@y.com.)" one inside it. An address
        // can't end in a dot, so a trailing one is always the end of a sentence.
        var t = token.trim()
        while (true) {
            val before = t
            t = t.trim { it in WRAPPERS }.trimEnd('.', ':', '!', '?')
            if (t.startsWith("mailto:", ignoreCase = true)) t = t.substring("mailto:".length)
            if (t == before) return t
        }
    }

    fun isAddress(text: String): Boolean = ADDRESS.matches(text)
}
