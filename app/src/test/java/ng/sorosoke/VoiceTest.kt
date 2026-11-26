package ng.sorosoke

import ng.sorosoke.voice.NumberWords
import ng.sorosoke.voice.VoiceTokenizer
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VoiceTest {

    /** The app must produce exactly the IDs the Python training code produces for the same text. */
    @Test fun tokenizerMatchesTrainingCode() {
        for (lang in listOf("yo", "ha", "ig", "pcm")) {
            val json = JSONObject(javaClass.classLoader!!.getResource("voices/$lang.json").readText())
            val v = json.getJSONArray("vocab")
            val tok = VoiceTokenizer((0 until v.length()).map { v.getString(it) }, json.getInt("blank_id"))
            val refs = json.getJSONObject("reference_ids")
            for (text in refs.keys()) {
                val arr = refs.getJSONArray(text)
                val expected = LongArray(arr.length()) { arr.getLong(it) }
                assertArrayEquals("$lang: \"$text\"", expected, tok.encode(text))
            }
        }
    }

    @Test fun numbersBecomeWords() {
        assertEquals("ọgbọ̀n", NumberWords.spell("yo", 30))
        assertEquals("ọ̀kànlélọ́gbọ̀n", NumberWords.spell("yo", 31))
        assertEquals("talatin da ɗaya", NumberWords.spell("ha", 31))
        assertEquals("goma sha biyu", NumberWords.spell("ha", 12))
        assertEquals("iri atọ na otu", NumberWords.spell("ig", 31))
        assertEquals("iri na ise", NumberWords.spell("ig", 15))
        assertEquals("thirty one", NumberWords.spell("pcm", 31))
        assertEquals("Lagos now: Sun dey, twenty nine degree.", NumberWords.spellAll("pcm", "Lagos now: Sun dey, 29 degree."))
        assertEquals("Kano yanzu: zafi, digiri talatin da huɗu.", NumberWords.spellAll("ha", "Kano yanzu: zafi, digiri 34."))
    }

    @Test fun spokenTextHasNoDigitsForEveryTemperature() {
        for (lang in listOf("yo", "ha", "ig", "pcm")) for (t in -5..60) {
            assertFalse("$lang $t", NumberWords.spellAll(lang, "temp $t").any { it.isDigit() })
        }
    }
}
