package com.example.data

import java.math.BigDecimal

/**
 * Normalizes typed number answers using Indonesian conventions:
 * "." groups thousands ("1.000" = 1000) and "," is the decimal mark ("0,5" = 0.5).
 */
internal object AnswerNormalizer {
    private val thousandsGrouping = Regex("""^\d{1,3}(\.\d{3})+(,\d+)?$""")
    private val plainNumber = Regex("""^-?\d+(\.\d+)?$""")

    private val fractionLike = Regex("""^-?(\d+ )?\d+/\d+$""")

    /** Extra keypad keys (besides digits) needed to type [answer]: any of "/", " ", ",", "-". */
    fun extraKeysFor(answer: String): List<String> {
        val a = answer.trim()
        val keys = mutableListOf<String>()
        if (a.contains('/')) keys += "/"
        if (a.contains(' ')) keys += " "
        if (a.contains(',')) keys += ","
        if (a.contains('-')) keys += "-"
        return keys
    }

    private fun collapse(raw: String) = raw.trim().replace(Regex("""\s+"""), " ")

    fun normalize(raw: String): String {
        val spaced = collapse(raw)
        if (fractionLike.matches(spaced)) return spaced
        val compact = raw.trim().filterNot { it.isWhitespace() }
        val ungrouped = if (thousandsGrouping.matches(compact)) compact.replace(".", "") else compact
        return ungrouped.replace(',', '.').lowercase()
    }

    private fun toNumber(normalized: String): BigDecimal? =
        if (plainNumber.matches(normalized)) normalized.toBigDecimalOrNull() else null

    fun isEquivalent(typed: String, expected: String): Boolean {
        val a = normalize(typed)
        val b = normalize(expected)
        val na = toNumber(a)
        val nb = toNumber(b)
        return if (na != null && nb != null) na.compareTo(nb) == 0 else a == b
    }
}
