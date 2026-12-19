package com.fitatlas.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class ThemeMode { SYSTEM, DARK, LIGHT }

enum class Goal(val label: String, val blurb: String) {
    FAT_LOSS("Fat loss", "Lose fat while keeping muscle"),
    MUSCLE("Build muscle", "Hypertrophy-focused strength training"),
    FITNESS("Overall fitness", "Strength, cardio and mobility in balance"),
    AEROBIC("Aerobic endurance", "Build your engine with 80/20 training"),
    IRONMAN("Ironman / triathlon", "Swim, bike, run — periodised to race day"),
    HYROX("HYROX", "Running + 8 functional stations"),
}

enum class Gender(val label: String) { MALE("Male"), FEMALE("Female") }

enum class Level(val label: String, val blurb: String) {
    BEGINNER("Beginner", "New, or back after a long break"),
    INTERMEDIATE("Intermediate", "Training consistently for 6+ months"),
    ADVANCED("Advanced", "Several years of structured training"),
}

enum class Equipment(val label: String, val blurb: String) {
    GYM("Full gym", "Barbells, machines, cables, cardio machines"),
    DUMBBELLS("Home with dumbbells", "Dumbbells, bench, bands, pull-up bar"),
    BODYWEIGHT("Bodyweight only", "No equipment — floor, chair, towel"),
}

enum class CardioAccess(val label: String) { RUN("Running"), BIKE("Bike / trainer"), POOL("Pool"), GYM_CARDIO("Treadmill / rower") }

enum class Diet(val label: String) { VEG("Vegetarian"), EGG("Eggetarian"), NON_VEG("Non-vegetarian"), VEGAN("Vegan") }

data class Profile(
    val age: Int = 30,
    val maxHrOverride: Int? = null,
    val theme: ThemeMode = ThemeMode.DARK,
    // v2 — plan & nutrition
    val onboarded: Boolean = false,
    val gender: Gender = Gender.MALE,
    val heightCm: Int = 170,
    val weightKg: Float = 70f,
    val targetWeightKg: Float? = null,
    val goal: Goal = Goal.FITNESS,
    val level: Level = Level.BEGINNER,
    val daysPerWeek: Int = 4,
    val minutesPerSession: Int = 60,
    val equipment: Equipment = Equipment.GYM,
    val cardio: Set<CardioAccess> = setOf(CardioAccess.RUN),
    val diet: Diet = Diet.NON_VEG,
    val injuries: Set<String> = emptySet(),
    val raceWeeks: Int = 20,
    /** Day 1 of the plan, chosen in the wizard. */
    val planStartEpochDay: Long = LocalDate.now().toEpochDay(),
) {
    /** Tanaka formula (208 − 0.7 × age) unless you've measured your own max. */
    val estimatedMaxHr: Int get() = (208 - 0.7 * age).roundToInt()
    val maxHr: Int get() = maxHrOverride ?: estimatedMaxHr
    fun bpm(percent: Int): Int = (maxHr * percent / 100.0).roundToInt()
    val bmi: Float get() = weightKg / ((heightCm / 100f) * (heightCm / 100f))

    companion object {
        fun mondayOf(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
}

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)
    private val _profile = MutableStateFlow(read())
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    private inline fun <reified E : Enum<E>> enumOf(key: String, default: E): E =
        runCatching { enumValueOf<E>(prefs.getString(key, default.name)!!) }.getOrDefault(default)

    private fun read(): Profile {
        val d = Profile()
        return Profile(
            age = prefs.getInt("age", d.age),
            maxHrOverride = prefs.getInt("maxHr", 0).takeIf { it > 0 },
            theme = enumOf("theme", ThemeMode.DARK),
            onboarded = prefs.getBoolean("onboarded", false),
            gender = enumOf("gender", d.gender),
            heightCm = prefs.getInt("heightCm", d.heightCm),
            weightKg = prefs.getFloat("weightKg", d.weightKg),
            targetWeightKg = prefs.getFloat("targetWeightKg", 0f).takeIf { it > 0f },
            goal = enumOf("goal", d.goal),
            level = enumOf("level", d.level),
            daysPerWeek = prefs.getInt("days", d.daysPerWeek),
            minutesPerSession = prefs.getInt("minutes", d.minutesPerSession),
            equipment = enumOf("equipment", d.equipment),
            cardio = prefs.getString("cardio", null)?.split(',')?.filter { it.isNotBlank() }
                ?.mapNotNull { n -> runCatching { CardioAccess.valueOf(n) }.getOrNull() }?.toSet() ?: d.cardio,
            diet = enumOf("diet", d.diet),
            injuries = prefs.getString("injuries", "")!!.split(',').filter { it.isNotBlank() }.toSet(),
            raceWeeks = prefs.getInt("raceWeeks", d.raceWeeks),
            planStartEpochDay = prefs.getLong("planStart", d.planStartEpochDay),
        )
    }

    fun update(p: Profile) {
        prefs.edit()
            .putInt("age", p.age)
            .putInt("maxHr", p.maxHrOverride ?: 0)
            .putString("theme", p.theme.name)
            .putBoolean("onboarded", p.onboarded)
            .putString("gender", p.gender.name)
            .putInt("heightCm", p.heightCm)
            .putFloat("weightKg", p.weightKg)
            .putFloat("targetWeightKg", p.targetWeightKg ?: 0f)
            .putString("goal", p.goal.name)
            .putString("level", p.level.name)
            .putInt("days", p.daysPerWeek)
            .putInt("minutes", p.minutesPerSession)
            .putString("equipment", p.equipment.name)
            .putString("cardio", p.cardio.joinToString(",") { it.name })
            .putString("diet", p.diet.name)
            .putString("injuries", p.injuries.joinToString(","))
            .putInt("raceWeeks", p.raceWeeks)
            .putLong("planStart", p.planStartEpochDay)
            .apply()
        _profile.value = p
    }
}
