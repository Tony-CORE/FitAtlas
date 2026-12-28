package com.fitatlas.app.data.three

import android.app.ActivityManager
import android.content.Context
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import java.io.IOException

/**
 * Access to the bundled 3D exercise library (assets/3d). Everything is read lazily and off the main thread
 * by the caller ([load] is blocking). Nothing is downloaded: the app stays offline and has no INTERNET permission.
 */
class ThreeDRepository(private val context: Context) {

    /** The player draws with OpenGL ES 3.0. Older GPUs keep the FitAtlas animations. */
    val deviceSupported: Boolean by lazy {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        (am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0) >= 0x30000
    }

    /** Shared asset reader with a bounded cache for rigs, equipment and skins (clips are read per load). */
    val library: ExerciseLibrary by lazy { ExerciseLibrary.cached(context.assets, FOLDER) }

    /** Blocking: reads the map and catalogue (a few kB). Returns an empty index if the 3D assets are missing. */
    fun load(): ThreeDIndex = try {
        val map = context.assets.open("$FOLDER/fitatlas_map.json").use { it.readBytes().decodeToString() }
        val catalog = context.assets.open("$FOLDER/catalog.json").use { it.readBytes().decodeToString() }
        ThreeDIndex.parse(map, catalog)
    } catch (e: IOException) {
        ThreeDIndex.EMPTY
    } catch (e: IllegalArgumentException) { // malformed JSON
        ThreeDIndex.EMPTY
    }

    /** Licence texts shipped with the 3D assets, for the open-source licences screen. */
    fun licenceText(path: String): String? = try {
        context.assets.open("$FOLDER/$path").use { it.readBytes().decodeToString() }
    } catch (e: IOException) {
        null
    }

    companion object {
        const val FOLDER = "3d"

        /** The player's own description of a clip, built from the catalogue entry. */
        fun playerExercise(c: ClipInfo) = Exercise(
            id = c.id, name = c.name, frames = c.frames, fps = c.fps,
            muscles = c.muscles.map { Exercise.Muscle(it.name, it.share) },
            mistakes = c.mistakes.map { Exercise.Mistake(it.id, it.region, it.label) },
        )
    }
}
