package com.fitatlas.app.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitatlas.app.data.ContentRepository
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.formatClock
import com.fitatlas.app.ui.formatDuration
import com.fitatlas.app.ui.theme.EyebrowStyle
import com.fitatlas.app.ui.theme.FitTheme
import com.fitatlas.app.ui.theme.accentFor
import com.fitatlas.app.ui.zoneToBpm
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TimerStep(val title: String, val subtitle: String, val seconds: Int, val zone: String = "")

data class TimerUi(
    val index: Int = 0,
    val remaining: Int = 0,
    val running: Boolean = false,
    val finished: Boolean = false,
    val elapsed: Int = 0,
)

class TimerViewModel(val steps: List<TimerStep>) : ViewModel() {
    private val _ui = MutableStateFlow(TimerUi(remaining = steps.firstOrNull()?.seconds ?: 0, finished = steps.isEmpty()))
    val ui: StateFlow<TimerUi> = _ui.asStateFlow()
    private var job: Job? = null

    fun toggle() = if (_ui.value.running) pause() else start()

    fun start() {
        if (_ui.value.finished) return
        _ui.value = _ui.value.copy(running = true)
        job?.cancel()
        job = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                tick()
            }
        }
    }

    fun pause() {
        job?.cancel()
        _ui.value = _ui.value.copy(running = false)
    }

    private fun tick() {
        val s = _ui.value
        if (!s.running || s.finished) return
        val r = s.remaining - 1
        if (r <= 0) moveTo(s.index + 1, s.elapsed + 1) else _ui.value = s.copy(remaining = r, elapsed = s.elapsed + 1)
    }

    private fun moveTo(index: Int, elapsed: Int) {
        val s = _ui.value
        _ui.value = if (index >= steps.size) {
            job?.cancel()
            s.copy(index = steps.lastIndex, remaining = 0, running = false, finished = true, elapsed = elapsed)
        } else {
            s.copy(index = index, remaining = steps[index].seconds, elapsed = elapsed)
        }
    }

    fun next() = moveTo(_ui.value.index + 1, _ui.value.elapsed)

    fun previous() {
        val i = (_ui.value.index - 1).coerceAtLeast(0)
        _ui.value = _ui.value.copy(index = i, remaining = steps[i].seconds, finished = false)
    }

    override fun onCleared() {
        job?.cancel()
    }
}

private fun buildSteps(repo: ContentRepository, mode: String, id: String): Triple<String, String, List<TimerStep>>? {
    val ready = TimerStep("Get ready", "Starting soon", 5)
    return if (mode == "group") {
        val (cat, group) = repo.group(id) ?: return null
        val steps = group.activities.map {
            TimerStep(it.name, it.prescription, it.seconds ?: ContentRepository.DEFAULT_DRILL_SECONDS)
        }
        Triple(group.name, cat.id, listOf(ready) + steps)
    } else {
        val ref = repo.exercise(id) ?: return null
        val ex = ref.exercise
        val steps = if (ex.plan.isNotEmpty()) ex.plan.map { TimerStep(it.label, ex.name, it.seconds, it.zone) }
        else listOf(TimerStep(ex.name, ex.prescription, ex.seconds ?: ContentRepository.DEFAULT_DRILL_SECONDS))
        Triple(ex.name, ref.category.id, listOf(ready) + steps)
    }
}

@Composable
fun TimerScreen(vm: AppViewModel, nav: Nav, mode: String, id: String) {
    val repo = vm.content
    val built = remember(mode, id) { buildSteps(repo, mode, id) } ?: return NotFound(nav)
    val (title, categoryId, steps) = built
    val accent = accentFor(categoryId)
    val timer: TimerViewModel = viewModel(key = "timer_${mode}_$id") { TimerViewModel(steps) }
    val ui by timer.ui.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var logged by remember { mutableStateOf(false) }

    // Auto-start with the 5-second "Get ready" countdown.
    LaunchedEffect(Unit) {
        if (!ui.running && !ui.finished && ui.elapsed == 0 && ui.index == 0) timer.start()
    }

    // Keep the screen awake during a session.
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Audio + haptic cues.
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 85) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { tone?.release() } }
    var lastIndex by remember { mutableStateOf(ui.index) }
    LaunchedEffect(ui.index, ui.finished) {
        if (ui.finished) {
            tone?.startTone(ToneGenerator.TONE_PROP_ACK, 600)
            vibrate(context, 500)
        } else if (ui.index != lastIndex) {
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
            vibrate(context, 250)
        }
        lastIndex = ui.index
    }
    LaunchedEffect(ui.remaining) {
        if (ui.running && ui.remaining in 1..3) tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
    }
    LaunchedEffect(ui.finished) {
        if (ui.finished && !logged && ui.elapsed > 10) {
            vm.log(id, title, categoryId, durationSec = ui.elapsed)
            logged = true
        }
    }

    val step = steps[ui.index]
    val stepProgress by animateFloatAsState(
        targetValue = if (step.seconds == 0) 0f else 1f - ui.remaining / step.seconds.toFloat(), label = "step",
    )
    val totalSeconds = steps.sumOf { it.seconds }
    val doneSeconds = steps.take(ui.index).sumOf { it.seconds } + (step.seconds - ui.remaining)

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = nav::back,
                modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) { Icon(Icons.Rounded.Close, "Close") }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    "Step ${ui.index + 1} of ${steps.size} · ${formatDuration(totalSeconds)} total",
                    style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { if (totalSeconds == 0) 0f else (doneSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )

        if (ui.finished) {
            FinishedView(accent, title, ui.elapsed, onDone = nav::back)
            return@Column
        }

        Spacer(Modifier.weight(1f))
        // Big progress ring
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val track = MaterialTheme.colorScheme.surfaceContainerHigh
            Canvas(Modifier.size(280.dp)) {
                val stroke = 16.dp.toPx()
                val inset = Offset(stroke / 2, stroke / 2)
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(track, 0f, 360f, false, topLeft = inset, size = arcSize, style = Stroke(stroke))
                drawArc(
                    accent, -90f, 360f * stepProgress, false, topLeft = inset, size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    formatClock(ui.remaining),
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold, fontSize = 68.sp),
                )
                Text(if (ui.running) "REMAINING" else "PAUSED", style = EyebrowStyle, color = FitTheme.extra.muted)
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(step.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Text(step.subtitle, style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        if (step.zone.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            val bpm = zoneToBpm(step.zone, profile)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    if (bpm != null) "${step.zone} · $bpm" else step.zone,
                    style = MaterialTheme.typography.labelLarge, color = accent,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.15f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        steps.getOrNull(ui.index + 1)?.let { nextStep ->
            Text(
                "Next: ${nextStep.title} · ${formatDuration(nextStep.seconds)}",
                style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
        }
        Row(
            Modifier.fillMaxWidth().padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundControl(Icons.Rounded.SkipPrevious, "Previous", 56) { timer.previous() }
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(accent),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = { timer.toggle() }, modifier = Modifier.size(84.dp)) {
                    Icon(
                        if (ui.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (ui.running) "Pause" else "Start",
                        tint = Color.Black, modifier = Modifier.size(40.dp),
                    )
                }
            }
            RoundControl(Icons.Rounded.SkipNext, "Skip", 56) { timer.next() }
        }
    }
}

@Composable
private fun RoundControl(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, size: Int, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) { Icon(icon, contentDescription = label) }
}

@Composable
private fun FinishedView(accent: Color, title: String, elapsed: Int, onDone: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(96.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.EmojiEvents, null, tint = accent, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("Session complete", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text("$title · ${formatDuration(elapsed)}", style = MaterialTheme.typography.bodyLarge, color = FitTheme.extra.muted)
        Text("Saved to your history", style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onDone, modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
        ) { Text("Done") }
    }
}

@SuppressLint("MissingPermission")
@Suppress("DEPRECATION")
private fun vibrate(context: Context, ms: Long) {
    val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) }
}
