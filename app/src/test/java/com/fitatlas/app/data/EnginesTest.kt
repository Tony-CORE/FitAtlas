package com.fitatlas.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * Plain JVM tests for the content file, plan engine and nutrition engine.
 * Run with: .\gradlew.bat test   (results: app\build\reports\tests\testDebugUnitTest\index.html)
 */
class EnginesTest {

    companion object {
        lateinit var repo: ContentRepository
        lateinit var engine: PlanEngine

        @BeforeClass @JvmStatic
        fun load() {
            val f = listOf("src/main/assets/fitness_content.json", "app/src/main/assets/fitness_content.json").map(::File).first { it.exists() }
            repo = ContentRepository(f.readText())
            engine = PlanEngine(repo)
        }

        val ANIMS = setOf("squat", "squat_hold", "hinge", "hinge_stretch", "lunge", "lunge_stretch", "quad_stretch", "bench_press", "push_up",
            "dip", "pullup", "hang", "leg_raise", "pulldown", "row", "erg", "skierg", "sled_push", "press_overhead", "lateral_raise",
            "front_raise", "rear_delt", "rotation", "curl", "pushdown", "overhead_ext", "fly", "shrug", "carry", "calf_raise", "plank",
            "bridge", "leg_curl", "leg_extension", "abduction", "leg_swing", "crunch", "dead_bug", "bird_dog", "cat_cow", "child_pose",
            "floor_stretch", "twist", "arm_stretch", "neck", "arm_circle", "breathing", "run", "walk", "bike", "swim", "jump",
            "jumping_jack", "wall_ball")
    }

    @Test fun contentIsConsistent() {
        val ids = repo.allExercises.map { it.exercise.id }
        assertEquals("exercise ids must be unique", ids.size, ids.toSet().size)
        assertTrue(ids.size >= 260)
        repo.allExercises.forEach { ref ->
            val e = ref.exercise
            assertTrue("${e.id} has no primary target", e.primary.isNotEmpty())
            (e.primary + e.secondary).forEach { assertNotNull("${e.id}: unknown body part $it", repo.bodyParts[it]) }
            assertTrue("${e.id}: unknown animation ${e.anim}", e.anim in ANIMS)
            assertTrue("${e.id}: no equipment tags", e.equip.isNotEmpty())
            e.plan.forEach { assertTrue("${e.id}: bad plan step", it.seconds > 0) }
        }
    }

    @Test fun everyPlanCombinationIsValid() {
        var checked = 0
        for (goal in Goal.entries) for (days in 2..7) for (level in Level.entries) for (eq in Equipment.entries)
        for (mins in listOf(30, 60, 120)) for (cardio in listOf(setOf(CardioAccess.RUN), setOf(CardioAccess.BIKE, CardioAccess.POOL), emptySet()))
        for (inj in listOf(emptySet(), setOf("j_knee", "j_shoulder", "j_lumbar"))) {
            val p = Profile(onboarded = true, goal = goal, daysPerWeek = days, level = level, equipment = eq, minutesPerSession = mins,
                cardio = cardio, injuries = inj, raceWeeks = 20)
            val total = engine.programWeeks(p)
            for (w in listOf(1, 2, 5, total)) {
                val week = engine.week(p, w)
                assertEquals(7, week.days.size)
                val active = week.days.filter { it.type != SessionType.REST }
                assertEquals("$goal $days days w$w", days, active.size)
                active.forEach { s ->
                    assertTrue("$goal ${s.title} is empty", s.items.isNotEmpty())
                    if (s.type == SessionType.STRENGTH) assertTrue("$goal $eq ${s.title} too short",
                        s.items.size >= 4 || mins <= 30 || (eq == Equipment.BODYWEIGHT && inj.isNotEmpty() && s.items.size >= 3))
                    s.items.forEach { assertNotNull("bad exercise ${it.exerciseId}", repo.exercise(it.exerciseId)) }
                    listOfNotNull(s.warmupGroupId, s.cooldownGroupId).forEach { assertNotNull("bad routine $it", repo.group(it)) }
                }
            }
            checked++
        }
        assertTrue(checked > 5000)
    }

    @Test fun injuredJointsAreAvoidedWhenPossible() {
        val p = Profile(onboarded = true, goal = Goal.MUSCLE, daysPerWeek = 4, level = Level.INTERMEDIATE, injuries = setOf("j_shoulder"))
        val items = (1..7).flatMap { engine.week(p, 2).days[it - 1].items }
        val flagged = items.filter { it.caution }
        val unflaggedLoading = items.filter { !it.caution }.filter { "j_shoulder" in repo.exercise(it.exerciseId)!!.exercise.let { e -> e.primary + e.secondary } }
        assertTrue("shoulder-loading exercises must be flagged", unflaggedLoading.isEmpty())
        assertTrue(flagged.size < items.size)
    }

    @Test fun currentWeekAndDates() {
        val start = Profile.mondayOf(LocalDate.of(2026, 12, 19))
        assertEquals(LocalDate.of(2026, 12, 14), start)
        val p = Profile(onboarded = true, planStartEpochDay = start.toEpochDay())
        assertEquals(1, engine.currentWeek(p, LocalDate.of(2026, 12, 20)))
        assertEquals(2, engine.currentWeek(p, LocalDate.of(2026, 12, 21)))
        assertEquals(1, engine.currentWeek(p, LocalDate.of(2027, 3, 8)))   // 12-week program wraps
        val ironman = p.copy(goal = Goal.IRONMAN, raceWeeks = 10)
        assertEquals(10, engine.currentWeek(ironman, LocalDate.of(2028, 1, 1)))   // never beyond race week
        assertEquals(LocalDate.of(2026, 12, 23), engine.dateOf(p, 2, 2))

        // Day 1 is whatever date the user picks — here a Saturday
        val sat = Profile(onboarded = true, planStartEpochDay = LocalDate.of(2026, 12, 19).toEpochDay())
        assertEquals(0, engine.todayIndex(sat, LocalDate.of(2026, 12, 19)))
        assertEquals(6, engine.todayIndex(sat, LocalDate.of(2026, 12, 25)))
        assertEquals(0, engine.todayIndex(sat, LocalDate.of(2026, 12, 26)))
        assertEquals(-1, engine.todayIndex(sat, LocalDate.of(2026, 12, 18)))
        assertEquals(3, engine.daysUntilStart(sat, LocalDate.of(2026, 12, 16)))
        assertEquals(1, engine.currentWeek(sat, LocalDate.of(2026, 12, 16)))
        assertEquals(1, engine.dayNumber(sat, 1, 0))
        assertEquals(LocalDate.of(2026, 12, 19), engine.dateOf(sat, 1, 0))
        assertEquals(SessionType.STRENGTH, engine.week(sat.copy(goal = Goal.MUSCLE), 1).days[0].type)   // Day 1 is a workout
    }

    @Test fun nutritionTargetsAreSafeAndConsistent() {
        for (goal in Goal.entries) for (g in Gender.entries) for (w in listOf(45f, 70f, 120f)) for (age in listOf(16, 30, 65)) for (diet in Diet.entries) {
            val p = Profile(onboarded = true, goal = goal, gender = g, weightKg = w, heightCm = 170, age = age, diet = diet)
            val t = NutritionEngine.targets(p, 240)
            val floor = if (g == Gender.MALE) 1500 else 1200
            assertTrue("$goal $g $w kcal ${t.kcal} below floor", t.kcal >= floor)
            assertTrue(t.proteinG in 40..300 && t.fatG > 0 && t.carbsG >= 50)
            val macroKcal = t.proteinG * 4 + t.carbsG * 4 + t.fatG * 9
            assertTrue("macros should add up to ~kcal", kotlin.math.abs(macroKcal - t.kcal) < t.kcal * 0.1 + 60)
            assertEquals(14, NutritionEngine.micros(p, t).size)
            for (v in 0..1) {
                val day = NutritionEngine.sampleDay(p, t, v)
                assertEquals(4, day.meals.size)
                assertTrue("meal day far from target", day.kcal in t.kcal * 0.6f..t.kcal * 1.6f)
            }
        }
    }

    @Test fun mifflinStJeorMatchesReference() {
        // 30-year-old male, 80 kg, 180 cm: 10*80 + 6.25*180 - 5*30 + 5 = 1780
        val p = Profile(gender = Gender.MALE, weightKg = 80f, heightCm = 180, age = 30)
        assertEquals(1780.0, NutritionEngine.bmr(p), 0.01)
        assertEquals(1614.0, NutritionEngine.bmr(p.copy(gender = Gender.FEMALE)), 0.01)
    }
}
