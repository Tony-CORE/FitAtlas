package com.fitatlas.app.data

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class SessionType(val label: String) {
    STRENGTH("Strength"), CARDIO("Cardio"), ENDURANCE("Endurance"), HYROX("HYROX"), MOBILITY("Mobility"), REST("Rest")
}

data class PlanItem(
    val exerciseId: String,
    val name: String,
    /** "4 × 6–10" or "45 min · Zone 2 · 60–70% HRmax" */
    val detail: String,
    val restSec: Int? = null,
    val repsHigh: Int = 0,
    val lowerBody: Boolean = false,
    val strength: Boolean = false,
    val caution: Boolean = false,
)

data class PlanSession(
    val id: String,
    val week: Int,
    /** 0..6 inside the 7-day block; 0 is the same weekday as the start date */
    val day: Int,
    val type: SessionType,
    val title: String,
    val subtitle: String,
    val minutes: Int,
    val items: List<PlanItem>,
    val warmupGroupId: String? = null,
    val cooldownGroupId: String? = null,
    val note: String? = null,
)

data class PlanWeek(val week: Int, val phase: String, val note: String, val days: List<PlanSession>)

data class PlanOverview(
    val title: String,
    val split: String,
    val sessionsPerWeek: Int,
    val weeks: Int,
    val weeklyMinutes: Int,
    val highlights: List<String>,
    val warnings: List<String>,
)

/** Context handed to every session builder. */
class PlanCtx(val p: Profile, val week: Int, val phase: String, val deload: Boolean)

/** Builds one day's session: (context, day index) -> session. */
typealias SessionBuilder = (PlanCtx, Int) -> PlanSession

/**
 * Offline, rule-based training-plan generator. The plan is a pure function of the profile, so it never
 * needs to be stored: change the profile and the plan updates. Exercises come from the existing library
 * and respect equipment, level and the joints the user wants to protect.
 */
class PlanEngine(private val repo: ContentRepository) {

    // ------------------------------------------------------------------ public API

    fun programWeeks(p: Profile): Int = if (p.goal == Goal.IRONMAN) p.raceWeeks.coerceIn(8, 40) else 12

    /** Days until the plan starts (0 = starts today or already started). */
    fun daysUntilStart(p: Profile, today: LocalDate = LocalDate.now()): Int =
        (p.planStartEpochDay - today.toEpochDay()).coerceAtLeast(0).toInt()

    /** Plan week for a date. Week 1 begins on the start date the user picked (that day is "Day 1"). */
    fun currentWeek(p: Profile, today: LocalDate = LocalDate.now()): Int {
        val days = today.toEpochDay() - p.planStartEpochDay
        if (days < 0) return 1
        val w = (days / 7).toInt() + 1
        val len = programWeeks(p)
        return if (p.goal == Goal.IRONMAN) w.coerceIn(1, len) else ((w - 1) % len) + 1
    }

    /** Position of [today] inside its plan week (0..6), or -1 before the plan starts. */
    fun todayIndex(p: Profile, today: LocalDate = LocalDate.now()): Int {
        val days = today.toEpochDay() - p.planStartEpochDay
        if (days < 0) return -1
        if (p.goal == Goal.IRONMAN && days >= programWeeks(p) * 7L) return 6
        return (days % 7).toInt()
    }

    /** Day number since the start (Day 1 = start date). */
    fun dayNumber(p: Profile, week: Int, day: Int): Int = (week - 1) * 7 + day + 1

    fun dateOf(p: Profile, week: Int, day: Int): LocalDate =
        LocalDate.ofEpochDay(p.planStartEpochDay + (week - 1) * 7L + day)

    fun overview(p: Profile): PlanOverview {
        val days = p.daysPerWeek.coerceIn(2, 7)
        val sample = week(p, 2)
        val weeklyMinutes = sample.days.sumOf { it.minutes }
        val split = when (p.goal) {
            Goal.MUSCLE -> muscleSplitName(days, p.level)
            Goal.FAT_LOSS -> "Strength + cardio (${strengthCountFatLoss(days)} strength days)"
            Goal.FITNESS -> "Hybrid: strength, cardio & mobility"
            Goal.AEROBIC -> "80/20 endurance (mostly easy, 1 hard day)"
            Goal.IRONMAN -> "Swim · bike · run, periodised to race day"
            Goal.HYROX -> "Run intervals + stations + compromised running"
        }
        val highlights = buildList {
            add("${programWeeks(p)}-week program · $days sessions a week · ~${p.minutesPerSession} min each")
            if (p.goal == Goal.IRONMAN) add("Phases: Base → Build → Peak → Taper, counted back from race day")
            else add("Week 1 is a calibration week · every 5th week is a lighter deload")
            add("Weights go up when you hit the top of the rep range (double progression)")
            if (p.injuries.isNotEmpty()) add("Avoids loading: ${p.injuries.joinToString { jointName(it) }}")
        }
        val warnings = buildList {
            if (p.goal == Goal.IRONMAN && weeklyMinutes < 360) add("Ironman training usually needs 6+ hours a week. Consider more days or longer sessions.")
            if (p.goal == Goal.IRONMAN && CardioAccess.POOL !in p.cardio) add("No pool selected — swim sessions are still scheduled; swap in open water or technique work when you can.")
            if (p.goal == Goal.HYROX && p.equipment != Equipment.GYM) add("HYROX stations need a gym (sled, SkiErg, rower). Substitute where needed.")
            if (p.goal == Goal.MUSCLE && days <= 2) add("2 days works, but 3–4 days builds muscle faster.")
        }
        return PlanOverview(goalTitle(p.goal), split, days, programWeeks(p), weeklyMinutes, highlights, warnings)
    }

    fun week(p: Profile, week: Int): PlanWeek {
        val days = p.daysPerWeek.coerceIn(2, 7)
        val phase = phase(p, week)
        val deload = p.goal != Goal.IRONMAN && week % 5 == 0
        val ctx = PlanCtx(p, week, phase, deload)
        val sessions: List<SessionBuilder> = when (p.goal) {
            Goal.MUSCLE -> muscleWeek(days, p.level)
            Goal.FAT_LOSS -> fatLossWeek(days, p.level)
            Goal.FITNESS -> fitnessWeek(days)
            Goal.AEROBIC -> aerobicWeek(days, p.level)
            Goal.IRONMAN -> ironmanWeek(days, phase)
            Goal.HYROX -> hyroxWeek(days, week, p.level)
        }
        val slots = DAY_SLOTS.getValue(days)
        val byDay = arrayOfNulls<PlanSession>(7)
        sessions.forEachIndexed { i, b -> byDay[slots[i]] = b(ctx, slots[i]) }
        val all = (0 until 7).map { d ->
            byDay[d] ?: PlanSession(
                id = "w${week}d$d", week = week, day = d, type = SessionType.REST, title = "Rest day",
                subtitle = "Recover · an easy walk or light mobility is great", minutes = 0, items = emptyList(),
            )
        }
        val note = when {
            p.goal == Goal.IRONMAN -> "$phase phase · ${programWeeks(p) - week} weeks to race day"
            week == 1 -> "Calibration week: pick weights that leave 2–3 reps in reserve (RPE 7–8) and log them."
            deload -> "Deload week: fewer sets, same technique. Let your body absorb the training."
            else -> "Beat last week: add a rep or a little weight when you reach the top of the range."
        }
        return PlanWeek(week, phase, note, all)
    }

    // ------------------------------------------------------------------ internals


    private fun goalTitle(g: Goal) = when (g) {
        Goal.FAT_LOSS -> "Fat-loss plan"
        Goal.MUSCLE -> "Muscle-building plan"
        Goal.FITNESS -> "Overall fitness plan"
        Goal.AEROBIC -> "Aerobic endurance plan"
        Goal.IRONMAN -> "Ironman plan"
        Goal.HYROX -> "HYROX plan"
    }

    private fun phase(p: Profile, week: Int): String {
        if (p.goal != Goal.IRONMAN) return if (p.goal != Goal.IRONMAN && week % 5 == 0) "Deload" else "Training"
        val len = programWeeks(p)
        val remaining = len - week
        return when {
            remaining <= 0 -> "Race week"
            remaining <= 2 -> "Taper"
            remaining <= 6 -> "Peak"
            remaining <= len / 2 -> "Build"
            else -> "Base"
        }
    }

    private fun jointName(id: String) = repo.bodyParts[id]?.name ?: id

    // ---------------- strength ----------------

    private data class Slot(val sub: String, val variant: Int = 0)

    private fun s(path: String, v: Int = 0) = Slot("strength__$path", v)

    private val focus: Map<String, Pair<String, List<Slot>>> = mapOf(
        "FULL_A" to ("Full body A" to listOf(s("quads__vastus_lateralis"), s("chest__mid_chest"), s("back__lats"), s("glutes__glute_max"),
            s("shoulders__side_delts"), s("core__rectus_abdominis"), s("hamstrings__hams_medial"), s("triceps__triceps_lateral"), s("calves__gastrocnemius"))),
        "FULL_B" to ("Full body B" to listOf(s("glutes__glute_max", 1), s("shoulders__front_delts"), s("back__upper_back"), s("quads__vastus_medialis"),
            s("chest__upper_chest"), s("core__obliques"), s("biceps__biceps_long"), s("shoulders__rear_delts"), s("calves__soleus"))),
        "FULL_C" to ("Full body C" to listOf(s("quads__vastus_lateralis", 1), s("back__upper_back", 1), s("chest__mid_chest", 1), s("glutes__glute_max", 2),
            s("triceps__triceps_long"), s("biceps__brachialis"), s("core__tva"), s("traps__lower_traps"), s("hips_adductors__adductors"))),
        "UPPER_A" to ("Upper body A" to listOf(s("chest__mid_chest"), s("back__lats"), s("shoulders__front_delts"), s("back__upper_back"),
            s("shoulders__side_delts"), s("biceps__biceps_long"), s("triceps__triceps_lateral"), s("shoulders__rear_delts"), s("forearms__grip"))),
        "UPPER_B" to ("Upper body B" to listOf(s("chest__upper_chest"), s("back__lats", 1), s("back__upper_back", 1), s("shoulders__side_delts", 1),
            s("chest__lower_chest"), s("biceps__biceps_short"), s("triceps__triceps_long"), s("traps__lower_traps"), s("biceps__brachialis"))),
        "LOWER_A" to ("Lower body A" to listOf(s("quads__vastus_lateralis"), s("glutes__glute_max", 1), s("quads__vastus_medialis"), s("hamstrings__hams_medial"),
            s("calves__gastrocnemius"), s("core__rectus_abdominis"), s("glutes__glute_med"), s("hips_adductors__adductors"))),
        "LOWER_B" to ("Lower body B" to listOf(s("glutes__glute_max"), s("quads__vastus_medialis", 1), s("hamstrings__hams_bf"), s("quads__rectus_femoris"),
            s("calves__soleus"), s("core__obliques"), s("hips_adductors__adductors"), s("back__lower_back"))),
        "PUSH" to ("Push" to listOf(s("chest__mid_chest"), s("chest__upper_chest"), s("shoulders__front_delts"), s("shoulders__side_delts"),
            s("triceps__triceps_lateral"), s("chest__lower_chest"), s("triceps__triceps_long"), s("shoulders__side_delts", 1), s("core__tva"))),
        "PULL" to ("Pull" to listOf(s("back__lats"), s("back__upper_back"), s("back__lats", 1), s("shoulders__rear_delts"),
            s("biceps__biceps_long"), s("biceps__brachialis"), s("traps__upper_traps"), s("forearms__grip"), s("traps__lower_traps"))),
        "LEGS" to ("Legs" to listOf(s("quads__vastus_lateralis"), s("glutes__glute_max", 1), s("quads__vastus_medialis"), s("hamstrings__hams_medial"),
            s("glutes__glute_max"), s("calves__gastrocnemius"), s("core__rectus_abdominis"), s("hips_adductors__adductors"), s("quads__rectus_femoris"))),
        "HYROX_STR" to ("HYROX strength" to listOf(s("quads__vastus_medialis"), s("glutes__glute_max", 1), s("chest__mid_chest"), s("back__upper_back"),
            s("forearms__grip"), s("quads__vastus_lateralis"), s("core__obliques"), s("shoulders__front_delts"))),
        "ENDURANCE_STR" to ("Strength for endurance" to listOf(s("quads__vastus_lateralis"), s("glutes__glute_max", 1), s("back__upper_back"),
            s("chest__mid_chest"), s("glutes__glute_med"), s("calves__soleus"), s("core__tva"), s("hamstrings__hams_medial"))),
    )

    private val upperFocus = setOf("UPPER_A", "UPPER_B", "PUSH", "PULL")
    private val lowerMuscles = setOf("quads", "rectus_femoris", "vastus_lateralis", "vastus_medialis", "glute_max", "glute_med",
        "hams_bf", "hams_medial", "adductors", "gastrocnemius", "soleus", "erectors")

    private fun allowedEquip(e: Equipment): Set<String>? = when (e) {
        Equipment.GYM -> null
        Equipment.DUMBBELLS -> setOf("dumbbell", "bodyweight", "band", "bench", "bar", "kettlebell", "ball", "roller", "plates")
        Equipment.BODYWEIGHT -> setOf("bodyweight", "bench", "roller")
    }

    private fun exerciseOk(e: Exercise, p: Profile): Boolean {
        val allowed = allowedEquip(p.equipment)
        if (allowed != null && !allowed.containsAll(e.equip)) return false
        if (p.level == Level.BEGINNER && e.level == "Advanced") return false
        return true
    }

    private fun loadsInjured(e: Exercise, p: Profile) = p.injuries.any { it in e.primary || it in e.secondary }

    private fun strengthItems(c: PlanCtx, focusKey: String): List<PlanItem> {
        val p = c.p
        val count = when {
            p.minutesPerSession <= 30 -> 4
            p.minutesPerSession <= 45 -> 5
            p.minutesPerSession <= 60 -> 6
            p.minutesPerSession <= 75 -> 7
            p.minutesPerSession <= 90 -> 8
            else -> 9
        }
        val used = mutableSetOf<String>()
        val items = mutableListOf<PlanItem>()
        for (slot in focus.getValue(focusKey).second) {
            if (items.size >= count) break
            val sub = repo.sub(slot.sub)?.third ?: continue
            val pool = sub.activities.filter { exerciseOk(it, p) && it.id !in used }
            if (pool.isEmpty()) continue
            val safe = pool.filterNot { loadsInjured(it, p) }
            val candidates = (if (safe.isNotEmpty()) safe else pool).sortedByDescending { it.compound && items.size < 3 }
            val pick = candidates[slot.variant % candidates.size]
            used += pick.id
            items += strengthItem(pick, p, c.deload, caution = safe.isEmpty())
        }
        // Fallback (mostly for home / bodyweight setups): top up from the same body region.
        if (items.size < count) {
            val region = when {
                focusKey in upperFocus -> UPPER_GROUPS + "core"
                focusKey.startsWith("LOWER") || focusKey == "LEGS" -> LOWER_GROUPS
                else -> UPPER_GROUPS + LOWER_GROUPS
            }
            val extra = repo.content.categories.first { it.id == "strength" }.groups
                .filter { it.id.removePrefix("strength__") in region }
                .flatMap { g -> g.targets.flatMap { it.activities } }
                .filter { exerciseOk(it, p) && it.id !in used && !loadsInjured(it, p) }
                .sortedByDescending { it.compound }
            for (e in extra) {
                if (items.size >= count) break
                used += e.id
                items += strengthItem(e, p, c.deload, caution = false)
            }
        }
        return items
    }

    private fun strengthItem(e: Exercise, p: Profile, deload: Boolean, caution: Boolean): PlanItem {
        val (sets0, lo, hi, rest) = scheme(p.goal, e.compound, p.level)
        val sets = if (deload) max(1, (sets0 * 0.6f).roundToInt()) else sets0
        val timed = Regex("""\d\s*(s|m)\b|hold|max""").containsMatchIn(e.prescription)
        val detail = if (timed) "$sets × " + e.prescription.substringAfter("× ").ifBlank { e.prescription } else "$sets × $lo–$hi"
        return PlanItem(
            exerciseId = e.id, name = e.name, detail = detail, restSec = rest, repsHigh = if (timed) 0 else hi,
            lowerBody = e.primary.any { it in lowerMuscles }, strength = true, caution = caution,
        )
    }

    private data class Scheme(val sets: Int, val lo: Int, val hi: Int, val rest: Int)

    private fun scheme(goal: Goal, compound: Boolean, level: Level): Scheme {
        val base = when (goal) {
            Goal.MUSCLE -> if (compound) Scheme(4, 6, 10, 120) else Scheme(3, 10, 15, 75)
            Goal.FAT_LOSS -> if (compound) Scheme(3, 8, 12, 75) else Scheme(3, 12, 15, 45)
            Goal.FITNESS -> if (compound) Scheme(3, 8, 12, 90) else Scheme(3, 10, 15, 60)
            Goal.AEROBIC, Goal.IRONMAN -> if (compound) Scheme(3, 5, 8, 120) else Scheme(2, 10, 12, 60)
            Goal.HYROX -> if (compound) Scheme(4, 8, 12, 90) else Scheme(3, 12, 15, 60)
        }
        return when (level) {
            Level.BEGINNER -> base.copy(sets = max(2, base.sets - 1))
            Level.INTERMEDIATE -> base
            Level.ADVANCED -> if (compound) base.copy(sets = min(5, base.sets + 1)) else base
        }
    }

    private fun strength(focusKey: String): SessionBuilder = { c, day ->
        val (title, _) = focus.getValue(focusKey)
        val upper = focusKey in upperFocus
        val lower = focusKey.startsWith("LOWER") || focusKey == "LEGS"
        val items = strengthItems(c, focusKey)
        PlanSession(
            id = "w${c.week}d$day", week = c.week, day = day, type = SessionType.STRENGTH, title = title,
            subtitle = "${items.size} exercises" + if (c.deload) " · deload" else "",
            minutes = c.p.minutesPerSession, items = items,
            warmupGroupId = when { upper -> "warmup__wu_upper"; lower -> "warmup__wu_lower"; else -> "warmup__wu_full" },
            cooldownGroupId = when { upper -> "cooldown__cd_upper"; lower -> "cooldown__cd_lower"; else -> "cooldown__cd_recovery" },
        )
    }

    // ---------------- cardio ----------------

    private fun cardioItem(id: String, minutes: Int?, zone: String?): PlanItem? {
        val e = repo.exercise(id)?.exercise ?: return null
        val detail = when {
            e.plan.isNotEmpty() -> e.prescription
            minutes != null -> "$minutes min" + (zone?.let { " · $it" } ?: "")
            else -> e.prescription
        }
        return PlanItem(exerciseId = e.id, name = e.name, detail = detail)
    }

    private fun zone2Id(p: Profile) = when {
        CardioAccess.RUN in p.cardio -> "cardio__zone2__zone_2_run_or_jog"
        CardioAccess.BIKE in p.cardio -> "cardio__zone2__zone_2_cycling"
        CardioAccess.GYM_CARDIO in p.cardio -> "cardio__zone2__incline_treadmill_walk"
        else -> "cardio__recovery__easy_walk"
    }

    private fun intervalId(p: Profile) = when {
        CardioAccess.RUN in p.cardio && p.level == Level.BEGINNER -> "cardio__vo2max__30_30_intervals"
        CardioAccess.RUN in p.cardio || CardioAccess.GYM_CARDIO in p.cardio -> "cardio__vo2max__norwegian_4_4_intervals"
        CardioAccess.BIKE in p.cardio -> "race__bike__bike_vo2_intervals_5_4_min"
        else -> "cardio__fat_loss__bodyweight_conditioning_circuit"
    }

    private fun hiitId(p: Profile) = when {
        p.equipment == Equipment.BODYWEIGHT && CardioAccess.BIKE !in p.cardio && CardioAccess.GYM_CARDIO !in p.cardio ->
            "cardio__fat_loss__bodyweight_conditioning_circuit"
        else -> "cardio__fat_loss__sprint_intervals_hiit"
    }

    private val Z2 = "Zone 2 · 60–70% HRmax"

    private fun cardio(kind: String, minutesFactor: Float = 1f): SessionBuilder = { c, day ->
        val p = c.p
        val mins = (p.minutesPerSession * minutesFactor).roundToInt().coerceIn(20, 180)
        val (title, item) = when (kind) {
            "Z2" -> "Zone 2 cardio" to cardioItem(zone2Id(p), mins, Z2)
            "LONG" -> "Long easy session" to cardioItem(
                if (CardioAccess.RUN in p.cardio) "race__run__long_run" else zone2Id(p), mins, Z2)
            "INTERVALS" -> "Intervals" to cardioItem(intervalId(p), null, null)
            "TEMPO" -> "Tempo" to cardioItem(
                if (CardioAccess.RUN in p.cardio) "cardio__endurance__tempo_run" else "race__bike__sweet_spot_intervals_3_12_min", null, null)
            "HIIT" -> "HIIT" to cardioItem(hiitId(p), null, null)
            "RECOVERY" -> "Recovery cardio" to cardioItem(
                if (CardioAccess.BIKE in p.cardio) "cardio__recovery__easy_spin" else "cardio__recovery__easy_walk", 30, "Zone 1 · 50–60% HRmax")
            else -> "Cardio" to cardioItem(zone2Id(p), mins, Z2)
        }
        val items = listOfNotNull(item)
        PlanSession(
            id = "w${c.week}d$day", week = c.week, day = day, type = SessionType.CARDIO, title = title,
            subtitle = items.firstOrNull()?.name ?: "", minutes = if (kind in setOf("INTERVALS", "TEMPO", "HIIT")) 40 else if (kind == "RECOVERY") 30 else mins,
            items = items, warmupGroupId = "warmup__wu_run", cooldownGroupId = "cooldown__cd_run",
        )
    }

    private val mobility: SessionBuilder = { c, day ->
        PlanSession(
            id = "w${c.week}d$day", week = c.week, day = day, type = SessionType.MOBILITY, title = "Mobility & recovery",
            subtitle = "Daily 10-minute flow + focus joints", minutes = 20,
            items = listOfNotNull(repo.group("mobility__mob_daily")?.second?.let { g ->
                PlanItem(exerciseId = g.activities.first().id, name = "Daily 10-minute flow", detail = "Guided routine · ${g.activities.size} drills")
            }) + c.p.injuries.mapNotNull { j -> mobilityGroupFor(j)?.let { gid ->
                repo.group(gid)?.second?.let { g -> PlanItem(g.activities.first().id, "${g.name} mobility", "Guided routine · ${g.activities.size} drills") }
            } },
            note = "Open a routine and tap Start for the guided timer.",
        )
    }

    private fun mobilityGroupFor(joint: String) = when (joint) {
        "j_cervical" -> "mobility__mob_neck"
        "j_shoulder", "j_scapula" -> "mobility__mob_shoulders"
        "j_thoracic" -> "mobility__mob_thoracic"
        "j_wrist", "j_elbow" -> "mobility__mob_wrists"
        "j_lumbar" -> "mobility__mob_lumbar"
        "j_hip" -> "mobility__mob_hips"
        "j_knee" -> "mobility__mob_knees"
        "j_ankle" -> "mobility__mob_ankles"
        else -> null
    }

    // ---------------- goal weeks ----------------

    private fun muscleSplitName(days: Int, level: Level) = when (days) {
        2 -> "Full body ×2"
        3 -> if (level == Level.ADVANCED) "Push / Pull / Legs" else "Full body ×3"
        4 -> "Upper / Lower ×2"
        5 -> if (level == Level.BEGINNER) "Upper / Lower + Zone 2" else "Push / Pull / Legs + Upper / Lower"
        6 -> if (level == Level.BEGINNER) "Upper / Lower ×2 + Zone 2" else "Push / Pull / Legs ×2"
        else -> "Push / Pull / Legs ×2 + mobility"
    }

    private fun muscleWeek(days: Int, level: Level): List<SessionBuilder> = when (days) {
        2 -> listOf(strength("FULL_A"), strength("FULL_B"))
        3 -> if (level == Level.ADVANCED) listOf(strength("PUSH"), strength("PULL"), strength("LEGS"))
        else listOf(strength("FULL_A"), strength("FULL_B"), strength("FULL_C"))
        4 -> listOf(strength("UPPER_A"), strength("LOWER_A"), strength("UPPER_B"), strength("LOWER_B"))
        5 -> if (level == Level.BEGINNER) listOf(strength("UPPER_A"), strength("LOWER_A"), cardio("Z2", 0.6f), strength("UPPER_B"), strength("LOWER_B"))
        else listOf(strength("PUSH"), strength("PULL"), strength("LEGS"), strength("UPPER_A"), strength("LOWER_B"))
        6 -> if (level == Level.BEGINNER) listOf(strength("UPPER_A"), strength("LOWER_A"), cardio("Z2", 0.6f), strength("UPPER_B"), strength("LOWER_B"), cardio("Z2", 0.6f))
        else listOf(strength("PUSH"), strength("PULL"), strength("LEGS"), strength("PUSH"), strength("PULL"), strength("LEGS"))
        else -> listOf(strength("PUSH"), strength("PULL"), strength("LEGS"), strength("PUSH"), strength("PULL"), strength("LEGS"), mobility)
    }

    private fun strengthCountFatLoss(days: Int) = when (days) { 2 -> 2; 3 -> 2; 4 -> 3; 5 -> 3; else -> 4 }

    private fun fatLossWeek(days: Int, level: Level): List<SessionBuilder> {
        val sCount = strengthCountFatLoss(days)
        val focusKeys = when (sCount) { 2 -> listOf("FULL_A", "FULL_B"); 3 -> listOf("FULL_A", "FULL_B", "FULL_C"); else -> listOf("UPPER_A", "LOWER_A", "UPPER_B", "LOWER_B") }
        val cardioCount = days - sCount - if (days == 7) 1 else 0
        val hiit = when (level) { Level.BEGINNER -> 0; Level.INTERMEDIATE -> min(1, cardioCount); Level.ADVANCED -> min(2, max(0, cardioCount - 1)) }
        val cardios = List(cardioCount) { i -> if (i < hiit) cardio("HIIT") else cardio("Z2") }
        val out = mutableListOf<SessionBuilder>()
        val s = focusKeys.map { strength(it) }.toMutableList()
        val cq = cardios.toMutableList()
        while (s.isNotEmpty() || cq.isNotEmpty()) {
            if (s.isNotEmpty()) out += s.removeAt(0)
            if (cq.isNotEmpty()) out += cq.removeAt(0)
        }
        if (days == 7) out += mobility
        return out
    }

    private fun fitnessWeek(days: Int): List<SessionBuilder> = when (days) {
        2 -> listOf(strength("FULL_A"), strength("FULL_B"))
        3 -> listOf(strength("FULL_A"), cardio("Z2"), strength("FULL_B"))
        4 -> listOf(strength("FULL_A"), cardio("Z2"), strength("FULL_B"), cardio("INTERVALS"))
        5 -> listOf(strength("FULL_A"), cardio("Z2"), strength("FULL_B"), cardio("INTERVALS"), strength("FULL_C"))
        6 -> listOf(strength("FULL_A"), cardio("Z2"), strength("FULL_B"), cardio("INTERVALS"), strength("FULL_C"), mobility)
        else -> listOf(strength("FULL_A"), cardio("Z2"), strength("FULL_B"), cardio("INTERVALS"), strength("FULL_C"), cardio("Z2"), mobility)
    }

    private fun aerobicWeek(days: Int, level: Level): List<SessionBuilder> {
        val hard = if (level == Level.BEGINNER) cardio("TEMPO") else cardio("INTERVALS")
        return when (days) {
            2 -> listOf(cardio("Z2"), hard)
            3 -> listOf(cardio("Z2"), hard, cardio("LONG", 1.5f))
            4 -> listOf(cardio("Z2"), strength("ENDURANCE_STR"), hard, cardio("LONG", 1.5f))
            5 -> listOf(cardio("Z2"), strength("ENDURANCE_STR"), hard, cardio("RECOVERY"), cardio("LONG", 1.5f))
            6 -> listOf(cardio("Z2"), strength("ENDURANCE_STR"), hard, cardio("Z2"), strength("ENDURANCE_STR"), cardio("LONG", 1.5f))
            else -> listOf(cardio("Z2"), strength("ENDURANCE_STR"), hard, cardio("Z2"), strength("ENDURANCE_STR"), cardio("LONG", 1.5f), mobility)
        }
    }

    private fun race(title: String, subtitle: String, id: String, minutes: Int?, zone: String?, type: SessionType = SessionType.ENDURANCE,
                     note: String? = null): SessionBuilder = { c, day ->
        val mins = minutes ?: 45
        val items = listOfNotNull(cardioItem(id, minutes, zone))
        PlanSession(
            id = "w${c.week}d$day", week = c.week, day = day, type = type, title = title, subtitle = subtitle,
            minutes = mins, items = items, warmupGroupId = "warmup__wu_run", cooldownGroupId = "cooldown__cd_run", note = note,
        )
    }

    private fun ironmanWeek(days: Int, phase: String): List<SessionBuilder> {
        // durations are scaled inside each builder from the profile; built lazily so they see the profile
        fun mult(c: PlanCtx): Float {
            val base = when (c.phase) { "Base" -> 1f; "Build" -> 1.15f; "Peak" -> 1.3f; "Taper" -> 0.6f; "Race week" -> 0.4f; else -> 1f }
            return if ((c.phase == "Base" || c.phase == "Build") && c.week % 4 == 0) base * 0.7f else base
        }
        fun cap(c: PlanCtx, beg: Int, int: Int, adv: Int) = when (c.p.level) { Level.BEGINNER -> beg; Level.INTERMEDIATE -> int; Level.ADVANCED -> adv }
        val build = phase == "Build" || phase == "Peak"
        val swim: SessionBuilder = { c, d ->
            val m = min((c.p.minutesPerSession * mult(c)).roundToInt(), 75)
            val id = if (build && c.week % 2 == 0) "race__swim__threshold_swim_10_2_min" else if (c.week % 2 == 0) "race__swim__endurance_swim" else "race__swim__technique_swim"
            race("Swim", "Technique & endurance", id, m, Z2)(c, d)
        }
        val bike: SessionBuilder = { c, d ->
            val id = if (build) "race__bike__sweet_spot_intervals_3_12_min" else "race__bike__endurance_ride"
            race("Bike", if (build) "Sweet-spot intervals" else "Endurance ride", id, (c.p.minutesPerSession * mult(c)).roundToInt(), Z2)(c, d)
        }
        val run: SessionBuilder = { c, d ->
            val id = if (build) "race__run__run_intervals_6_3_min" else "race__run__easy_run"
            race("Run", if (build) "Intervals" else "Easy run", id, (c.p.minutesPerSession * mult(c)).roundToInt(), Z2)(c, d)
        }
        val longRide: SessionBuilder = { c, d ->
            val m = min((c.p.minutesPerSession * 2 * mult(c)).roundToInt(), cap(c, 180, 240, 300))
            if (build && c.week % 2 == 1) race("Brick", "Long ride + run off the bike", "race__brick__bike_run_brick", m + 15, "Zone 2",
                note = "Ride $m min in Zone 2, then run 15 min straight after.")(c, d)
            else race("Long ride", "Zone 2 endurance", "race__bike__endurance_ride", m, Z2)(c, d)
        }
        val longRun: SessionBuilder = { c, d ->
            val m = min((c.p.minutesPerSession * 1.3f * mult(c)).roundToInt(), cap(c, 90, 120, 150))
            race("Long run", "Zone 2", "race__run__long_run", m, Z2)(c, d)
        }
        return when (days) {
            2 -> listOf(bike, run)
            3 -> listOf(swim, longRide, run)
            4 -> listOf(swim, bike, run, longRide)
            5 -> listOf(swim, bike, run, swim, longRide)
            6 -> listOf(swim, bike, run, swim, longRide, longRun)
            else -> listOf(swim, bike, run, strength("ENDURANCE_STR"), swim, longRide, longRun)
        }
    }

    private fun hyroxWeek(days: Int, week: Int, level: Level): List<SessionBuilder> {
        val runIntervals = race("Run intervals", "1 km repeats at race pace", "race__hyrox_workouts__hyrox_run_intervals", null, null, SessionType.HYROX)
        val stations: SessionBuilder = { c, d ->
            val ids = listOf("skierg_1_000_m", "sled_push_50_m", "sled_pull_50_m", "burpee_broad_jumps_80_m",
                "hyrox_row_1_000_m", "farmers_carry_200_m", "sandbag_lunges_100_m", "wall_balls_100_reps")
                .map { "race__hyrox_stations__$it" }
            val half = if (c.week % 2 == 1) ids.take(4) else ids.drop(4)
            val items = half.mapNotNull { id -> repo.exercise(id)?.exercise?.let { e ->
                PlanItem(e.id, e.name, e.prescription.substringAfter("Train: ").ifBlank { e.prescription })
            } }
            PlanSession("w${c.week}d$d", c.week, d, SessionType.HYROX, "Station skills", "4 stations · technique + volume",
                c.p.minutesPerSession, items, "warmup__wu_full", "cooldown__cd_recovery",
                note = "Move steadily between stations. Note your weakest one.")
        }
        val compromised = race("Compromised running", "Run 1 km straight into a station", "race__hyrox_workouts__compromised_running", null, null, SessionType.HYROX)
        val sim: SessionBuilder = { c, d ->
            val full = c.week % 4 == 0 && c.p.level != Level.BEGINNER && c.week >= 4
            val id = if (full) "race__hyrox_workouts__full_hyrox_simulation" else if (c.week >= 3) "race__hyrox_workouts__half_hyrox_simulation"
            else "race__hyrox_workouts__station_circuit"
            race(if (full) "Full simulation" else "Race simulation", "Race order, timed", id, if (full) 90 else 50, null, SessionType.HYROX)(c, d)
        }
        val easy = cardio("Z2")
        return when (days) {
            2 -> listOf(runIntervals, compromised)
            3 -> listOf(runIntervals, stations, compromised)
            4 -> listOf(runIntervals, strength("HYROX_STR"), stations, compromised)
            5 -> listOf(runIntervals, strength("HYROX_STR"), easy, stations, compromised)
            6 -> listOf(runIntervals, strength("HYROX_STR"), easy, stations, compromised, sim)
            else -> listOf(runIntervals, strength("HYROX_STR"), easy, stations, compromised, sim, mobility)
        }
    }

    companion object {
        private val UPPER_GROUPS = setOf("chest", "back", "shoulders", "biceps", "triceps", "traps", "forearms")
        private val LOWER_GROUPS = setOf("quads", "glutes", "hamstrings", "calves", "hips_adductors", "core")

        /** Which days of each 7-day block get sessions (0 = the start date's weekday), spreading rest days out. */
        val DAY_SLOTS = mapOf(
            2 to listOf(0, 3), 3 to listOf(0, 2, 4), 4 to listOf(0, 1, 3, 4),
            5 to listOf(0, 1, 2, 4, 5), 6 to listOf(0, 1, 2, 3, 4, 5), 7 to listOf(0, 1, 2, 3, 4, 5, 6),
        )
    }
}
