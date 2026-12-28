package com.fitatlas.app.data.three

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** `assets/3d/fitatlas_map.json`: which 3D clip shows which FitAtlas exercise (hand-reviewed, see tools/three_d/mapping.py). */
@Serializable
data class ThreeDMapFile(
    val source: String = "",
    val commit: String = "",
    val exercises: Map<String, ThreeDLink> = emptyMap(),
)

/** [match] is "exact" (same movement and equipment) or "variant" (same movement, one of the listed equipment options). */
@Serializable
data class ThreeDLink(val clip: String, val match: String)

/** One entry of `assets/3d/catalog.json`, the catalogue of the bundled 3D clips. */
@Serializable
data class ClipInfo(
    val id: String,
    val name: String,
    val muscles: List<ClipMuscle> = emptyList(),
    val mistakes: List<ClipMistake> = emptyList(),
    val frames: Int = 0,
    val fps: Int = 30,
)

@Serializable
data class ClipMuscle(val name: String, val share: Float)

@Serializable
data class ClipMistake(val id: String, val region: String, val label: String)

/**
 * What 3D content this build of FitAtlas has. Pure Kotlin so it can be unit-tested.
 * A FitAtlas exercise only gets 3D if it is in the reviewed map AND its clip is bundled — never by guessing from names.
 */
class ThreeDIndex(map: ThreeDMapFile, catalog: List<ClipInfo>) {
    val clips: Map<String, ClipInfo> = catalog.associateBy { it.id }
    val links: Map<String, ThreeDLink> = map.exercises.filterValues { it.clip in clips }

    fun has(exerciseId: String) = exerciseId in links
    fun link(exerciseId: String): ThreeDLink? = links[exerciseId]
    fun clipFor(exerciseId: String): ClipInfo? = links[exerciseId]?.let { clips[it.clip] }

    /** Bundled clips that no FitAtlas exercise uses (only in a build made with `sync_assets.py --all`). */
    val extraClips: List<ClipInfo> by lazy {
        val used = links.values.map { it.clip }.toSet()
        catalog.filter { it.id !in used }.sortedBy { it.name }
    }

    /** Muscle names used by the clips, most common first: the muscle filter of the 3D library. */
    val muscleNames: List<String> by lazy {
        catalog.flatMap { c -> c.muscles.map { it.name } }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(mapJson: String, catalogJson: String) = ThreeDIndex(
            json.decodeFromString(ThreeDMapFile.serializer(), mapJson),
            json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(ClipInfo.serializer()), catalogJson),
        )

        val EMPTY = ThreeDIndex(ThreeDMapFile(), emptyList())
    }
}
