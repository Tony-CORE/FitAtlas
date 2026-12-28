package com.fitatlas.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.ThemeMode
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.EmptyState
import com.fitatlas.app.ui.components.ScreenHeader
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.components.StatTile
import com.fitatlas.app.ui.dayLabel
import com.fitatlas.app.ui.startOfWeekMillis
import com.fitatlas.app.ui.theme.Accents
import com.fitatlas.app.ui.theme.FitTheme
import com.fitatlas.app.ui.theme.accentFor
import com.fitatlas.app.ui.timeLabel

@Composable
fun FavoritesScreen(vm: AppViewModel, nav: Nav) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val refs = favorites.mapNotNull { vm.content.exercise(it) }
    val three by vm.threeD.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenHeader(title = "Saved", subtitle = "Your go-to exercises and routines.", onBack = nav::back) }
        if (refs.isEmpty()) {
            item { EmptyState(Icons.Rounded.FavoriteBorder, "Nothing saved yet", "Tap the heart on any exercise to keep it here.") }
        } else {
            items(refs, key = { it.exercise.id }) { ref -> RefRow(ref, has3d = three.has(ref.exercise.id)) { nav.to(Routes.exercise(ref.exercise.id)) } }
        }
    }
}

@Composable
fun HistoryScreen(vm: AppViewModel, nav: Nav) {
    val logs by vm.logs.collectAsStateWithLifecycle()
    val weekStart = remember { startOfWeekMillis() }
    val week = logs.filter { it.timestamp >= weekStart }
    val grouped = logs.groupBy { dayLabel(it.timestamp) }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenHeader(title = "History", subtitle = "Everything you've logged — stored only on this phone.", onBack = nav::back) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${week.size}", "Sessions (7d)", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatTile("${week.sumOf { it.durationSec ?: 0 } / 60}", "Minutes (7d)", Accents.Cardio, Modifier.weight(1f))
                StatTile("${logs.size}", "All time", Accents.Cooldown, Modifier.weight(1f))
            }
        }
        if (logs.isEmpty()) {
            item { EmptyState(Icons.Rounded.History, "No workouts yet", "Log sets or finish a timer and it will show up here.") }
        }
        grouped.forEach { (day, dayLogs) ->
            item(key = "h_$day") { SectionTitle(day) }
            items(dayLogs, key = { it.id }) { log ->
                val accent = accentFor(log.categoryId)
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp)) {
                    Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(4.dp).height(36.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(log.itemName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${timeLabel(log.timestamp)} · ${logSummary(log.sets, log.reps, log.weightKg, log.durationSec)}" +
                                    (log.note?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                            )
                        }
                        IconButton(onClick = { vm.deleteLog(log.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = FitTheme.extra.muted)
                        }
                    }
                }
            }
        }
    }
}

private data class Zone(val name: String, val lo: Int, val hi: Int, val use: String)

private val zones = listOf(
    Zone("Zone 1", 50, 60, "Recovery, warm-up, cool-down"),
    Zone("Zone 2", 60, 70, "Aerobic base, fat oxidation"),
    Zone("Zone 3", 70, 80, "Tempo, aerobic power"),
    Zone("Zone 4", 80, 90, "Threshold, fat-loss intervals"),
    Zone("Zone 5", 90, 100, "VO2 max, sprints"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel, nav: Nav) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    var ageText by remember { mutableStateOf(profile.age.toString()) }
    var maxText by remember { mutableStateOf(profile.maxHrOverride?.toString() ?: "") }
    val zoneColors = listOf(Accents.Cooldown, Accents.Mobility, Accents.Warmup, Accents.Strength, Accents.Cardio)

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenHeader(title = "Heart-rate zones & theme", subtitle = "Zones are used for every cardio session in your plan.", onBack = nav::back) }
        item {
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { v ->
                                ageText = v.filter(Char::isDigit).take(2)
                                ageText.toIntOrNull()?.takeIf { it in 16..80 }?.let { vm.updateProfile(profile.copy(age = it)) }
                            },
                            label = { Text("Age") }, singleLine = true, modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                        OutlinedTextField(
                            value = maxText,
                            onValueChange = { v ->
                                maxText = v.filter(Char::isDigit).take(3)
                                val hr = maxText.toIntOrNull()?.takeIf { it in 120..230 }
                                if (maxText.isEmpty() || hr != null) vm.updateProfile(profile.copy(maxHrOverride = hr))
                            },
                            label = { Text("Max HR (optional)") }, singleLine = true, modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                    Text(
                        if (profile.maxHrOverride != null) "Using your measured max heart rate: ${profile.maxHr} bpm"
                        else "Estimated max heart rate (208 − 0.7 × age): ${profile.maxHr} bpm",
                        style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                    )
                }
            }
        }
        item { SectionTitle("Your heart-rate zones") }
        item {
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column {
                    zones.forEachIndexed { i, z ->
                        if (i > 0) HorizontalDivider(color = FitTheme.extra.cardBorder)
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(zoneColors[i]))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${z.name} · ${z.lo}–${z.hi}%", style = MaterialTheme.typography.titleSmall)
                                Text(z.use, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
                            }
                            Text("${profile.bpm(z.lo)}–${profile.bpm(z.hi)}", style = MaterialTheme.typography.titleSmall, color = zoneColors[i])
                        }
                    }
                }
            }
        }
        item { SectionTitle("Appearance") }
        item {
            val options = listOf(ThemeMode.DARK to "Dark", ThemeMode.LIGHT to "Light", ThemeMode.SYSTEM to "System")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                options.forEachIndexed { i, (mode, label) ->
                    SegmentedButton(
                        selected = profile.theme == mode,
                        onClick = { vm.updateProfile(profile.copy(theme = mode)) },
                        shape = SegmentedButtonDefaults.itemShape(i, options.size),
                    ) { Text(label) }
                }
            }
        }
        item { SectionTitle("About") }
        item {
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text(
                    "FitAtlas works completely offline. Your history, saved items and settings never leave this phone. " +
                        "Content is general fitness guidance, not medical advice — stop any exercise that causes pain.",
                    style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}
