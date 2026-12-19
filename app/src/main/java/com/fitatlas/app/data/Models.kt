package com.fitatlas.app.data

import kotlinx.serialization.Serializable

@Serializable
data class Content(
    val version: Int = 1,
    val bodyParts: List<BodyPart>,
    val categories: List<Category>,
)

/** A muscle, joint or body system that an exercise targets. type = MUSCLE | JOINT | SYSTEM */
@Serializable
data class BodyPart(val id: String, val name: String, val type: String)

@Serializable
data class Category(
    val id: String,
    val name: String,
    val tagline: String,
    val icon: String,
    val groups: List<Group>,
)

/** A muscle group (Biceps), a cardio goal (VO2 max), a joint (Hips) or a routine (Lower body warm-up). */
@Serializable
data class Group(
    val id: String,
    val name: String,
    val summary: String,
    val routine: Boolean = false,
    val targets: List<SubGroup> = emptyList(),
    val activities: List<Exercise> = emptyList(),
)

/** Sub-muscle, e.g. Biceps long head. */
@Serializable
data class SubGroup(
    val id: String,
    val name: String,
    val summary: String,
    val activities: List<Exercise>,
)

@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val equipment: String,
    val level: String,
    val prescription: String,
    val steps: List<String> = emptyList(),
    val cues: List<String> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val primary: List<String> = emptyList(),
    val secondary: List<String> = emptyList(),
    val seconds: Int? = null,
    val plan: List<PlanStep> = emptyList(),
    /** Animation pattern id (see ui/anim/AnimationPatterns). */
    val anim: String = "breathing",
    /** Equipment tags: barbell, dumbbell, kettlebell, cable, machine, band, bar, bench, bodyweight, gym, pool, bike… */
    val equip: List<String> = emptyList(),
    /** Multi-joint lift (used to order plan sessions and pick rep ranges). */
    val compound: Boolean = false,
)

@Serializable
data class PlanStep(val label: String, val seconds: Int, val zone: String = "")

/** An exercise together with where it lives in the content tree. */
data class ExerciseRef(
    val exercise: Exercise,
    val category: Category,
    val group: Group,
    val sub: SubGroup?,
) {
    val path: String get() = listOfNotNull(category.name, group.name, sub?.name).joinToString(" · ")
}
