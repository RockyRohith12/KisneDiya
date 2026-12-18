package com.kisnediya.app.domain

import java.security.SecureRandom

/**
 * Same rules as core/codes.py in the Python kit.
 * Six-character codes; any two differ in at least MIN_DIFF places,
 * so a damaged reading still points to only one copy.
 */
object Codes {
    const val ALPHABET = "ACDEFHJKLMNPQRTUVWXY3479"   // no look-alikes such as 0/O, 5/S, 8/B
    const val LENGTH = 6
    const val MIN_DIFF = 4
    const val UNREADABLE = '?'

    private val random = SecureRandom()

    fun differences(a: String, b: String): Int = a.zip(b).count { (x, y) -> x != y }

    fun newCode(existing: Collection<String>, maxTries: Int = 100_000): String {
        repeat(maxTries) {
            val code = buildString { repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) } }
            if (existing.all { differences(code, it) >= MIN_DIFF }) return code
        }
        error("Could not find a free code. The log is too full.")
    }

    /** "k7?4m?" or "KD:K7?4M?" -> "K7?4M?". Returns null if it is not six places. */
    fun cleanReading(text: String): String? {
        var t = text.trim().uppercase().replace(" ", "").replace("-", "")
        if (t.startsWith("KD:")) t = t.substring(3)
        if (t.length != LENGTH) return null
        return t.map { if (it in ALPHABET) it else UNREADABLE }.joinToString("")
    }
}
