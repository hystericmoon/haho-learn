package com.example.data

import java.math.BigDecimal

/**
 * Normalizes typed number answers using Indonesian conventions:
 * "." groups thousands ("1.000" = 1000) and "," is the decimal mark ("0,5" = 0.5).
 */
internal object AnswerNormalizer {
    private val thousandsGrouping = Regex("""^\d{1,3}(\.\d{3})+(,\d+)?$""")
    private val plainNumber = Regex("""^-?\d+(\.\d+)?$""")

    fun normalize(raw: String): String {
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
