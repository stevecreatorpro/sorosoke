package ng.sorosoke.voice

import java.text.Normalizer

/**
 * Turns text into the character IDs the VITS voice models were trained on
 * (Coqui "basic_cleaners": lowercase + collapse spaces; unknown characters are dropped;
 * a blank token is placed between characters).
 */
class VoiceTokenizer(vocab: List<String>, private val blankId: Int?) {
    private val ids: Map<String, Int> = vocab.withIndex().associate { (i, c) -> c to i }

    fun encode(text: String): LongArray {
        val clean = Normalizer.normalize(text, Normalizer.Form.NFC)
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()
        val chars = mutableListOf<Int>()
        var i = 0
        while (i < clean.length) {
            val cp = clean.codePointAt(i)
            val ch = String(Character.toChars(cp))
            ids[ch]?.let { chars += it }
            i += Character.charCount(cp)
        }
        if (blankId == null) return chars.map { it.toLong() }.toLongArray()
        val out = LongArray(chars.size * 2 + 1) { blankId.toLong() }
        chars.forEachIndexed { j, id -> out[j * 2 + 1] = id.toLong() }
        return out
    }
}
