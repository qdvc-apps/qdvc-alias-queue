package qdvc.aliasqueue.android.app.util

/** One piece of an address as it is read aloud: what is written, and what to say. */
data class SpellToken(val text: String, val spoken: String)

/**
 * Spells an address out for reading aloud — at a hotel desk, or on the phone.
 *
 * Alias addresses are random strings, which is exactly what is hard to say and
 * hear correctly, so the local part (before the @) is spelled one character at a
 * time with the NATO phonetic alphabet. The domain is usually an ordinary,
 * sayable name (`duck.com`, `mozmail.com`), so it is kept as whole words with
 * "dot" between them.
 */
object Spelling {

    private val NATO = listOf(
        "Alfa", "Bravo", "Charlie", "Delta", "Echo", "Foxtrot", "Golf", "Hotel",
        "India", "Juliett", "Kilo", "Lima", "Mike", "November", "Oscar", "Papa",
        "Quebec", "Romeo", "Sierra", "Tango", "Uniform", "Victor", "Whiskey",
        "X-ray", "Yankee", "Zulu",
    )

    private val DIGITS = listOf(
        "Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
    )

    private val SYMBOLS = mapOf(
        '.' to "dot",
        '-' to "dash",
        '_' to "underscore",
        '+' to "plus",
        '@' to "at",
    )

    fun spell(address: String): List<SpellToken> {
        val at = address.lastIndexOf('@')
        if (at < 0) return address.map(::spellChar)
        val local = address.substring(0, at)
        val domain = address.substring(at + 1)
        return local.map(::spellChar) + SpellToken("@", "at") + domainTokens(domain)
    }

    private fun domainTokens(domain: String): List<SpellToken> {
        val out = ArrayList<SpellToken>()
        for (label in domain.split('.')) {
            if (label.isEmpty()) continue
            if (out.isNotEmpty()) out.add(SpellToken(".", "dot"))
            out.add(SpellToken(label, label.lowercase()))
        }
        return out
    }

    fun spellChar(c: Char): SpellToken {
        val text = c.toString()
        return when (c) {
            in 'a'..'z' -> SpellToken(text, NATO[c - 'a'])
            in 'A'..'Z' -> SpellToken(text, "Capital " + NATO[c - 'A'])
            in '0'..'9' -> SpellToken(text, DIGITS[c - '0'])
            else -> SpellToken(text, SYMBOLS[c] ?: text)
        }
    }
}
