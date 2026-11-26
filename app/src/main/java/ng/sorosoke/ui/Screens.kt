package ng.sorosoke.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ng.sorosoke.Language
import ng.sorosoke.Phrases
import ng.sorosoke.R
import ng.sorosoke.data.DayForecast
import ng.sorosoke.data.Forecast
import ng.sorosoke.data.Place
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun Logo(size: Int) {
    Image(
        painter = painterResource(R.drawable.sorosoke_logo),
        contentDescription = null,
        modifier = Modifier.size(size.dp),
    )
}

@Composable
fun LanguagePicker(onPick: (Language) -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Logo(120)
        Text("Sorosoke", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.choose_language), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Language.entries.forEach { lang ->
            OutlinedButton(
                onClick = { onPick(lang) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).heightIn(min = 56.dp),
            ) {
                Text(lang.nativeName, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                if (lang.nativeName != lang.englishName) Text("  ·  ${lang.englishName}", fontSize = 14.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onSearch: (String, Boolean) -> Unit,
    onChoose: (Place) -> Unit,
    onMyLocation: () -> Unit,
    onSpeak: (String) -> Unit,
    onChangeLanguage: () -> Unit,
    preparingVoice: Boolean = false,
    onOpenSettings: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { Box(Modifier.padding(start = 8.dp)) { Logo(40) } },
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    TextButton(onClick = onChangeLanguage) {
                        Icon(Icons.Default.Translate, contentDescription = stringResource(R.string.language), tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text(Language.current().nativeName, color = Color.White, maxLines = 1)
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.retry), tint = Color.White)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings), tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NaijaGreen, titleContentColor = Color.White, actionIconContentColor = Color.White,
                ),
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding().testTag("weather_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SearchBar(state.forecast?.place, onSearch, onMyLocation) }
            if (state.searching) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (state.noResults) item { Text(stringResource(R.string.search_no_results), Modifier.padding(horizontal = 8.dp)) }
            if (state.searchFailed) item { Text(stringResource(R.string.error_loading), Modifier.padding(horizontal = 8.dp)) }
            if (state.searchResults.isNotEmpty()) item {
                Card {
                    Column {
                        state.searchResults.forEachIndexed { i, p ->
                            if (i > 0) HorizontalDivider()
                            ListItem(
                                headlineContent = { Text(p.name) },
                                supportingContent = { Text(p.region) },
                                leadingContent = { Icon(Icons.Default.Place, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { onChoose(p) },
                            )
                        }
                    }
                }
            }
            if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (state.offline) item { Banner(stringResource(R.string.offline_notice)) }
            if (state.error) item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.error_loading))
                    Button(onClick = onRefresh) { Text(stringResource(R.string.retry)) }
                }
            }
            state.forecast?.let { f ->
                item { CurrentCard(f, onSpeak, preparingVoice) }
                item { Text(stringResource(R.string.next_hours), style = MaterialTheme.typography.titleMedium) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(f.hours) { h ->
                            Card {
                                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(h.time, style = MaterialTheme.typography.labelMedium)
                                    Text(Phrases.emoji(h.code), fontSize = 24.sp)
                                    Text("${h.tempC}°", fontWeight = FontWeight.Bold)
                                    Text("💧${h.rainChance}%", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                item { Text(stringResource(R.string.next_days), style = MaterialTheme.typography.titleMedium) }
                items(f.days) { d -> DayRow(d) }
                item {
                    val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(f.fetchedAtMillis))
                    Text(
                        "${stringResource(R.string.last_updated)}: $time\n${stringResource(R.string.data_credit)}\n${stringResource(R.string.voice_credit)}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBar(place: Place?, onSearch: (String, Boolean) -> Unit, onMyLocation: () -> Unit) {
    // Reset the text box whenever a new town has been chosen.
    var query by remember(place) { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    // Results appear while typing, so search works with every keyboard, even ones
    // that do not send a "search" action from the Enter key.
    val submit = { keyboard?.hide(); onSearch(query, true) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it; onSearch(it, false) },
            placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = ""; onSearch("", true) }) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }, onDone = { submit() }, onGo = { submit() }),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onMyLocation) {
            Icon(Icons.Default.MyLocation, contentDescription = stringResource(R.string.use_my_location))
        }
    }
}

@Composable
private fun Banner(text: String) {
    Surface(color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f), shape = MaterialTheme.shapes.medium) {
        Text(text, Modifier.padding(12.dp).fillMaxWidth())
    }
}

@Composable
private fun CurrentCard(f: Forecast, onSpeak: (String) -> Unit, preparingVoice: Boolean) {
    val ctx = LocalContext.current
    val summary = Phrases.spokenSummary(ctx, f)
    Card(colors = CardDefaults.cardColors(containerColor = NaijaGreen, contentColor = Color.White)) {
        Column(Modifier.padding(20.dp).fillMaxWidth()) {
            Text("${f.place.name}, ${f.place.region}", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Phrases.emoji(f.code), fontSize = 56.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${f.tempC}°C", fontSize = 48.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(stringResource(Phrases.conditionRes(f.code)), fontSize = 18.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Phrases.adviceRes(f)), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("💧 ${stringResource(R.string.humidity)}: ${f.humidity}%")
            Text("🌬️ ${stringResource(R.string.wind)}: ${f.windKmh}\u00A0km/h")
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onSpeak(summary) },
                colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = Color.Black),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                if (preparingVoice) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.VolumeUp, null)
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.hear_am), fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun DayRow(d: DayForecast) {
    val lang = Language.current()
    val dayName = runCatching {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(d.date)!!
        SimpleDateFormat("EEEE", Locale(lang.tag)).format(date)
    }.getOrDefault(d.date)
    Card {
        Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(Phrases.emoji(d.code), fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            // One flexible column, so long words (e.g. Hausa) wrap by line instead of letter by letter.
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dayName.replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text("💧 ${d.rainChance}%", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
                Text(stringResource(Phrases.conditionRes(d.code)), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.high_low, d.maxC, d.minC), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Explains how to install a voice for [language], with buttons that open the right phone settings. */
@Composable
fun VoiceHelpDialog(
    language: Language,
    noEngine: Boolean,
    onDownloadVoices: () -> Unit,
    onOpenSettings: () -> Unit,
    onGetVoiceApp: () -> Unit,
    onListenEnglish: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.RecordVoiceOver, null) },
        title = { Text(stringResource(R.string.voice_title, language.voiceName)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                // Buttons first, so they are visible without scrolling, even with large text.
                if (noEngine) {
                    Text(stringResource(R.string.voice_no_engine, language.voiceName))
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onGetVoiceApp, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.voice_get_app)) }
                } else {
                    Button(onClick = onDownloadVoices, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.voice_download)) }
                }
                OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.voice_settings)) }
                if (language != Language.ENGLISH && language != Language.PIDGIN) {
                    OutlinedButton(onClick = onListenEnglish, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.voice_english)) }
                }
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.voice_steps, language.voiceName))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}
