package com.fitatlas.app.ui.three

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import com.fitatlas.app.data.Gender
import com.fitatlas.app.ui.theme.FitTheme

/** Playback speeds offered by the viewer. */
val SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1f)

/**
 * Everything the user can change in the 3D viewer. Saved across rotation and when the screen is
 * left and re-entered through the back stack (e.g. viewer → exercise detail → back).
 */
@Stable
class Viewer3DState(initialSex: ExerciseSex) {
    var sex by mutableStateOf(initialSex)
    var playing by mutableStateOf(true)
    var speed by mutableFloatStateOf(1f)
    var muscle by mutableIntStateOf(0)          // 0 = all muscles, 1.. = one muscle of the clip
    var mistake by mutableStateOf<Exercise.Mistake?>(null)
    var wrong by mutableStateOf(true)           // with a mistake: true shows the mistake, false the good form
    var ready by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    /** The mistake first, then the correct form at the same spot, then the whole body again. */
    fun pick(m: Exercise.Mistake) {
        if (m != mistake) { mistake = m; wrong = true }
        else if (wrong) wrong = false
        else mistake = null
    }
}

@Composable
fun rememberViewer3DState(key: String, gender: Gender): Viewer3DState {
    val initial = if (gender == Gender.FEMALE) ExerciseSex.FEMALE else ExerciseSex.MALE
    return rememberSaveable(key, saver = viewerSaver) { Viewer3DState(initial) }
}

/** Saves the user's choices (model, speed, play/pause); muscle focus and form check start fresh. */
private val viewerSaver = Saver<Viewer3DState, List<Any>>(
    save = { listOf(it.sex.name, it.speed, it.playing) },
    restore = { saved ->
        Viewer3DState(ExerciseSex.valueOf(saved[0] as String)).apply {
            speed = saved[1] as Float
            playing = saved[2] as Boolean
        }
    },
)

/**
 * The 3D player with FitAtlas controls: play/pause, 0.25–1× speed, male/female model,
 * muscle focus and correct-vs-wrong form. Drag turns the body 360°, pinch zooms.
 */
@Composable
fun Exercise3DViewer(
    exercise: Exercise,
    library: ExerciseLibrary,
    state: Viewer3DState,
    accent: Color,
    playerHeight: Dp,
    modifier: Modifier = Modifier,
    showDetails: Boolean = true,
    onFullscreen: (() -> Unit)? = null,
    onFallback: (() -> Unit)? = null,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().height(playerHeight).clip(RoundedCornerShape(18.dp))
                .semantics { contentDescription = "3D model of ${exercise.name}. Drag to rotate, pinch to zoom, tap a muscle." },
        ) {
            if (state.error == null) {
                ExercisePlayer(
                    exercise = exercise,
                    library = library,
                    modifier = Modifier.fillMaxSize(),
                    sex = state.sex,
                    playing = state.playing,
                    speed = state.speed,
                    mistake = state.mistake,
                    wrong = state.wrong,
                    muscle = state.muscle,
                    theme = if (dark) ExerciseTheme.DARK else ExerciseTheme.SOFT_BLUE,
                    accent = accent,
                    onMuscle = { state.muscle = it },
                    onFrame = { if (!state.ready) state.ready = true },
                    onError = { state.error = it.message ?: "Could not open the 3D model" },
                )
            }
            if (!state.ready && state.error == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center).size(36.dp), color = accent, strokeWidth = 3.dp)
            }
            state.error?.let { msg ->
                Column(
                    Modifier.fillMaxSize().background(FitTheme.extra.card).padding(20.dp),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("3D model couldn't load", style = MaterialTheme.typography.titleSmall)
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted, maxLines = 2)
                    if (onFallback != null) TextButton(onClick = onFallback) { Text("Show animation instead") }
                }
            }
            // Overlay controls
            Row(
                Modifier.align(Alignment.TopEnd).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SexToggle(state.sex, accent) { state.sex = it; state.ready = false }
                if (onFullscreen != null) RoundIcon(Icons.Rounded.Fullscreen, "Open full screen", onFullscreen)
            }
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIcon(
                    if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (state.playing) "Pause" else "Play",
                ) { state.playing = !state.playing }
                Spacer(Modifier.width(8.dp))
                SpeedSelector(state.speed, accent) { state.speed = it }
            }
        }

        if (showDetails) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Drag to rotate 360° · pinch to zoom · tap a muscle to isolate it",
                style = MaterialTheme.typography.labelMedium, color = FitTheme.extra.muted,
            )
            if (exercise.muscles.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Muscles", style = MaterialTheme.typography.labelLarge, color = FitTheme.extra.muted)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("All", state.muscle == 0, accent) { state.muscle = 0 }
                    exercise.muscles.forEachIndexed { i, m ->
                        val role = if (m.share >= 0.75f) "primary" else "secondary"
                        Chip(m.name, state.muscle == i + 1, accent, label = "${m.name}, $role") {
                            state.muscle = if (state.muscle == i + 1) 0 else i + 1
                        }
                    }
                }
            }
            if (exercise.mistakes.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Form check", style = MaterialTheme.typography.labelLarge, color = FitTheme.extra.muted)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    exercise.mistakes.forEach { m ->
                        val active = state.mistake == m
                        val text = when {
                            !active -> m.label
                            state.wrong -> "✕ ${m.label}"
                            else -> "✓ Correct form"
                        }
                        Chip(text, active, if (active && !state.wrong) Color(0xFF3DDC84) else MaterialTheme.colorScheme.error) { state.pick(m) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        state.mistake == null -> "Tap a mistake to see it, tap again for the correct form."
                        state.wrong -> "Showing the mistake. Tap again to see the correct form."
                        else -> "Showing the correct form. Tap again to go back to the whole body."
                    },
                    style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                )
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
    ) { Icon(icon, contentDescription = label, tint = Color.White) }
}

@Composable
private fun SpeedSelector(speed: Float, accent: Color, onPick: (Float) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        SPEEDS.forEach { s ->
            val active = s == speed
            val label = if (s == 1f) "1×" else "${s}×"
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(if (active) accent else Color.Transparent)
                    .clickable { onPick(s) }.padding(horizontal = 10.dp, vertical = 7.dp)
                    .semantics { contentDescription = "Speed $s times"; selected = active },
            ) { Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) Color.Black else Color.White) }
        }
    }
}

@Composable
private fun SexToggle(sex: ExerciseSex, accent: Color, onPick: (ExerciseSex) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f)).padding(3.dp),
    ) {
        ExerciseSex.entries.forEach { s ->
            val active = s == sex
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(if (active) accent else Color.Transparent)
                    .clickable { if (!active) onPick(s) }.padding(horizontal = 10.dp, vertical = 9.dp)
                    .semantics { contentDescription = if (s == ExerciseSex.MALE) "Male model" else "Female model"; selected = active },
            ) {
                Text(if (s == ExerciseSex.MALE) "Male" else "Female", style = MaterialTheme.typography.labelMedium, color = if (active) Color.Black else Color.White)
            }
        }
    }
}

@Composable
fun Chip(text: String, active: Boolean, color: Color, label: String = text, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.clip(shape)
            .background(if (active) color.copy(alpha = 0.18f) else Color.Transparent)
            .border(1.dp, if (active) color else FitTheme.extra.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .semantics { contentDescription = label; selected = active },
    ) {
        Text(
            text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = if (active) color else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Small "3D" badge used in lists to show that an exercise has a 3D model. */
@Composable
fun ThreeDBadge(color: Color = MaterialTheme.colorScheme.primary) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.16f)).padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(3.dp))
        Text("3D", style = MaterialTheme.typography.labelSmall, color = color)
    }
}
