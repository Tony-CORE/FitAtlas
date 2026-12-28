package com.fitatlas.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.BodyPart
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.anim.AnimMapping
import com.fitatlas.app.ui.anim.ExerciseAnimation
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.BodyPartChips
import com.fitatlas.app.ui.components.Pill
import com.fitatlas.app.ui.components.ScreenHeader
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.dayLabel
import com.fitatlas.app.ui.formatDuration
import com.fitatlas.app.ui.theme.FitTheme
import com.fitatlas.app.ui.theme.accentFor
import com.fitatlas.app.ui.zoneToBpm
import com.fitatlas.app.data.three.ThreeDRepository
import com.fitatlas.app.ui.three.Chip
import com.fitatlas.app.ui.three.Exercise3DViewer
import com.fitatlas.app.ui.three.rememberViewer3DState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailScreen(vm: AppViewModel, nav: Nav, exerciseId: String) {
    val repo = vm.content
    val ref = repo.exercise(exerciseId) ?: return NotFound(nav)
    val ex = ref.exercise
    val accent = accentFor(ref.category.id)
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val three by vm.threeD.collectAsStateWithLifecycle()
    val myLogs = logs.filter { it.itemId == ex.id }.take(5)
    val isFavorite = ex.id in favorites
    val isStrength = ref.category.id == "strength"
    val isTimed = ex.plan.isNotEmpty() || ex.seconds != null
    var showLog by remember { mutableStateOf(false) }
    var justLogged by remember { mutableStateOf(false) }

    fun parts(ids: List<String>, type: String): List<BodyPart> =
        ids.mapNotNull { repo.bodyParts[it] }.filter { it.type == type }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
            item {
                ScreenHeader(
                    title = ex.name, eyebrow = ref.path, subtitle = ex.prescription, accent = accent,
                    onBack = nav::back,
                    actions = {
                        IconButton(
                            onClick = { vm.toggleFavorite(ex.id) },
                            modifier = Modifier.size(40.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            Icon(
                                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove from saved" else "Save",
                                tint = if (isFavorite) accent else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                )
            }
            item {
                val clip = three.clipFor(ex.id)
                val supported = vm.threeDRepo.deviceSupported
                var mode3d by rememberSaveable(ex.id) { mutableStateOf(true) }
                if (clip != null && supported) {
                    Row(Modifier.padding(horizontal = 20.dp).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("3D model", mode3d, accent) { mode3d = true }
                        Chip("Animation", !mode3d, accent) { mode3d = false }
                    }
                }
                if (clip != null && supported && mode3d) {
                    val model = remember(clip) { ThreeDRepository.playerExercise(clip) }
                    val viewer = rememberViewer3DState(ex.id, profile.gender)
                    AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 12.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Exercise3DViewer(
                                exercise = model, library = vm.threeDRepo.library, state = viewer, accent = accent,
                                playerHeight = 320.dp,
                                onFullscreen = { nav.to(Routes.viewer3d(ex.id)) },
                                onFallback = { mode3d = false },
                            )
                            if (three.link(ex.id)?.match == "variant") {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "3D shows: ${clip.name} — the closest model to this exercise.",
                                    style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                                )
                            }
                        }
                    }
                } else {
                    var playing by remember { mutableStateOf(true) }
                    val mobility = ref.category.id in setOf("mobility", "warmup", "cooldown")
                    AppCard(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 12.dp),
                        onClick = { playing = !playing },
                    ) {
                        Column {
                            ExerciseAnimation(
                                patternId = ex.anim, accent = accent, figure = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth().height(220.dp).padding(12.dp),
                                highlight = AnimMapping.segments(ex.primary),
                                joints = if (mobility) AnimMapping.joints(ex.primary + ex.secondary) else AnimMapping.joints(ex.primary),
                                weight = AnimMapping.weight(ex.equip), playing = playing,
                            )
                            Text(
                                (if (playing) "Tap to pause" else "Paused · tap to play") + " · highlighted = muscles worked",
                                style = MaterialTheme.typography.labelMedium, color = FitTheme.extra.muted,
                                modifier = Modifier.padding(start = 16.dp, bottom = 12.dp),
                            )
                        }
                    }
                    if (three.clips.isNotEmpty() && (clip == null || !supported)) {
                        Text(
                            if (clip == null) "No 3D model for this exercise yet — showing the FitAtlas animation."
                            else "3D models need OpenGL ES 3.0, which this device doesn't have — showing the FitAtlas animation.",
                            style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp),
                        )
                    }
                }
            }
            item {
                FlowRow(
                    Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Pill(ex.level, accent, filled = true)
                    Pill(ex.equipment)
                    ex.seconds?.let { Pill(formatDuration(it)) }
                }
            }

            // ---- What it targets ----
            item { SectionTitle("What it targets") }
            item {
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        val sections = listOf(
                            Triple("Primary muscles", parts(ex.primary, "MUSCLE") + parts(ex.primary, "SYSTEM"), true),
                            Triple("Secondary muscles", parts(ex.secondary, "MUSCLE") + parts(ex.secondary, "SYSTEM"), false),
                            Triple("Joints moved / mobilised", parts(ex.primary + ex.secondary, "JOINT"), false),
                        ).filter { it.second.isNotEmpty() }
                        sections.forEachIndexed { i, (label, list, primary) ->
                            if (i > 0) {
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(color = FitTheme.extra.cardBorder)
                                Spacer(Modifier.height(14.dp))
                            }
                            Text(label, style = MaterialTheme.typography.labelLarge, color = FitTheme.extra.muted)
                            Spacer(Modifier.height(10.dp))
                            BodyPartChips(list, accent, primary) { nav.to(Routes.bodyPart(it.id)) }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Tap a muscle or joint to see everything that trains it.",
                            style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                        )
                    }
                }
            }

            // ---- Session plan (cardio) ----
            if (ex.plan.isNotEmpty()) {
                item {
                    SectionTitle("Session plan") {
                        Text(formatDuration(ex.plan.sumOf { it.seconds }), color = accent, style = MaterialTheme.typography.labelLarge)
                    }
                }
                item {
                    AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                        Column(Modifier.padding(vertical = 6.dp)) {
                            compressPlan(ex.plan.map { Triple(it.label, it.seconds, it.zone) }).forEach { (label, secs, zone) ->
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(label, style = MaterialTheme.typography.titleSmall)
                                        if (zone.isNotBlank()) {
                                            val bpm = zoneToBpm(zone, profile)
                                            Text(
                                                if (bpm != null) "$zone · $bpm" else zone,
                                                style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                                            )
                                        }
                                    }
                                    Text(secs, style = MaterialTheme.typography.labelLarge, color = accent)
                                }
                            }
                        }
                    }
                }
            }

            // ---- How to ----
            if (ex.steps.isNotEmpty()) {
                item { SectionTitle("How to do it") }
                itemsIndexed(ex.steps) { i, step ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                        Box(
                            Modifier.size(26.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) { Text("${i + 1}", color = accent, style = MaterialTheme.typography.labelMedium) }
                        Spacer(Modifier.width(12.dp))
                        Text(step, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
            if (ex.cues.isNotEmpty()) {
                item { SectionTitle("Coaching cues") }
                items(ex.cues) { BulletRow(Icons.Rounded.CheckCircle, it, Color(0xFF3DDC84)) }
            }
            if (ex.mistakes.isNotEmpty()) {
                item { SectionTitle("Common mistakes") }
                items(ex.mistakes) { BulletRow(Icons.Rounded.Close, it, MaterialTheme.colorScheme.error) }
            }

            if (myLogs.isNotEmpty()) {
                item { SectionTitle("Your recent history") }
                items(myLogs, key = { it.id }) { log ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                        Text(dayLabel(log.timestamp), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(logSummary(log.sets, log.reps, log.weightKg, log.durationSec), style = MaterialTheme.typography.labelLarge, color = accent)
                    }
                }
            }
        }

        // ---- Sticky bottom action bar ----
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
        ) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isTimed) {
                    Button(
                        onClick = { nav.to(Routes.timerExercise(ex.id)) },
                        modifier = Modifier.weight(1f).height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Start timer")
                    }
                }
                Button(
                    onClick = {
                        if (isStrength) showLog = true
                        else { vm.log(ex.id, ex.name, ref.category.id, durationSec = ex.seconds); justLogged = true }
                    },
                    modifier = Modifier.weight(1f).height(54.dp),
                    colors = if (isTimed) ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) else ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                ) {
                    Icon(if (isStrength) Icons.Rounded.Add else Icons.Rounded.Check, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isStrength) "Log sets" else if (justLogged) "Logged" else "Mark done")
                }
            }
        }
    }

    if (showLog) {
        LogSetsDialog(
            onDismiss = { showLog = false },
            onSave = { sets, reps, kg, note ->
                vm.log(ex.id, ex.name, ref.category.id, sets = sets, reps = reps, weightKg = kg, note = note)
                showLog = false
            },
        )
    }
}

@Composable
private fun BulletRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp).padding(top = 2.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Collapses repeated interval rounds into "Work × 4" style rows for a readable summary. */
private fun compressPlan(steps: List<Triple<String, Int, String>>): List<Triple<String, String, String>> {
    val out = mutableListOf<Triple<String, String, String>>()
    val roundRegex = Regex("""^(.*) (\d+)/(\d+)$""")
    val seen = mutableSetOf<String>()
    steps.forEach { (label, secs, zone) ->
        val m = roundRegex.find(label)
        if (m != null) {
            val base = m.groupValues[1]
            val total = m.groupValues[3]
            val key = "$base|$secs"
            if (seen.add(key)) out.add(Triple("$base × $total", formatDuration(secs) + " each", zone))
        } else {
            out.add(Triple(label, formatDuration(secs), zone))
        }
    }
    return out
}

fun logSummary(sets: Int?, reps: Int?, kg: Double?, durationSec: Int?): String {
    val parts = mutableListOf<String>()
    if (sets != null && reps != null) parts.add("$sets × $reps") else if (sets != null) parts.add("$sets sets") else if (reps != null) parts.add("$reps reps")
    if (kg != null) parts.add("${if (kg % 1.0 == 0.0) kg.toInt().toString() else kg.toString()} kg")
    if (durationSec != null && durationSec > 0) parts.add(formatDuration(durationSec))
    return if (parts.isEmpty()) "Done" else parts.joinToString(" · ")
}

@Composable
fun LogSetsDialog(onDismiss: () -> Unit, onSave: (Int?, Int?, Double?, String) -> Unit) {
    var sets by remember { mutableStateOf("3") }
    var reps by remember { mutableStateOf("10") }
    var kg by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log your sets") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        sets, { sets = it.filter(Char::isDigit).take(2) }, label = { Text("Sets") },
                        singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        reps, { reps = it.filter(Char::isDigit).take(3) }, label = { Text("Reps") },
                        singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                OutlinedTextField(
                    kg, { v -> kg = v.filter { it.isDigit() || it == '.' }.take(6) }, label = { Text("Weight (kg)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(note, { note = it.take(120) }, label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(sets.toIntOrNull(), reps.toIntOrNull(), kg.toDoubleOrNull(), note) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
