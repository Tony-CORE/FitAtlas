// Vendored from the open-source 3D exercise library (MIT License, Copyright (c) 2026 Mustafa Cihat Aykaş),
// commit bb23e63. See THIRD_PARTY_NOTICES.md. FitAtlas changes are marked "FitAtlas:".
package app.talktofit.exerciseplayer

import org.json.JSONArray

enum class ExerciseSex { MALE, FEMALE }

/** One entry of `catalog.json`. */
data class Exercise(
    val id: String,
    val name: String,
    val frames: Int,
    val fps: Int,
    val muscles: List<Muscle>,
    val mistakes: List<Mistake>,
) {
    /** The hardest working muscle has a [share] of 1. */
    data class Muscle(val name: String, val share: Float)

    /** [id] is the form to show, for example "flare". [region] is the part of the body to look at. */
    data class Mistake(val id: String, val region: String, val label: String)

    internal companion object {
        fun list(json: String): List<Exercise> = JSONArray(json).objects().map { e ->
            Exercise(
                id = e.getString("id"),
                name = e.getString("name"),
                frames = e.getInt("frames"),
                fps = e.getInt("fps"),
                muscles = e.getJSONArray("muscles").objects()
                    .map { Muscle(it.getString("name"), it.getDouble("share").toFloat()) },
                mistakes = e.getJSONArray("mistakes").objects()
                    .map { Mistake(it.getString("id"), it.getString("region"), it.getString("label")) },
            )
        }
    }
}
