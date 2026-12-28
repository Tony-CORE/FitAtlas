package com.fitatlas.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.Goal
import com.fitatlas.app.data.local.WeightEntity
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.ScreenHeader
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.components.StatTile
import com.fitatlas.app.ui.theme.Accents
import com.fitatlas.app.ui.theme.FitTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** kg per week over the last ~4 weeks, or null when there isn't enough data. */
fun weeklyTrend(weights: List<WeightEntity>): Double? {
    if (weights.size < 2) return null
    val recent = weights.filter { it.epochDay >= weights.last().epochDay - 28 }
    val first = recent.first(); val last = recent.last()
    val days = (last.epochDay - first.epochDay).toDouble()
    if (days < 7) return null
    return (last.kg - first.kg) / days * 7
}

@Composable
fun MeScreen(vm: AppViewModel, nav: Nav) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val trend = weeklyTrend(weights)

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenHeader(title = "Me", subtitle = if (profile.onboarded) "${profile.goal.label} · ${profile.level.label} · ${profile.diet.label}" else "Your body, progress and settings") }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${trim1(profile.weightKg.toDouble())} kg", "Weight", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatTile("${profile.heightCm} cm", "Height", Accents.Cooldown, Modifier.weight(1f))
                StatTile("%.1f".format(profile.bmi), "BMI", Accents.Mobility, Modifier.weight(1f))
            }
        }
        item {
            SectionTitle("Weight trend") {
                IconButton(onClick = { showAdd = true }) { Icon(Icons.Rounded.Add, "Log weight", tint = MaterialTheme.colorScheme.primary) }
            }
        }
        item {
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(Modifier.padding(16.dp)) {
                    if (weights.size >= 2) {
                        WeightChart(weights.takeLast(30), Modifier.fillMaxWidth().height(140.dp))
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        when {
                            weights.isEmpty() -> "Log your weight once or twice a week (same time, e.g. morning) to track progress."
                            trend == null -> "Keep logging — the trend appears after a week of data."
                            else -> trendMessage(trend, profile.goal, profile.weightKg)
                        },
                        style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted,
                    )
                    profile.targetWeightKg?.let { target ->
                        Spacer(Modifier.height(4.dp))
                        Text("Target: ${trim1(target.toDouble())} kg (${trim1(kotlin.math.abs(profile.weightKg - target).toDouble())} kg to go)",
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { SectionTitle("Plan & data") }
        item { MenuRow(Icons.Rounded.Edit, if (profile.onboarded) "Edit plan setup" else "Build my plan", "Goal, body, schedule, equipment, diet") { nav.to(Routes.ONBOARDING) } }
        item { MenuRow(Icons.Rounded.History, "History", "Every set, session and timer you've logged") { nav.to(Routes.HISTORY) } }
        item { MenuRow(Icons.Rounded.FavoriteBorder, "Saved exercises", "Your favourites") { nav.to(Routes.FAVORITES) } }
        item { MenuRow(Icons.Rounded.MonitorHeart, "Heart-rate zones & theme", "Max HR, zones in BPM, dark/light mode") { nav.to(Routes.SETTINGS) } }
        item { MenuRow(Icons.Rounded.Info, "Open-source licences", "3D exercise models, libraries and their licences") { nav.to(Routes.LICENSES) } }
    }

    if (showAdd) {
        var text by remember { mutableStateOf(trim1(profile.weightKg.toDouble())) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Log weight") },
            text = {
                OutlinedTextField(
                    text, { v -> text = v.filter { it.isDigit() || it == '.' }.take(5) }, label = { Text("Weight (kg)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    text.toDoubleOrNull()?.takeIf { it in 30.0..250.0 }?.let { vm.addWeight(it) }
                    showAdd = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

private fun trim1(x: Double) = if (x % 1.0 == 0.0) x.toInt().toString() else "%.1f".format(x)

private fun trendMessage(kgPerWeek: Double, goal: Goal, weight: Float): String {
    val pct = kgPerWeek / weight * 100
    val dir = if (kgPerWeek >= 0) "+" else "−"
    val base = "$dir${"%.2f".format(kotlin.math.abs(kgPerWeek))} kg/week (${"%.1f".format(kotlin.math.abs(pct))}% of body weight)."
    return base + " " + when (goal) {
        Goal.FAT_LOSS -> when { pct > -0.25 -> "Slower than planned — eat ~150 kcal less."; pct < -1.2 -> "Faster than ideal — eat ~150 kcal more to protect muscle."; else -> "On track." }
        Goal.MUSCLE -> when { pct < 0.1 -> "Not gaining — eat ~150 kcal more."; pct > 0.6 -> "Gaining fast — eat ~150 kcal less."; else -> "On track for a lean gain." }
        else -> if (kotlin.math.abs(pct) > 0.5) "Weight is moving — adjust calories by ~150 kcal if that's not intended." else "Stable — nicely fuelled."
    }
}

@Composable
private fun WeightChart(points: List<WeightEntity>, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val grid = FitTheme.extra.cardBorder
    val label = FitTheme.extra.muted
    val minKg = points.minOf { it.kg } - 0.5
    val maxKg = points.maxOf { it.kg } + 0.5
    val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    Column {
        Canvas(modifier) {
            val x0 = points.first().epochDay.toFloat()
            val span = (points.last().epochDay - points.first().epochDay).coerceAtLeast(1L).toFloat()
            fun pos(w: WeightEntity) = Offset(
                (w.epochDay - x0) / span * size.width,
                size.height - ((w.kg - minKg) / (maxKg - minKg)).toFloat() * size.height,
            )
            listOf(0f, 0.5f, 1f).forEach { f -> drawLine(grid, Offset(0f, size.height * f), Offset(size.width, size.height * f), strokeWidth = 1f) }
            val path = Path()
            points.forEachIndexed { i, w -> val p = pos(w); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
            drawPath(path, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            points.forEach { drawCircle(color, radius = 4.dp.toPx(), center = pos(it)) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text(LocalDate.ofEpochDay(points.first().epochDay).format(fmt), style = MaterialTheme.typography.labelMedium, color = label, modifier = Modifier.weight(1f))
            Text("${trim1(minKg + 0.5)}–${trim1(maxKg - 0.5)} kg", style = MaterialTheme.typography.labelMedium, color = label, modifier = Modifier.weight(1f))
            Text(LocalDate.ofEpochDay(points.last().epochDay).format(fmt), style = MaterialTheme.typography.labelMedium, color = label)
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp), onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FitTheme.extra.muted)
        }
    }
}
