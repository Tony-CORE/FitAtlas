package com.fitatlas.app.data

import android.content.Context
import kotlinx.serialization.json.Json

/**
 * Read-only workout library. Loaded once from the bundled assets/fitness_content.json,
 * so it works fully offline. Edit that JSON file to add or change content.
 */
class ContentRepository(jsonText: String) {

    /** Production constructor: reads the bundled asset. */
    constructor(context: Context) : this(context.assets.open("fitness_content.json").bufferedReader().use { it.readText() })

    val content: Content = Json { ignoreUnknownKeys = true }.decodeFromString(Content.serializer(), jsonText)

    val bodyParts: Map<String, BodyPart> = content.bodyParts.associateBy { it.id }

    val allExercises: List<ExerciseRef> = buildList<ExerciseRef> {
        content.categories.forEach { c ->
            c.groups.forEach { g ->
                g.targets.forEach { s -> s.activities.forEach { add(ExerciseRef(it, c, g, s)) } }
                g.activities.forEach { add(ExerciseRef(it, c, g, null)) }
            }
        }
    }

    private val exerciseIndex = allExercises.associateBy { it.exercise.id }
    private val groupIndex: Map<String, Pair<Category, Group>> = buildMap<String, Pair<Category, Group>> {
        content.categories.forEach { c -> c.groups.forEach { g -> put(g.id, c to g) } }
    }
    private val subIndex: Map<String, Triple<Category, Group, SubGroup>> = buildMap<String, Triple<Category, Group, SubGroup>> {
        content.categories.forEach { c ->
            c.groups.forEach { g -> g.targets.forEach { s -> put(s.id, Triple(c, g, s)) } }
        }
    }

    fun category(id: String): Category? = content.categories.firstOrNull { it.id == id }
    fun group(id: String): Pair<Category, Group>? = groupIndex[id]
    fun sub(id: String): Triple<Category, Group, SubGroup>? = subIndex[id]
    fun exercise(id: String): ExerciseRef? = exerciseIndex[id]

    fun exerciseCount(group: Group): Int =
        group.activities.size + group.targets.sumOf { it.activities.size }

    fun routineSeconds(group: Group): Int = group.activities.sumOf { it.seconds ?: DEFAULT_DRILL_SECONDS }

    /** Reverse lookup: everything that works a given muscle or joint. */
    fun exercisesFor(bodyPartId: String): Pair<List<ExerciseRef>, List<ExerciseRef>> {
        val primary = allExercises.filter { bodyPartId in it.exercise.primary }
        val secondary = allExercises.filter { bodyPartId in it.exercise.secondary && bodyPartId !in it.exercise.primary }
        return primary to secondary
    }

    fun search(query: String): List<ExerciseRef> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return allExercises.map { ref ->
            val e = ref.exercise
            val targetNames = (e.primary + e.secondary).mapNotNull { bodyParts[it]?.name?.lowercase() }
            val score = when {
                e.name.lowercase().startsWith(q) -> 4
                e.name.lowercase().contains(q) -> 3
                ref.sub?.name?.lowercase()?.contains(q) == true || ref.group.name.lowercase().contains(q) -> 2
                targetNames.any { it.contains(q) } || e.equipment.lowercase().contains(q) -> 1
                else -> 0
            }
            ref to score
        }.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }
    }

    companion object {
        const val DEFAULT_DRILL_SECONDS = 45
    }
}
