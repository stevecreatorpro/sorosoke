# Sorosoke — Weather Wey Sabi Your Language

![Sorosoke logo](assets/sorosoke_logo_512.png)

> **Sorosoke** (Yoruba: *"speak up / speak louder"*) is an Android weather forecast app that gives weather reports and alerts in **Nigerian Pidgin, Hausa, Yoruba and Igbo**, with English as a fallback.

---

## 1. Background research

### 1.1 Why this app is needed
- Nigeria has over 220 million people and 500+ languages. **Hausa** (~80M+ speakers, mostly in the North), **Yoruba** (~45M, South-West) and **Igbo** (~30M, South-East) are the three major languages. **Nigerian Pidgin** (Naijá) is spoken by roughly 100M+ people as a lingua franca across the country.
- Many farmers, traders, fishermen, okada and keke riders, and rural residents are not comfortable reading English weather apps. Yet weather decides planting, harvesting, travel and flood safety.
- NiMet (Nigerian Meteorological Agency) puts out the Seasonal Climate Prediction (SCP) and daily forecasts, but they mostly reach people in English through the media. Floods like the 2012 and 2022 events, plus heat waves and harmattan dust, show how much local-language early warnings matter.
- Android has over 85% of Nigeria's smartphone market. Many of those phones are entry-level (1–3 GB RAM), and mobile data is expensive and patchy. The app must be **light, work offline, and use little data**.

### 1.2 Who will use it
| Persona | Need |
|---|---|
| Farmer in Kano (Hausa) | When to expect rain onset, dry spells, planting advice |
| Market trader in Onitsha (Igbo) | Whether to cover goods today because of rain |
| Commuter in Lagos (Pidgin/Yoruba) | Flood and traffic-rain warnings |
| Elderly / low-literacy user | **Voice** readout instead of text |

### 1.3 Language considerations
- **Diacritics and tone marks**: Yoruba (ẹ, ọ, ṣ, tone marks à á), Igbo (ị, ọ, ụ, ṅ), and Hausa hooked letters (ɓ, ɗ, ƙ, ƴ). Use fonts that support them fully, such as **Noto Sans**, and keep all text in UTF‑8.
- **Weather vocabulary** (have native speakers check every word):

| English | Pidgin | Hausa | Yoruba | Igbo |
|---|---|---|---|---|
| Rain | Rain / Rain go fall | Ruwan sama | Òjò | Mmiri ozuzo |
| Sun / Sunny | Sun go hot well well | Rana | Òòrùn | Anwụ |
| Hot | E hot | Zafi | Ooru / Gbóná | Okpomọkụ |
| Cold | E cold | Sanyi | Òtútù | Oyi |
| Wind | Breeze | Iska | Afẹ́fẹ́ | Ikuku |
| Cloud | Cloud | Gajimare | Ìkùukù | Igwe ojii |
| Thunder | Thunder | Tsawa | Àrá | Égbè eluigwe |
| Harmattan | Harmattan / Dust | Hunturu / Bazara | Ọyẹ́ | Ụgụrụ |
| Flood | Flood | Ambaliyar ruwa | Àgbàrá / Omíyalé | Idei mmiri |
| Today | Today | Yau | Òní | Taa |
| Tomorrow | Tomorrow | Gobe | Ọ̀la | Echi |

- **Example forecast sentences** (from templates, not word-for-word machine translation):
  - EN: *"Heavy rain expected this afternoon in Lagos. Carry umbrella."*
  - Pidgin: *"Heavy rain go fall for Lagos this afternoon o. Carry umbrella."*
  - Hausa: *"Ana sa ran ruwan sama mai ƙarfi a Legas da rana. Ka ɗauki laima."*
  - Yoruba: *"Òjò ńlá máa rọ̀ ní Èkó ní ọ̀sán yìí. Mú agboòrùn dání."*
  - Igbo: *"Mmiri ozuzo dị ukwuu ga-ezo n'Eko n'ehihie a. Buru nche anwụ."*

> ⚠️ **Translation strategy**: Weather data is structured (condition code + numbers). Build **pre-translated sentence templates** with placeholders (`{city}`, `{temp}`, `{time}`) and have native speakers write and check them. That is more accurate than live machine translation. Use MT (e.g. Google Translate, Meta NLLB, or Masakhane models) only for rare free-text alerts, and label that text as such.

### 1.4 Voice (text-to-speech)
- Android's built-in TTS does not reliably support Hausa, Yoruba or Igbo voices on most devices.
- Options:
  1. **Pre-recorded audio clips** of each template phrase and number, read by native voice actors and stitched together. Works offline and sounds natural. *(Recommended for the MVP.)*
  2. **Cloud TTS**: Google Cloud TTS (check current language support), Meta **MMS‑TTS** (has `hau`, `yor`, `ibo` models and can be self-hosted), or local providers such as Spitch.
  3. On-device: export MMS‑TTS or Piper models to ONNX/TFLite. This is heavier on storage.

### 1.5 Weather data sources
| Source | Notes |
|---|---|
| **Open-Meteo** | Free, no API key, hourly and daily forecasts. Good for the MVP |
| **OpenWeatherMap** | Free tier, includes condition codes and alerts |
| **Tomorrow.io / WeatherAPI.com** | Free tiers, good hyperlocal data |
| **NiMet** | Official Nigerian forecasts and flood/SCP bulletins. Seek a partnership or scrape their public bulletins |
| **NIHSA** | Annual Flood Outlook from the Nigeria Hydrological Services Agency |

---

## 2. App features

### MVP
1. **Language picker on first launch**: Pidgin · Hausa · Yorùbá · Igbo · English, each with a flag-free icon and an audio greeting.
2. **Current weather**: temperature, condition, an icon, and a one-line local-language summary.
3. **Hourly (24h) and 7-day forecast.**
4. **"Hear am" (🔊) button** that reads the forecast aloud.
5. **GPS location**, plus manual search of Nigerian states and LGAs.
6. **Offline cache**: shows the last forecast with a "last updated" time.
7. **Severe weather alerts** as push notifications in the chosen language (heavy rain, flood, heat, harmattan dust).

### Phase 2
- **Farmer mode**: rain onset/cessation, dry-spell warnings, planting tips (from NiMet SCP).
- **SMS / USSD fallback** for feature phones (via Africa's Talking).
- Home-screen **widget**.
- Community reports ("E dey rain for my area").
- Dark mode and large-text accessibility mode.

---

## 3. Technical architecture

```
┌───────────────────────────── Android App (Kotlin) ─────────────────────────────┐
│ UI: Jetpack Compose  ──>  ViewModel (StateFlow)  ──>  Repository              │
│                                                     ├─ Remote: Retrofit/Ktor   │
│                                                     ├─ Local: Room DB cache    │
│                                                     └─ Localizer (templates)   │
│ WorkManager (periodic refresh + alerts)   Media3/ExoPlayer (voice clips)        │
└──────────────────────────────────────────────────────────────────────────────────┘
                 │
                 ▼  (optional) Sorosoke Backend — Firebase Functions / Ktor
        - Aggregates Open-Meteo + NiMet + NIHSA
        - Sends alerts via Firebase Cloud Messaging per language topic
        - Hosts TTS audio (MMS-TTS) and template updates (Remote Config)
```

### Tech stack
| Layer | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Clean Architecture, Hilt for DI |
| Networking | Retrofit + OkHttp + kotlinx.serialization |
| Storage | Room (forecast cache), DataStore (settings) |
| Background | WorkManager |
| Location | Fused Location Provider |
| Push | Firebase Cloud Messaging |
| Audio | Media3 ExoPlayer |
| Min SDK | 24 (Android 7.0), to cover older phones |
| APK size target | < 15 MB (use Android App Bundle) |

### Project structure
```
sorosoke/
├── app/src/main/
│   ├── java/ng/sorosoke/
│   │   ├── data/        (api/, db/, repository/)
│   │   ├── domain/      (model/, usecase/)
│   │   ├── localization/ForecastPhraseBuilder.kt
│   │   ├── ui/          (home/, forecast/, settings/, theme/)
│   │   └── worker/WeatherSyncWorker.kt
│   ├── res/
│   │   ├── values/strings.xml          (English)
│   │   ├── values-pcm/strings.xml      (Nigerian Pidgin)
│   │   ├── values-ha/strings.xml       (Hausa)
│   │   ├── values-yo/strings.xml       (Yoruba)
│   │   ├── values-ig/strings.xml       (Igbo)
│   │   └── raw/                        (voice clips: yo_rain_heavy.mp3 …)
│   └── assets/fonts/NotoSans-*.ttf
```

### Localization: per-app language
Android 13+ supports per-app language through `LocaleManager`. Use AppCompat for older versions:

```xml
<!-- res/xml/locales_config.xml -->
<locale-config xmlns:android="http://schemas.android.com/apk/res/android">
    <locale android:name="en"/>
    <locale android:name="pcm"/>
    <locale android:name="ha"/>
    <locale android:name="yo"/>
    <locale android:name="ig"/>
</locale-config>
```

```kotlin
// Switch language
AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("yo"))
```

```xml
<!-- values-pcm/strings.xml -->
<string name="rain_heavy">Heavy rain go fall for %1$s by %2$s o. Carry umbrella!</string>
<!-- values-ha/strings.xml -->
<string name="rain_heavy">Ana sa ran ruwan sama mai ƙarfi a %1$s da %2$s. Ka ɗauki laima!</string>
<!-- values-yo/strings.xml -->
<string name="rain_heavy">Òjò ńlá máa rọ̀ ní %1$s ní %2$s. Mú agboòrùn dání!</string>
<!-- values-ig/strings.xml -->
<string name="rain_heavy">Mmiri ozuzo dị ukwuu ga-ezo na %1$s n\'oge %2$s. Buru nche anwụ!</string>
```

### Mapping weather codes to phrases
```kotlin
fun phraseFor(code: Int): Int = when (code) {          // Open-Meteo WMO codes
    0 -> R.string.sky_clear
    1, 2, 3 -> R.string.cloudy
    45, 48 -> R.string.fog_or_haze                      // also harmattan haze
    51, 53, 55, 61 -> R.string.rain_light
    63, 65, 80, 81, 82 -> R.string.rain_heavy
    95, 96, 99 -> R.string.thunderstorm
    else -> R.string.weather_unknown
}
```

### Sample API call (Open-Meteo)
```
https://api.open-meteo.com/v1/forecast?latitude=6.52&longitude=3.37
  &current=temperature_2m,weather_code,relative_humidity_2m,wind_speed_10m
  &hourly=temperature_2m,precipitation_probability,weather_code
  &daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum
  &timezone=Africa/Lagos
```

---

## 4. Branding

- **Name**: Sorosoke. It is a Yoruba word that became a Nigerian rallying cry meaning *"speak up"*. It fits an app that *speaks* the weather in your own language.
- **Logo**: a navy-and-gold embroidered Yoruba **fila** cap with its crown folded to one side, on a warm ivory background. Source file: [`assets/sorosoke_logo_512.png`](assets/sorosoke_logo_512.png).
  - Export as an Android **adaptive icon**: foreground = cap, background = green. Generate it in Android Studio via *Image Asset* at 108×108dp.
- **Colours**:
  | Role | Hex |
  |---|---|
  | Primary (Naija green) | `#0B7A3B` |
  | Cap burgundy | `#7B1E3A` |
  | Sun gold (accent) | `#FFC83D` |
  | Background | `#F7F5EF` |
- **Tagline**: *"Sorosoke — Weather wey sabi your language."*
- **Font**: Noto Sans (full diacritic support).

---

## 5. Development roadmap

| Phase | Weeks | Deliverables |
|---|---|---|
| 0. Research and language work | 1–3 | Hire 1 native-speaker reviewer per language; finalise glossary and ~60 phrase templates |
| 1. Core app | 4–8 | Compose UI, Open-Meteo integration, Room cache, language picker, string resources |
| 2. Voice | 9–11 | Record or generate audio clips; build the "Hear am" player |
| 3. Alerts | 12–13 | WorkManager + FCM topics per language/state; NiMet/NIHSA alert ingestion |
| 4. Testing | 14–15 | Field test with users in Lagos, Kano, Enugu and Ibadan; test on low-end devices and 2G/3G |
| 5. Launch | 16 | Google Play release (Nigeria), privacy policy, Play Store listing in all 5 languages |

---

## 6. Testing checklist
- [ ] Diacritics render correctly on Android 7–15 and on Tecno, Infinix, itel and Samsung phones
- [ ] Every string is reviewed by a native speaker (no raw machine translation)
- [ ] App works offline and shows the cached forecast
- [ ] Data used per refresh is under 50 KB
- [ ] Voice clips are clear and correctly pronounced
- [ ] Alerts arrive in the user's chosen language
- [ ] Accessibility: TalkBack labels, large text, colour contrast

---

## 7. Legal and privacy
- Comply with the **Nigeria Data Protection Act (NDPA) 2023**: get consent for location and store only coarse location.
- Credit data providers (e.g. "Weather data by Open-Meteo.com", CC BY 4.0).
- State clearly that official warnings come from NiMet/NIHSA/NEMA.

---

## 8. Monetization (optional)
- Free core app; non-intrusive local ads (AdMob).
- Partnerships with agritech firms, insurers (weather-index insurance), NGOs and state emergency agencies (SEMA).
- Premium farmer-advisory subscription paid through Paystack/Flutterwave.

---

## 9. Key resources
- Open-Meteo API docs — https://open-meteo.com/en/docs
- NiMet — https://nimet.gov.ng
- NIHSA Annual Flood Outlook — https://nihsa.gov.ng
- Android per-app language preferences — https://developer.android.com/guide/topics/resources/app-languages
- Meta MMS (speech models for Hausa, Yoruba, Igbo) — https://huggingface.co/facebook/mms-tts
- Masakhane (African NLP community) — https://www.masakhane.io
- Noto fonts — https://fonts.google.com/noto

---

*Sorosoke: make weather talk to everybody, for the language wey dem understand.* 🇳🇬
