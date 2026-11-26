package ng.sorosoke

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ng.sorosoke.data.Place
import ng.sorosoke.ui.LanguagePicker
import ng.sorosoke.ui.MainViewModel
import ng.sorosoke.ui.SorosokeTheme
import ng.sorosoke.ui.VoiceHelpDialog
import ng.sorosoke.ui.SettingsSheet
import ng.sorosoke.ui.SettingsState
import ng.sorosoke.notify.DailyReport
import ng.sorosoke.notify.Notifier
import ng.sorosoke.voice.NativeVoice
import ng.sorosoke.ui.WeatherScreen

class MainActivity : AppCompatActivity() {

    private val vm: MainViewModel by viewModels()
    private lateinit var speaker: Speaker
    private lateinit var nativeVoice: NativeVoice
    private var preparingVoice by mutableStateOf(false)
    private var settings by mutableStateOf<SettingsState?>(null)
    private var showPicker by mutableStateOf(false)
    /** Non-null while the voice guide is open; the Boolean is true when the phone has no voice engine at all. */
    private var voiceHelp by mutableStateOf<Pair<Boolean, Boolean>?>(null)

    private val locationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) useMyLocation()
    }
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        speaker = Speaker(this)
        nativeVoice = NativeVoice(this)
        lifecycleScope.launch { ng.sorosoke.widget.WeatherWidget.refreshAll(applicationContext) } // e.g. after a language change
        showPicker = !vm.repo.languageChosen

        // Ask for notification permission only once the user is past the first-run language screen.
        if (!showPicker && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        setContent {
            SorosokeTheme {
                Surface {
                    val state by vm.state.collectAsStateWithLifecycle()
                    if (showPicker) {
                        LanguagePicker { lang ->
                            vm.repo.languageChosen = true
                            showPicker = false
                            Language.apply(lang) // recreates the activity in the new language
                        }
                    } else {
                        WeatherScreen(
                            state = state,
                            onRefresh = vm::refresh,
                            onSearch = vm::search,
                            onChoose = vm::choose,
                            onMyLocation = ::requestLocation,
                            preparingVoice = preparingVoice,
                            onSpeak = { text ->
                                val lang = Language.current()
                                if (NativeVoice.supports(lang.tag)) {
                                    speakBuiltIn(lang, text)
                                    return@WeatherScreen
                                }
                                when (speaker.speak(text, lang)) {
                                    Speaker.Result.SPOKEN -> Unit
                                    Speaker.Result.NOT_READY -> Toast.makeText(this, R.string.loading, Toast.LENGTH_SHORT).show()
                                    Speaker.Result.NO_ENGINE -> voiceHelp = true to true
                                    Speaker.Result.MISSING_VOICE -> voiceHelp = true to false
                                }
                            },
                            onChangeLanguage = { showPicker = true },
                            onOpenSettings = { settings = readSettings() },
                        )
                        settings?.let { st ->
                            SettingsSheet(
                                s = st,
                                onToggleDaily = { DailyReport.setEnabled(this, it); settings = readSettings() },
                                onChangeTime = {
                                    android.app.TimePickerDialog(this, { _, h, m ->
                                        DailyReport.setTime(this, h, m); settings = readSettings()
                                    }, DailyReport.hour(this), DailyReport.minute(this), android.text.format.DateFormat.is24HourFormat(this)).show()
                                },
                                onTest = {
                                    if (Build.VERSION.SDK_INT >= 33 && !Notifier.canPost(this)) {
                                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    lifecycleScope.launch {
                                        val ok = withContext(Dispatchers.IO) { DailyReport.send(applicationContext) }
                                        settings = readSettings().copy(testResult = if (ok) R.string.test_sent else R.string.test_failed)
                                    }
                                },
                                onOpenNotificationSettings = { openNotificationSettings() },
                                onOpenBatterySettings = { openBatterySettings() },
                                onAddWidget = if (Build.VERSION.SDK_INT >= 26 &&
                                    getSystemService(android.appwidget.AppWidgetManager::class.java).isRequestPinAppWidgetSupported
                                ) {
                                    {
                                        getSystemService(android.appwidget.AppWidgetManager::class.java).requestPinAppWidget(
                                            android.content.ComponentName(this, ng.sorosoke.widget.WeatherWidgetReceiver::class.java), null, null,
                                        )
                                    }
                                } else null,
                                onAllowExact = {
                                    if (Build.VERSION.SDK_INT >= 31) {
                                        tryStart(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                                    }
                                },
                                onDismiss = { settings = null },
                            )
                        }
                        voiceHelp?.let { (_, noEngine) ->
                            VoiceHelpDialog(
                                language = Language.current(),
                                noEngine = noEngine,
                                onDownloadVoices = { openVoiceDownload() },
                                onOpenSettings = { openVoiceSettings() },
                                onGetVoiceApp = { openGoogleTtsInStore() },
                                onListenEnglish = {
                                    voiceHelp = null
                                    state.forecast?.let { f ->
                                        if (speaker.speak(Phrases.spokenSummary(englishContext(), f), Language.ENGLISH) != Speaker.Result.SPOKEN) {
                                            voiceHelp = true to noEngine
                                        }
                                    }
                                },
                                onDismiss = { voiceHelp = null },
                            )
                        }
                    }
                }
            }
        }
    }

    private fun requestLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            useMyLocation()
        } else {
            locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    /** Coarse location only (privacy-friendly, NDPA 2023), using the built-in LocationManager. */
    @SuppressLint("MissingPermission")
    private fun useMyLocation() {
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        val onLocation: (Location?) -> Unit = { loc ->
            if (loc == null) {
                Toast.makeText(this, R.string.location_failed, Toast.LENGTH_LONG).show()
            } else {
                lifecycleScope.launch {
                    val name = withContext(Dispatchers.IO) { placeName(loc) }
                    vm.choose(Place(name, "Nigeria", loc.latitude, loc.longitude))
                }
            }
        }
        val enabled = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (enabled.isEmpty()) {
            // Location is switched off on the phone: send the user straight to the switch.
            Toast.makeText(this, R.string.location_off, Toast.LENGTH_LONG).show()
            tryStart(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }
        val last = (enabled + LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null) return onLocation(last)
        // No saved fix yet: ask for a fresh one.
        Toast.makeText(this, R.string.finding_location, Toast.LENGTH_SHORT).show()
        val provider = enabled.first()
        if (Build.VERSION.SDK_INT >= 30) {
            lm.getCurrentLocation(provider, null, mainExecutor) { onLocation(it) }
        } else {
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(provider, { loc: Location -> onLocation(loc) }, mainLooper)
        }
    }

    @Suppress("DEPRECATION")
    private fun placeName(loc: Location): String = runCatching {
        Geocoder(this).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
            ?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
    }.getOrNull() ?: getString(R.string.use_my_location)

    override fun onResume() {
        super.onResume()
        // Coming back from system settings: refresh the checklist.
        DailyReport.schedule(this) // pick up a newly granted exact-alarm permission
        settings?.let { settings = readSettings().copy(testResult = it.testResult) }
    }

    private fun readSettings(): SettingsState {
        val pm = getSystemService(android.os.PowerManager::class.java)
        val tip = when (Build.MANUFACTURER.lowercase()) {
            "samsung" -> R.string.tip_samsung
            "tecno", "infinix", "itel", "transsion" -> R.string.tip_transsion
            "xiaomi", "redmi", "poco" -> R.string.tip_xiaomi
            "oppo", "realme", "oneplus" -> R.string.tip_oppo
            else -> R.string.tip_generic
        }
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, DailyReport.hour(this@MainActivity)); set(java.util.Calendar.MINUTE, DailyReport.minute(this@MainActivity))
        }
        return SettingsState(
            dailyEnabled = DailyReport.enabled(this),
            timeText = android.text.format.DateFormat.getTimeFormat(this).format(cal.time),
            notificationsOk = Notifier.canPost(this) && !Notifier.dailyChannelBlocked(this),
            batteryOk = pm.isIgnoringBatteryOptimizations(packageName),
            brandTip = tip,
            exactOk = DailyReport.canExact(this),
        )
    }

    private fun openNotificationSettings() {
        val i = if (Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        }
        if (!tryStart(i)) tryStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }

    /** App info page (has the Battery option on Samsung/Tecno), else the battery optimisation list. */
    private fun openBatterySettings() {
        if (!tryStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))) {
            tryStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    /** Yoruba, Hausa and Igbo: use the voices bundled in the app (no download needed). */
    private var speakJob: kotlinx.coroutines.Job? = null

    private fun speakBuiltIn(lang: Language, text: String) {
        // Tapping again while it talks stops it.
        if (speakJob?.isActive == true) {
            speakJob?.cancel(); nativeVoice.stop(); preparingVoice = false
            return
        }
        preparingVoice = true
        speakJob = lifecycleScope.launch {
            try {
                nativeVoice.speak(lang.tag, text) { preparingVoice = false }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                android.util.Log.e("Sorosoke", "Built-in voice failed", e)
                // Fall back to the phone's voice (and its install guide) if the built-in one fails.
                if (speaker.speak(text, lang) != Speaker.Result.SPOKEN) voiceHelp = true to false
            } finally {
                preparingVoice = false
            }
        }
    }

    /** Opens the voice engine's own "download voices" screen; falls back to the TTS settings page. */
    private fun openVoiceDownload() {
        val ok = tryStart(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))
        if (!ok) openVoiceSettings()
    }

    private fun openVoiceSettings() {
        if (!tryStart(Intent("com.android.settings.TTS_SETTINGS"))) tryStart(Intent(Settings.ACTION_SETTINGS))
    }

    private fun openGoogleTtsInStore() {
        val id = "com.google.android.tts"
        if (!tryStart(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$id")))) {
            tryStart(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$id")))
        }
    }

    private fun tryStart(intent: Intent): Boolean = try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    private fun englishContext(): android.content.Context {
        val config = android.content.res.Configuration(resources.configuration)
        config.setLocale(java.util.Locale.ENGLISH)
        return createConfigurationContext(config)
    }

    override fun onDestroy() {
        speakJob?.cancel()
        speaker.shutdown()
        nativeVoice.close()
        super.onDestroy()
    }
}
