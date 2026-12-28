package com.fitatlas.app.ui.three

import com.fitatlas.app.data.ContentRepository
import com.fitatlas.app.data.three.ThreeDIndex
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Filter3DTest {
    private fun root(rel: String) = listOf("src/main/$rel", "app/src/main/$rel").map(::File).first { it.exists() }
    private val content = ContentRepository(root("assets/fitness_content.json").readText())
    private val index = root("assets/3d").let { ThreeDIndex.parse(File(it, "fitatlas_map.json").readText(), File(it, "catalog.json").readText()) }
    private val names = content.bodyParts.mapValues { it.value.name }
    private val with3d = content.allExercises.filter { index.has(it.exercise.id) }

    @Test fun noFiltersReturnsEverything() {
        assertEquals(with3d.size, filter3d(with3d, index, "", null, null, null, names).size)
    }

    @Test fun muscleFilterOnlyKeepsClipsWorkingThatMuscle() {
        val r = filter3d(with3d, index, "", null, "Biceps", null, names)
        assertTrue(r.isNotEmpty())
        r.forEach { ref -> assertTrue(index.clipFor(ref.exercise.id)!!.muscles.any { it.name == "Biceps" }) }
    }

    @Test fun equipmentAndCategoryFiltersCombine() {
        val r = filter3d(with3d, index, "", "strength", null, "dumbbell", names)
        assertTrue(r.isNotEmpty())
        r.forEach { assertTrue(it.category.id == "strength" && "dumbbell" in it.exercise.equip) }
    }

    @Test fun searchMatchesNameAndMuscle() {
        assertTrue(filter3d(with3d, index, "bench press", null, null, null, names).any { it.exercise.name.contains("bench press", true) })
        assertTrue(filter3d(with3d, index, "hamstrings", null, null, null, names).isNotEmpty())
        assertTrue(filter3d(with3d, index, "zzzz-not-there", null, null, null, names).isEmpty())
    }
}
