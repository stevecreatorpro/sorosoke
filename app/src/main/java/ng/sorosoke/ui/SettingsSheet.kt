package ng.sorosoke.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ng.sorosoke.R

data class SettingsState(
    val dailyEnabled: Boolean,
    val timeText: String,
    val notificationsOk: Boolean,
    val batteryOk: Boolean,
    val brandTip: Int,
    val exactOk: Boolean = true,
    val testResult: Int? = null,
)

/** Daily report settings + a "notifications not arriving?" checklist with one-tap fixes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    s: SettingsState,
    onToggleDaily: (Boolean) -> Unit,
    onChangeTime: () -> Unit,
    onTest: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onAllowExact: () -> Unit = {},
    onAddWidget: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(horizontal = 20.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineSmall)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.daily_report), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.daily_report_desc), style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = s.dailyEnabled, onCheckedChange = onToggleDaily)
            }
            if (s.dailyEnabled) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.daily_time, s.timeText), Modifier.weight(1f))
                    OutlinedButton(onClick = onChangeTime) { Text(stringResource(R.string.change_time)) }
                }
            }
            Button(onClick = onTest, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.test_notification)) }
            s.testResult?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }

            if (onAddWidget != null) {
                OutlinedButton(onClick = onAddWidget, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_widget)) }
            }

            HorizontalDivider()
            Text(stringResource(R.string.notif_help_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(if (s.notificationsOk) R.string.notif_ok else R.string.notif_off))
            OutlinedButton(onClick = onOpenNotificationSettings, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.open_notif_settings))
            }
            if (s.dailyEnabled) {
                Text(stringResource(if (s.exactOk) R.string.exact_ok else R.string.exact_off))
                if (!s.exactOk) {
                    OutlinedButton(onClick = onAllowExact, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.allow_exact)) }
                }
            }
            Text(stringResource(if (s.batteryOk) R.string.battery_ok else R.string.battery_limited))
            OutlinedButton(onClick = onOpenBatterySettings, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.open_battery_settings))
            }
            Surface(color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f), shape = MaterialTheme.shapes.medium) {
                Text(stringResource(s.brandTip), Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
