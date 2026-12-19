package com.fitatlas.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.LaunchedEffect
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.CardioAccess
import com.fitatlas.app.data.Diet
import com.fitatlas.app.data.Equipment
import com.fitatlas.app.data.Gender
import com.fitatlas.app.data.Goal
import com.fitatlas.app.data.Level
import com.fitatlas.app.data.NutritionEngine
import com.fitatlas.app.data.Profile
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.theme.Accents
import com.fitatlas.app.ui.theme.EyebrowStyle
import com.fitatlas.app.ui.theme.FitTheme

private const val STEPS = 7
private const val DAY_MS = 86_400_000L

fun goalIcon(g: Goal): ImageVector = when (g) {
    Goal.FAT_LOSS -> Icons.Rounded.LocalFireDepartment
    Goal.MUSCLE -> Icons.Rounded.FitnessCenter
    Goal.FITNESS -> Icons.Rounded.SelfImprovement
    Goal.AEROBIC -> Icons.Rounded.MonitorHeart
    Goal.IRONMAN -> Icons.Rounded.EmojiEvents
    Goal.HYROX -> Icons.AutoMirrored.Rounded.DirectionsRun
}

fun goalColor(g: Goal): Color = when (g) {
    Goal.FAT_LOSS -> Accents.Warmup
    Goal.MUSCLE -> Accents.Strength
    Goal.FITNESS -> Accents.Mobility
    Goal.AEROBIC -> Accents.Cardio
    Goal.IRONMAN -> Accents.Race
    Goal.HYROX -> Accents.Cooldown
}

private val JOINTS = listOf(
    "j_knee" to "Knee", "j_shoulder" to "Shoulder", "j_lumbar" to "Lower back", "j_hip" to "Hip",
    "j_ankle" to "Ankle", "j_wrist" to "Wrist", "j_elbow" to "Elbow", "j_cervical" to "Neck",
)

/** "Build my plan" wizard. Works for first launch and for editing later. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(vm: AppViewModel, nav: Nav, onDone: () -> Unit) {
    val saved by vm.profile.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf(saved) }
    var step by remember { mutableIntStateOf(0) }
    var ageText by remember { mutableStateOf(saved.age.toString()) }
    var heightText by remember { mutableStateOf(saved.heightCm.toString()) }
    var weightText by remember { mutableStateOf(trim(saved.weightKg)) }
    var targetText by remember { mutableStateOf(saved.targetWeightKg?.let { trim(it) } ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    // new plans default to starting today; edits keep the current Day 1 unless changed
    LaunchedEffect(Unit) { if (!saved.onboarded) draft = draft.copy(planStartEpochDay = LocalDate.now().toEpochDay()) }

    if (showDatePicker) {
        val minDay = LocalDate.now().toEpochDay() - 14
        val maxDay = LocalDate.now().toEpochDay() + 120
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = draft.planStartEpochDay * DAY_MS,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = (utcTimeMillis / DAY_MS) in minDay..maxDay
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { draft = draft.copy(planStartEpochDay = it / DAY_MS) }
                    showDatePicker = false
                }) { Text("Set Day 1") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = pickerState) }
    }

    val age = ageText.toIntOrNull()
    val height = heightText.toIntOrNull()
    val weight = weightText.toFloatOrNull()
    val bodyValid = age != null && age in 16..80 && height != null && height in 120..220 && weight != null && weight in 30f..250f
    val canContinue = when (step) {
        1 -> bodyValid
        4 -> draft.cardio.isNotEmpty() || draft.goal in setOf(Goal.MUSCLE, Goal.FITNESS, Goal.FAT_LOSS)
        else -> true
    }

    fun commitBody() {
        if (bodyValid) draft = draft.copy(age = age!!, heightCm = height!!, weightKg = weight!!,
            targetWeightKg = targetText.toFloatOrNull()?.takeIf { it in 30f..250f })
    }

    Column(Modifier.fillMaxSize()) {
        // top bar
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) IconButton(onClick = { step-- }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            else if (saved.onboarded) IconButton(onClick = nav::back) { Icon(Icons.Rounded.Close, "Close") }
            else Spacer(Modifier.size(48.dp))
            LinearProgressIndicator(
                progress = { (step + 1) / STEPS.toFloat() },
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            Text("${step + 1}/$STEPS", style = MaterialTheme.typography.labelLarge, color = FitTheme.extra.muted)
            Spacer(Modifier.width(8.dp))
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            when (step) {
                0 -> {
                    Heading("BUILD MY PLAN", "What's your main goal?", "Your workouts, calories and macros are built around this.")
                    Goal.entries.forEach { g ->
                        SelectCard(g.label, g.blurb, draft.goal == g, goalIcon(g), goalColor(g)) { draft = draft.copy(goal = g) }
                    }
                }
                1 -> {
                    Heading("ABOUT YOU", "Your body", "Used for your calorie and macro targets. Stored only on this phone.")
                    Label("Gender")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Gender.entries.forEach { g ->
                            Chip(g.label, draft.gender == g, Modifier.weight(1f)) { draft = draft.copy(gender = g) }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumberField("Age", ageText, "yrs", Modifier.weight(1f), age != null && age !in 16..80) { ageText = it.filter(Char::isDigit).take(2) }
                        NumberField("Height", heightText, "cm", Modifier.weight(1f), height != null && height !in 120..220) { heightText = it.filter(Char::isDigit).take(3) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumberField("Weight", weightText, "kg", Modifier.weight(1f), weight != null && weight !in 30f..250f, decimal = true) { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) }
                        NumberField("Target (optional)", targetText, "kg", Modifier.weight(1f), false, decimal = true) { targetText = it.filter { c -> c.isDigit() || c == '.' }.take(5) }
                    }
                    if (age != null && age < 16) Hint("FitAtlas plans are for ages 16 and over.")
                }
                2 -> {
                    Heading("EXPERIENCE", "Your training level", "This sets exercise choice, volume and progression speed.")
                    Level.entries.forEach { l ->
                        SelectCard(l.label, l.blurb, draft.level == l, null, MaterialTheme.colorScheme.primary) { draft = draft.copy(level = l) }
                    }
                }
                3 -> {
                    Heading("SCHEDULE", "How much time do you have?", "Be realistic — consistency beats a perfect plan.")
                    Label("Days per week")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        (2..7).forEach { d -> Chip("$d", draft.daysPerWeek == d, Modifier.width(52.dp)) { draft = draft.copy(daysPerWeek = d) } }
                    }
                    Spacer(Modifier.height(18.dp))
                    Label("Minutes per session")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(30, 45, 60, 75, 90, 120).forEach { m ->
                            Chip(if (m == 120) "120+" else "$m", draft.minutesPerSession == m, Modifier.width(64.dp)) { draft = draft.copy(minutesPerSession = m) }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Label("When do you want to start? (that day is Day 1)")
                    val todayDay = LocalDate.now().toEpochDay()
                    val nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).toEpochDay()
                    val presets = listOf("Today" to todayDay, "Tomorrow" to todayDay + 1, "Next Monday" to nextMonday)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        presets.forEach { (label, d) -> Chip(label, draft.planStartEpochDay == d) { draft = draft.copy(planStartEpochDay = d) } }
                        val custom = presets.none { it.second == draft.planStartEpochDay }
                        Chip(if (custom) LocalDate.ofEpochDay(draft.planStartEpochDay).format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())) else "Pick a date…", custom) {
                            showDatePicker = true
                        }
                    }
                    Hint("Day 1: " + LocalDate.ofEpochDay(draft.planStartEpochDay).format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())))
                    if (draft.goal == Goal.IRONMAN) {
                        Spacer(Modifier.height(18.dp))
                        Label("Race day is ${draft.raceWeeks} weeks after Day 1 (" +
                            LocalDate.ofEpochDay(draft.planStartEpochDay + draft.raceWeeks * 7L - 1).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())) + ")")
                        Slider(
                            value = draft.raceWeeks.toFloat(), onValueChange = { draft = draft.copy(raceWeeks = it.toInt()) },
                            valueRange = 8f..40f, steps = 31,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Hint("≈ ${"%.1f".format(draft.daysPerWeek * draft.minutesPerSession / 60f)} hours of training a week")
                }
                4 -> {
                    Heading("EQUIPMENT", "Where will you train?", "Exercises are picked from what you have.")
                    Equipment.entries.forEach { e ->
                        SelectCard(e.label, e.blurb, draft.equipment == e, null, MaterialTheme.colorScheme.primary) { draft = draft.copy(equipment = e) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Label("Cardio you can do (pick all that apply)")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CardioAccess.entries.forEach { c ->
                            Chip(c.label, c in draft.cardio) {
                                draft = draft.copy(cardio = if (c in draft.cardio) draft.cardio - c else draft.cardio + c)
                            }
                        }
                    }
                    if (draft.goal == Goal.IRONMAN && !draft.cardio.containsAll(setOf(CardioAccess.RUN, CardioAccess.BIKE, CardioAccess.POOL)))
                        Hint("Ironman needs running, a bike and a pool. Missing ones are still scheduled — swap in what you can.")
                }
                5 -> {
                    Heading("FOOD & BODY", "Diet and joints to protect", "Meals use Indian foods. Exercises that load a protected joint are avoided.")
                    Label("Diet")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Diet.entries.forEach { d -> Chip(d.label, draft.diet == d) { draft = draft.copy(diet = d) } }
                    }
                    Spacer(Modifier.height(18.dp))
                    Label("Any joints to protect? (optional)")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        JOINTS.forEach { (id, name) ->
                            Chip(name, id in draft.injuries) {
                                draft = draft.copy(injuries = if (id in draft.injuries) draft.injuries - id else draft.injuries + id)
                            }
                        }
                    }
                    Hint("For pain or a recent injury, check with a physio first.")
                }
                else -> {
                    val overview = remember(draft) { vm.planEngine.overview(draft) }
                    val targets = remember(draft, overview) { NutritionEngine.targets(draft, overview.weeklyMinutes) }
                    Heading("YOUR PLAN", overview.title, overview.split + " · Day 1 is " +
                        LocalDate.ofEpochDay(draft.planStartEpochDay).format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())))
                    AppCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            overview.highlights.forEach { h ->
                                Row { Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(10.dp)); Text(h, style = MaterialTheme.typography.bodyMedium) }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    AppCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("DAILY NUTRITION", style = EyebrowStyle, color = Accents.Nutrition)
                            Spacer(Modifier.height(6.dp))
                            Text("${targets.kcal} kcal", style = MaterialTheme.typography.headlineMedium)
                            Text(targets.adjustmentLabel, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                MacroText("Protein", targets.proteinG, Accents.Cardio)
                                MacroText("Carbs", targets.carbsG, Accents.Warmup)
                                MacroText("Fat", targets.fatG, Accents.Cooldown)
                            }
                        }
                    }
                    overview.warnings.forEach { w -> Spacer(Modifier.height(8.dp)); Hint("⚠ $w") }
                    Spacer(Modifier.height(16.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        Button(
            onClick = {
                if (step == 1) commitBody()
                if (step < STEPS - 1) step++ else { vm.completeOnboarding(draft); onDone() }
            },
            enabled = canContinue,
            modifier = Modifier.fillMaxWidth().padding(20.dp).height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
        ) { Text(if (step < STEPS - 1) "Continue" else if (saved.onboarded) "Update my plan" else "Create my plan") }
    }
}

private fun trim(f: Float) = if (f % 1f == 0f) f.toInt().toString() else f.toString()

@Composable
private fun Heading(eyebrow: String, title: String, subtitle: String) {
    Spacer(Modifier.height(8.dp))
    Text(eyebrow, style = EyebrowStyle, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(6.dp))
    Text(title, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(6.dp))
    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted)
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = FitTheme.extra.muted)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun Hint(text: String) {
    Spacer(Modifier.height(10.dp))
    Text(text, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
}

@Composable
private fun MacroText(label: String, grams: Int, color: Color) {
    Column {
        Text("$grams g", style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = FitTheme.extra.muted)
    }
}

@Composable
fun SelectCard(title: String, subtitle: String, selected: Boolean, icon: ImageVector?, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(shape)
            .background(if (selected) accent.copy(alpha = 0.14f) else FitTheme.extra.card)
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else FitTheme.extra.cardBorder, shape)
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accent)
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
        }
        Box(
            Modifier.size(22.dp).clip(CircleShape)
                .border(2.dp, if (selected) accent else FitTheme.extra.cardBorder, CircleShape)
                .background(if (selected) accent else Color.Transparent),
        )
    }
}

@Composable
fun Chip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier.clip(shape)
            .background(if (selected) accent else FitTheme.extra.card)
            .border(1.dp, if (selected) accent else FitTheme.extra.cardBorder, shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun NumberField(label: String, value: String, suffix: String, modifier: Modifier, error: Boolean, decimal: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, suffix = { Text(suffix) },
        singleLine = true, isError = error, modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
    )
}
