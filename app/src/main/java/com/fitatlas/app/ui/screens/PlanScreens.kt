package com.fitatlas.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.PlanItem
import com.fitatlas.app.data.PlanSession
import com.fitatlas.app.data.Profile
import com.fitatlas.app.data.SessionType
import com.fitatlas.app.data.local.LogEntity
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.anim.AnimMapping
import com.fitatlas.app.ui.anim.ExerciseAnimation
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.EmptyState
import com.fitatlas.app.ui.components.Pill
import com.fitatlas.app.ui.components.ScreenHeader
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.formatDuration
import com.fitatlas.app.ui.theme.Accents
import com.fitatlas.app.ui.theme.EyebrowStyle
import com.fitatlas.app.ui.theme.FitTheme
import com.fitatlas.app.ui.zoneToBpm
import java.time.format.DateTimeFormatter
import java.util.Locale

// ------------------------------------------------------------------ shared helpers

fun sessionColor(t: SessionType): Color = when (t) {
    SessionType.STRENGTH -> Accents.Strength
    SessionType.CARDIO -> Accents.Cardio
    SessionType.ENDURANCE -> Accents.Race
    SessionType.HYROX -> Accents.Cooldown
    SessionType.MOBILITY -> Accents.Mobility
    SessionType.REST -> Color(0xFF8A94A3)
}

fun sessionLogId(p: Profile, s: PlanSession) = "plan:${p.planStartEpochDay}:${s.id}"

private val dayShort = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())

/** Double progression: same weight until you hit the top of the range, then add a little. */
fun suggestLoad(logs: List<LogEntity>, item: PlanItem): String? {
    if (!item.strength || item.repsHigh == 0) return null
    val last = logs.firstOrNull { it.itemId == item.exerciseId && it.weightKg != null } ?: return "First time: leave 2–3 reps in reserve, then log it"
    val kg = last.weightKg ?: return null
    val step = if (item.lowerBody) 5.0 else 2.5
    fun f(x: Double) = if (x % 1.0 == 0.0) x.toInt().toString() else "%.1f".format(x)
    return if ((last.reps ?: 0) >= item.repsHigh) "Try ${f(kg + step)} kg (last ${f(kg)} kg × ${last.reps})"
    else "Stay at ${f(kg)} kg — aim for ${item.repsHigh} reps"
}

@Composable
fun SessionCard(s: PlanSession, dateLabel: String, done: Boolean, highlight: Boolean = false, onClick: () -> Unit) {
    val c = sessionColor(s.type)
    AppCard(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp),
        onClick = if (s.type == SessionType.REST) null else onClick,
        containerColor = if (highlight) c.copy(alpha = 0.10f) else FitTheme.extra.card,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(44.dp).clip(RoundedCornerShape(2.dp)).background(c))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(dateLabel.uppercase(), style = EyebrowStyle, color = c)
                Spacer(Modifier.height(2.dp))
                Text(s.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    s.subtitle + if (s.minutes > 0) " · ${s.minutes} min" else "",
                    style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (done) Icon(Icons.Rounded.CheckCircle, "Done", tint = MaterialTheme.colorScheme.primary)
            else if (s.type != SessionType.REST) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FitTheme.extra.muted)
        }
    }
}

// ------------------------------------------------------------------ Plan tab

@Composable
fun PlanScreen(vm: AppViewModel, nav: Nav) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    if (!profile.onboarded) {
        Column {
            ScreenHeader(title = "Your plan", subtitle = "Answer a few questions and FitAtlas builds a weekly program for you.")
            EmptyState(Icons.Rounded.Edit, "No plan yet", "Takes about a minute.")
            Button(onClick = { nav.to(Routes.ONBOARDING) }, modifier = Modifier.fillMaxWidth().padding(20.dp).height(54.dp)) { Text("Build my plan") }
        }
        return
    }
    val engine = vm.planEngine
    val total = engine.programWeeks(profile)
    val current = remember(profile) { engine.currentWeek(profile) }
    var weekState by rememberSaveable { mutableIntStateOf(current) }
    // keep the week valid if the plan length changes (e.g. switching to a shorter Ironman build)
    val week = weekState.coerceIn(1, total)
    val overview = remember(profile) { engine.overview(profile) }
    val plan = remember(profile, week) { engine.week(profile, week) }
    val doneIds = logs.map { it.itemId }.toSet()
    val today = engine.todayIndex(profile)

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader(
                title = overview.title, eyebrow = "Your plan", subtitle = overview.split,
                actions = {
                    IconButton(onClick = { nav.to(Routes.ONBOARDING) }) { Icon(Icons.Rounded.Edit, "Edit plan") }
                },
            )
        }
        item {
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    overview.highlights.forEach { h ->
                        Row { Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(10.dp)); Text(h, style = MaterialTheme.typography.bodyMedium) }
                    }
                    overview.warnings.forEach { w ->
                        Row { Icon(Icons.Rounded.Warning, null, tint = Accents.Warmup, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(10.dp)); Text(w, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted) }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (week > 1) weekState = week - 1 }, enabled = week > 1) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous week") }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Week $week of $total" + if (week == current) " · this week" else "", style = MaterialTheme.typography.titleMedium)
                    Text(plan.phase, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { if (week < total) weekState = week + 1 }, enabled = week < total) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next week") }
            }
            Text(plan.note, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        }
        items(plan.days, key = { it.id }) { s ->
            val date = engine.dateOf(profile, week, s.day)
            SessionCard(s, "Day ${engine.dayNumber(profile, week, s.day)} · " + date.format(dayShort), done = sessionLogId(profile, s) in doneIds,
                highlight = week == current && s.day == today) {
                nav.to(Routes.session(week, s.day))
            }
        }
    }
}

// ------------------------------------------------------------------ Session detail

@Composable
fun SessionScreen(vm: AppViewModel, nav: Nav, week: Int, day: Int) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val engine = vm.planEngine
    val s = remember(profile, week, day) { engine.week(profile, week).days.getOrNull(day) } ?: return NotFound(nav)
    val color = sessionColor(s.type)
    val done = logs.any { it.itemId == sessionLogId(profile, s) }
    var logFor by remember { mutableStateOf<PlanItem?>(null) }
    val figure = MaterialTheme.colorScheme.onSurface
    val three by vm.threeD.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
            item {
                ScreenHeader(
                    title = s.title, eyebrow = "${s.type.label} · Day ${engine.dayNumber(profile, week, day)} · ${engine.dateOf(profile, week, day).format(dayShort)}",
                    subtitle = s.subtitle + if (s.minutes > 0) " · ~${s.minutes} min" else "", accent = color, onBack = nav::back,
                )
            }
            s.note?.let { n -> item { Text(n, style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted, modifier = Modifier.padding(horizontal = 20.dp)) } }
            s.warmupGroupId?.let { gid ->
                vm.content.group(gid)?.second?.let { g ->
                    item { RoutineRow("Warm-up", g.name, "${g.activities.size} drills · ${formatDuration(vm.content.routineSeconds(g))}", Accents.Warmup) { nav.to(Routes.timerGroup(gid)) } }
                }
            }
            item { SectionTitle(if (s.type == SessionType.STRENGTH) "Exercises" else "Session") }
            items(s.items, key = { it.exerciseId + it.name }) { item ->
                val ex = vm.content.exercise(item.exerciseId)?.exercise
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp), onClick = { nav.to(Routes.exercise(item.exerciseId)) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (ex != null) {
                            Box(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                                ExerciseAnimation(
                                    patternId = ex.anim, accent = color, figure = figure, modifier = Modifier.fillMaxSize().padding(6.dp),
                                    highlight = AnimMapping.segments(ex.primary), weight = AnimMapping.weight(ex.equip),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val bpm = Regex("""Zone.*HRmax""").find(item.detail)?.value?.let { zoneToBpm(it, profile) }
                            Text(item.detail + (bpm?.let { " · $it" } ?: "") + (item.restSec?.let { " · rest ${formatDuration(it)}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall, color = color)
                            suggestLoad(logs, item)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted) }
                            if (item.caution) Text("⚠ Loads a joint you protect — go light or skip", style = MaterialTheme.typography.bodySmall, color = Accents.Warmup)
                        }
                        if (three.has(item.exerciseId)) {
                            // Opens the 3D model on top of the session; back returns here with logged sets untouched.
                            IconButton(onClick = { nav.to(Routes.viewer3d(item.exerciseId)) }) {
                                Icon(Icons.Rounded.ViewInAr, "View ${item.name} in 3D", tint = color)
                            }
                        }
                        if (item.strength) {
                            IconButton(onClick = { logFor = item }) { Icon(Icons.Rounded.Add, "Log sets", tint = color) }
                        }
                    }
                }
            }
            s.cooldownGroupId?.let { gid ->
                vm.content.group(gid)?.second?.let { g ->
                    item { RoutineRow("Cool-down", g.name, "${g.activities.size} drills · ${formatDuration(vm.content.routineSeconds(g))}", Accents.Cooldown) { nav.to(Routes.timerGroup(gid)) } }
                }
            }
        }
        Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f)) {
            Button(
                onClick = { if (!done) vm.log(sessionLogId(profile, s), "${s.title} (plan)", "plan", durationSec = s.minutes * 60) },
                enabled = !done,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.Black),
            ) {
                Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Check, null)
                Spacer(Modifier.width(8.dp))
                Text(if (done) "Session completed" else "Mark session complete")
            }
        }
    }

    logFor?.let { item ->
        LogSetsDialog(
            onDismiss = { logFor = null },
            onSave = { sets, reps, kg, note ->
                vm.log(item.exerciseId, item.name, "strength", sets = sets, reps = reps, weightKg = kg, note = note)
                logFor = null
            },
        )
    }
}

@Composable
private fun RoutineRow(label: String, name: String, detail: String, color: Color, onStart: () -> Unit) {
    AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), containerColor = color.copy(alpha = 0.10f)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label.uppercase(), style = EyebrowStyle, color = color)
                Text(name, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
            }
            OutlinedButton(onClick = onStart) {
                Icon(Icons.Rounded.PlayArrow, null, tint = color)
                Spacer(Modifier.width(4.dp))
                Text("Start", color = color)
            }
        }
    }
}

/** Mon–Sun strip used on Today. */
@Composable
fun WeekStrip(days: List<PlanSession>, done: Set<String>, profile: Profile, today: Int, onClick: (PlanSession) -> Unit) {
    val labels = days.map { s ->
        java.time.LocalDate.ofEpochDay(profile.planStartEpochDay + (s.week - 1) * 7L + s.day)
            .dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.getDefault())
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        days.forEach { s ->
            val c = sessionColor(s.type)
            val isDone = sessionLogId(profile, s) in done
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(labels[s.day], style = MaterialTheme.typography.labelMedium, color = if (s.day == today) MaterialTheme.colorScheme.primary else FitTheme.extra.muted)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .background(if (isDone) c else if (s.type == SessionType.REST) Color.Transparent else c.copy(alpha = 0.16f))
                        .border(if (s.day == today) 2.dp else 1.dp, if (s.day == today) MaterialTheme.colorScheme.primary else FitTheme.extra.cardBorder, CircleShape)
                        .clickable(enabled = s.type != SessionType.REST) { onClick(s) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isDone) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    else if (s.type != SessionType.REST) Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                }
            }
        }
    }
}
