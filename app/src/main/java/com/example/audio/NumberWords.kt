package com.example.audio

/** Number words for spoken clips. 0..999 are whole clips; bigger numbers are joined from parts. */
object NumberWords {
    private val idUnits = listOf(
        "nol", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan",
        "sepuluh", "sebelas"
    )

    /** Indonesian words for 0..999. */
    fun id(n: Int): String {
        require(n in 0..999) { "0..999 only: $n" }
        return when {
            n < 12 -> idUnits[n]
            n < 20 -> idUnits[n - 10] + " belas"
            n < 100 -> {
                val t = idUnits[n / 10] + " puluh"
                if (n % 10 == 0) t else t + " " + idUnits[n % 10]
            }
            else -> {
                val h = if (n / 100 == 1) "seratus" else idUnits[n / 100] + " ratus"
                if (n % 100 == 0) h else h + " " + id(n % 100)
            }
        }
    }

    private val enUnits = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen",
        "nineteen"
    )
    private val enTens = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    /** English words for 0..999. */
    fun en(n: Int): String {
        require(n in 0..999) { "0..999 only: $n" }
        return when {
            n < 20 -> enUnits[n]
            n < 100 -> enTens[n / 10] + if (n % 10 == 0) "" else "-" + enUnits[n % 10]
            else -> enUnits[n / 100] + " hundred" + if (n % 100 == 0) "" else " " + en(n % 100)
        }
    }

    /** Indonesian ribu clip text for 1..999 ("seribu", "dua belas ribu"). */
    fun idRibu(n: Int): String = if (n == 1) "seribu" else id(n) + " ribu"

    fun idJuta(n: Int): String = id(n) + " juta"

    fun idMiliar(n: Int): String = id(n) + " miliar"

    /**
     * A whole number as clip parts: 0..999 is one part; bigger numbers are split into
     * "<n> miliar", "<n> juta", "<n> ribu" and the last 0..999.
     */
    fun partsId(value: Long): List<String> {
        if (value in 0..999) return listOf(id(value.toInt()))
        val out = ArrayList<String>()
        var rest = value
        val miliar = (rest / 1_000_000_000L)
        rest %= 1_000_000_000L
        if (miliar > 0) out += idMiliar((miliar % 1000).toInt().coerceAtLeast(1))
        val juta = (rest / 1_000_000L).toInt()
        rest %= 1_000_000L
        if (juta > 0) out += idJuta(juta)
        val ribu = (rest / 1000L).toInt()
        rest %= 1000L
        if (ribu > 0) out += idRibu(ribu)
        if (rest > 0) out += id(rest.toInt())
        return out
    }

    /** English parts: 0..999 whole, bigger numbers as "<n> thousand", "<n> million" and the rest. */
    fun partsEn(value: Long): List<String> {
        if (value in 0..999) return listOf(en(value.toInt()))
        val out = ArrayList<String>()
        var rest = value
        val bn = (rest / 1_000_000_000L)
        rest %= 1_000_000_000L
        if (bn > 0) out += en((bn % 1000).toInt().coerceAtLeast(1)) + " billion"
        val mn = (rest / 1_000_000L).toInt()
        rest %= 1_000_000L
        if (mn > 0) out += en(mn) + " million"
        val th = (rest / 1000L).toInt()
        rest %= 1000L
        if (th > 0) out += en(th) + " thousand"
        if (rest > 0) out += en(rest.toInt())
        return out
    }
}
