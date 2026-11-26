package ng.sorosoke.voice

/**
 * Spells numbers as words, because the built-in voices cannot read digits.
 * Covers the temperature range the app speaks (Yoruba 0–50 from a table; Hausa, Igbo, Pidgin 0–999).
 * These word lists should be reviewed by native speakers before a store release.
 */
object NumberWords {

    private val YORUBA = listOf(
        "òdo", "ọ̀kan", "èjì", "ẹ̀ta", "ẹ̀rin", "àrún", "ẹ̀fà", "èje", "ẹ̀jọ", "ẹ̀sán",
        "ẹ̀wá", "ọ̀kànlá", "èjìlá", "ẹ̀tàlá", "ẹ̀rìnlá", "ẹ̀ẹ́dógún", "ẹẹ́rìndínlógún", "ẹẹ́tàdínlógún", "éèjìdínlógún", "ọ̀kàndínlógún",
        "ogún", "ọ̀kànlélógún", "èjìlélógún", "ẹ̀tàlélógún", "ẹ̀rìnlélógún", "ẹ̀ẹ́dọ́gbọ̀n", "ẹẹ́rìndínlọ́gbọ̀n", "ẹẹ́tàdínlọ́gbọ̀n", "éèjìdínlọ́gbọ̀n", "ọ̀kàndínlọ́gbọ̀n",
        "ọgbọ̀n", "ọ̀kànlélọ́gbọ̀n", "èjìlélọ́gbọ̀n", "ẹ̀tàlélọ́gbọ̀n", "ẹ̀rìnlélọ́gbọ̀n", "ẹ̀ẹ́dógójì", "ẹẹ́rìndínlógójì", "ẹẹ́tàdínlógójì", "éèjìdínlógójì", "ọ̀kàndínlógójì",
        "ogójì", "ọ̀kànlélógójì", "èjìlélógójì", "ẹ̀tàlélógójì", "ẹ̀rìnlélógójì", "ẹ̀ẹ́dàádọ́ta", "ẹẹ́rìndínláàádọ́ta", "ẹẹ́tàdínláàádọ́ta", "éèjìdínláàádọ́ta", "ọ̀kàndínláàádọ́ta",
        "àádọ́ta",
    )

    private val HAUSA_ONES = listOf("sifili", "ɗaya", "biyu", "uku", "huɗu", "biyar", "shida", "bakwai", "takwas", "tara")
    private val HAUSA_TENS = listOf("", "goma", "ashirin", "talatin", "arba'in", "hamsin", "sittin", "saba'in", "tamanin", "casa'in")

    private val EN_ONES = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
    )
    private val EN_TENS = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    private val IGBO_ONES = listOf("efu", "otu", "abụọ", "atọ", "anọ", "ise", "isii", "asaa", "asatọ", "itoolu")

    fun spell(lang: String, n: Int): String {
        val negative = n < 0
        val v = kotlin.math.abs(n)
        val words = when (lang) {
            "yo" -> if (v < YORUBA.size) YORUBA[v] else v.toString().map { YORUBA[it - '0'] }.joinToString(" ")
            "ha" -> hausa(v)
            "ig" -> igbo(v)
            "pcm" -> english(v) // Naija uses English numbers
            else -> v.toString()
        }
        if (!negative) return words
        val minus = when (lang) { "yo" -> "ìyọkúrò"; "ha" -> "debe"; "ig" -> "mwepu"; else -> "minus" }
        return "$minus $words"
    }

    private fun hausa(n: Int): String = when {
        n < 10 -> HAUSA_ONES[n]
        n < 20 -> if (n == 10) "goma" else "goma sha ${HAUSA_ONES[n - 10]}"
        n < 100 -> HAUSA_TENS[n / 10] + if (n % 10 == 0) "" else " da ${HAUSA_ONES[n % 10]}"
        n < 1000 -> {
            val h = if (n / 100 == 1) "ɗari" else "ɗari ${HAUSA_ONES[n / 100]}"
            h + if (n % 100 == 0) "" else " da ${hausa(n % 100)}"
        }
        else -> n.toString().map { HAUSA_ONES[it - '0'] }.joinToString(" ")
    }

    private fun english(n: Int): String = when {
        n < 20 -> EN_ONES[n]
        n < 100 -> EN_TENS[n / 10] + if (n % 10 == 0) "" else " ${EN_ONES[n % 10]}"
        n < 1000 -> "${EN_ONES[n / 100]} hundred" + if (n % 100 == 0) "" else " ${english(n % 100)}"
        else -> n.toString().map { EN_ONES[it - '0'] }.joinToString(" ")
    }

    private fun igbo(n: Int): String = when {
        n < 10 -> IGBO_ONES[n]
        n < 100 -> {
            val tens = if (n / 10 == 1) "iri" else "iri ${IGBO_ONES[n / 10]}"
            tens + if (n % 10 == 0) "" else " na ${IGBO_ONES[n % 10]}"
        }
        n < 1000 -> {
            val h = if (n / 100 == 1) "narị" else "narị ${IGBO_ONES[n / 100]}"
            h + if (n % 100 == 0) "" else " na ${igbo(n % 100)}"
        }
        else -> n.toString().map { IGBO_ONES[it - '0'] }.joinToString(" ")
    }

    /** Replaces every number in [text] with words. */
    fun spellAll(lang: String, text: String): String =
        Regex("-?\\d+").replace(text) { spell(lang, it.value.toInt()) }
}
