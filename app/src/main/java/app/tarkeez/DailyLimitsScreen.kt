package app.tarkeez

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private data class LimitApp(val pkg: String, val name: String)

@Composable
fun DailyLimitsScreen() {
    val c = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var access by remember { mutableStateOf(DailyLimits.hasAccess(c)) }
    var revision by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<LimitApp?>(null) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                access = DailyLimits.hasAccess(c)
                revision++
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val apps = remember {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        c.packageManager.queryIntentActivities(intent, 0)
            .map { LimitApp(it.activityInfo.packageName, it.loadLabel(c.packageManager).toString()) }
            .filter { it.pkg != c.packageName }.distinctBy { it.pkg }.sortedBy { it.name.lowercase() }
    }
    val rules = remember(revision) { DailyLimits.rules(c) }
    val usage = remember(revision) { DailyLimits.usage(c) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(Modifier.padding(top = 16.dp)) {
                Text(stringResource(R.string.daily_limits), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.daily_limits_description), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!access) item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.usage_access_required))
                    Button(onClick = { c.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
                        Text(stringResource(R.string.open_settings))
                    }
                }
            }
        }
        items(apps, key = { it.pkg }) { app ->
            val minutes = rules[app.pkg]
            val locked = DailyLimits.locked(c, app.pkg)
            Card(onClick = {
                if (minutes != null) DailyLimits.check(c, app.pkg)
                revision++
                if (!DailyLimits.locked(c, app.pkg)) selected = app
            }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(app.name, style = MaterialTheme.typography.titleMedium)
                        Text(if (minutes == null) stringResource(R.string.no_limit)
                            else stringResource(R.string.limit_minutes, minutes),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (minutes != null && access) {
                            val used = (usage[app.pkg] ?: 0L).coerceAtLeast(0L)
                            LinearProgressIndicator(progress = { (used / (minutes * 60000f)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                        }
                    }
                    if (locked) Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.locked_today))
                }
            }
        }
    }
    selected?.let { app ->
        var value by remember(app.pkg) { mutableStateOf((rules[app.pkg] ?: 60).toString()) }
        val minutes = value.toIntOrNull()
        AlertDialog(onDismissRequest = { selected = null }, title = { Text(app.name) },
            text = {
                Column {
                    Text(stringResource(R.string.daily_limits_description))
                    OutlinedTextField(value = value, onValueChange = { value = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text(stringResource(R.string.minutes_label)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            },
            confirmButton = {
                TextButton(enabled = minutes != null && minutes in 1..1440, onClick = {
                    DailyLimits.set(c, app.pkg, minutes ?: 60); revision++; selected = null
                }) { Text(stringResource(R.string.save_limit)) }
            },
            dismissButton = {
                Row {
                    if (rules.containsKey(app.pkg)) TextButton(onClick = {
                        DailyLimits.set(c, app.pkg, 0); revision++; selected = null
                    }) { Text(stringResource(R.string.remove_limit)) }
                    TextButton(onClick = { selected = null }) { Text(stringResource(R.string.cancel_limit)) }
                }
            })
    }
}
