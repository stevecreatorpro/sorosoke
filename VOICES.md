# Voices for Yoruba, Hausa and Igbo — research and recommendation

**Problem:** most Android phones have no Yoruba, Hausa or Igbo text-to-speech voice, and Google's
"Speech Services" does not offer them for download. So "Hear am" could not speak those languages.

**What Sorosoke does now (v1.1.0):** it ships its own offline voices for all three languages
inside the app. Nothing to download, no internet needed, works on any phone with Android 7.0+.
English and Pidgin still use the phone's built-in English voice.

## Top 3 ways (ranked)

### 1. Bundle open neural voices inside the app ✅ implemented
- **What:** VITS "Open Bible" voices for Hausa, Yoruba and Igbo by `multilingual-tts` on Hugging Face,
  converted to ONNX, shrunk to int8 (38 MB each) and run on-device with Microsoft ONNX Runtime.
- **Pros:** works offline on every phone; free; all three languages; license allows commercial use
  (CC BY-SA 4.0, with attribution); speech is generated live, so it can say any town name.
- **Cons:** APK is ~131 MB; the voices are trained on Bible readings, so the style is formal;
  quality is good but not studio-grade.
- **Checked:** each voice was run through Meta's MMS speech recogniser, which transcribed the
  sentences back almost word for word. On a desktop CPU, speech starts in about 1 second.

### 2. Cloud voice API (best quality, needs internet)
- **What:** a Nigerian speech API such as **Spitch** (Yoruba, Hausa, Igbo, English), or **ElevenLabs**
  / **9jaLingo**, which advertise Nigerian-language voices.
- **Pros:** most natural voices; small app.
- **Cons:** needs internet and a paid API key; the key must sit on a small server you run
  (never inside the app); costs grow with users. Prices were not public at the time of research.
- **When:** as an optional "HD voice" for users with data.

### 3. Record native speakers for the fixed phrases
- **What:** pay Yoruba, Hausa and Igbo voice artists to record the app's fixed sentences
  (conditions, advice, numbers) and stitch the clips together.
- **Pros:** most natural and fully offline; no licence questions; tiny files.
- **Cons:** cannot say arbitrary town names; every new sentence needs a new recording session.
- **When:** for the alert messages and the most common phrases, alongside option 1.

## Options looked at and not chosen
| Option | Why not |
|---|---|
| Meta **MMS-TTS** (`facebook/mms-tts-yor`, `-hau`) | Good, but licence is **non-commercial** (CC BY-NC 4.0) and there is **no Igbo** model. |
| `rnjema-unima/mms-tts-ibo-baseline` | Not actually Igbo: it is an untrained copy of the Yoruba model. |
| `nexusbert/igbo-mms-tts` | Real Igbo voice, but **no licence** stated, so it cannot be redistributed. |
| **AfriSpeech africa-tts** (92 African languages) | Non-commercial licence; 316M parameters is too big/slow for phones; Android support not finished. |
| Phone voice apps / Google voice packs | Yoruba/Hausa/Igbo voices are not offered on most phones. |
| sherpa-onnx TTS engine APK | Would make users install a second app; no ready-made Yoruba/Hausa/Igbo packs found. |

## How the bundled voices were built
1. Download `multilingual-tts/VITS-OpenBible-{Yoruba,Hausa,Igbo}` (Coqui TTS checkpoints).
2. Export each to ONNX with Coqui's `Vits.export_onnx()`.
3. Quantize to int8 with `onnxruntime.quantization.quantize_dynamic` (114 MB → 38 MB each).
4. Verify intelligibility with `facebook/mms-1b-all` speech recognition.
5. Ship as `app/src/main/assets/voices/{yo,ha,ig}.onnx` with a small JSON (alphabet, sample rate).

The app spells numbers as words before speaking (`voice/NumberWords.kt`), because these voices
cannot read digits. The number words should be reviewed by native speakers.

## Licences
- App code: MIT (see `LICENSE`).
- Voice models in `app/src/main/assets/voices/`: **CC BY-SA 4.0**, from
  [multilingual-tts/VITS-OpenBible-Yoruba](https://huggingface.co/multilingual-tts/VITS-OpenBible-Yoruba),
  [-Hausa](https://huggingface.co/multilingual-tts/VITS-OpenBible-Hausa) and
  [-Igbo](https://huggingface.co/multilingual-tts/VITS-OpenBible-Igbo), trained on the
  [Open Bible](https://huggingface.co/datasets/davidguzmanr/open-bible-resources) corpus.
  The converted int8 versions are shared under the same licence.

## Sources
- [multilingual-tts/VITS-OpenBible-Igbo](https://huggingface.co/multilingual-tts/VITS-OpenBible-Igbo)
- [facebook/mms-tts-yor (licence: CC BY-NC 4.0)](https://huggingface.co/facebook/mms-tts-yor)
- [facebook/mms-tts README](https://huggingface.co/facebook/mms-tts/blob/main/README.md)
- [rnjema-unima/mms-tts-ibo-baseline](https://huggingface.co/rnjema-unima/mms-tts-ibo-baseline)
- [AfriSpeech/africa-tts](https://huggingface.co/AfriSpeech/africa-tts) · [GitHub](https://github.com/AfriSpeech/africa-tts)
- [k2-fsa/sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) · [MMS docs](https://k2-fsa.github.io/sherpa/onnx/tts/mms.html) · [TTS engine APKs](https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html)
- [Cencori and Spitch speech models for African languages](https://www.connectingafrica.com/ai/cencori-spitch-build-speech-ai-models-for-african-languages)
- [ElevenLabs Yoruba TTS](https://elevenlabs.io/text-to-speech/yoruba)
- [9jaLingo TTS](https://9jalingo-9jalingotts-2.hf.space)
