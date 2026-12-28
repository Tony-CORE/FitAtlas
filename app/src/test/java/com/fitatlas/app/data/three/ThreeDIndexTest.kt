package com.fitatlas.app.data.three

import com.fitatlas.app.data.ContentRepository
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the bundled 3D assets and the hand-reviewed exercise mapping against each other. */
class ThreeDIndexTest {

    private fun root(rel: String) = listOf("src/main/$rel", "app/src/main/$rel").map(::File).first { it.exists() }

    private val dir = root("assets/3d")
    private val index = ThreeDIndex.parse(File(dir, "fitatlas_map.json").readText(), File(dir, "catalog.json").readText())
    private val content = ContentRepository(root("assets/fitness_content.json").readText())

    @Test fun mappingIsNotEmptyAndEveryClipIsBundled() {
        val raw = Json.decodeFromString(ThreeDMapFile.serializer(), File(dir, "fitatlas_map.json").readText())
        assertTrue("expected a substantial mapping", raw.exercises.size >= 150)
        assertEquals("every mapped clip must be in the bundled catalogue", raw.exercises.size, index.links.size)
    }

    @Test fun everyMappedIdIsARealFitAtlasExercise() {
        index.links.keys.forEach { assertTrue("unknown FitAtlas id $it", content.exercise(it) != null) }
    }

    @Test fun matchKindsAreValid() {
        index.links.values.forEach { assertTrue(it.match, it.match == "exact" || it.match == "variant") }
    }

    @Test fun everyClipHasBothModelsTheirRigAndEquipment() {
        val catalogIds = index.clips.keys
        catalogIds.forEach { id ->
            for (sex in listOf("male", "female")) {
                val clip = File(dir, "clips/$id-$sex.bin")
                assertTrue("missing ${clip.path}", clip.isFile)
                val header = header(clip.readBytes())
                val rig = header["rig"]!!.jsonPrimitive.content
                assertTrue("missing rig $rig", File(dir, "rigs/$rig.bin").isFile && File(dir, "rigs/$rig.json").isFile)
                val names = listOfNotNull(
                    header["stationary"]?.jsonPrimitive?.contentOrNull, header["prop"]?.jsonPrimitive?.contentOrNull,
                ) + (header["pieces"] as? JsonArray).orEmpty().map { it.jsonArray[0].jsonPrimitive.content } +
                    (header["rigid"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }
                names.forEach { n ->
                    assertTrue("$id needs equipment $n", File(dir, "equipment/$n.bin").isFile && File(dir, "equipment/$n.json").isFile)
                }
            }
        }
        assertTrue(File(dir, "skins/male.jpg").isFile && File(dir, "skins/female.jpg").isFile)
    }

    @Test fun licencesShipWithTheAssets() {
        assertTrue(File(dir, "LICENSE.txt").readText().contains("Mustafa Cihat Aykaş"))
        val usesGym = File(dir, "equipment").list()!!.any { it.startsWith("gym-") }
        if (usesGym) assertTrue(File(dir, "equipment/gym3d-LICENSE.txt").readText().contains("devteamdrew"))
    }

    /** Guard against unrelated animations: a strength exercise's 3D clip must work one of its primary muscles. */
    @Test fun strengthClipsWorkTheExercisesPrimaryMuscles() {
        index.links.forEach { (id, link) ->
            val ref = content.exercise(id)!!
            val wanted = ref.exercise.primary.flatMap { MUSCLES[it].orEmpty() }.toSet()
            if (ref.category.id != "strength" || wanted.isEmpty()) return@forEach
            val worked = index.clips.getValue(link.clip).muscles.map { it.name }.toSet()
            assertTrue("$id -> ${link.clip}: clip works $worked, exercise targets ${ref.exercise.primary}", (wanted intersect worked).isNotEmpty())
        }
    }

    @Test fun unknownOrUnbundledExercisesHaveNoModel() {
        val withoutClip = ThreeDIndex(
            ThreeDMapFile(exercises = mapOf("a" to ThreeDLink("missing-clip", "exact"), "b" to ThreeDLink("c1", "exact"))),
            listOf(ClipInfo("c1", "Clip one")),
        )
        assertFalse(withoutClip.has("a"))
        assertNull(withoutClip.clipFor("a"))
        assertTrue(withoutClip.has("b"))
        assertFalse(withoutClip.has("does-not-exist"))
        assertTrue(ThreeDIndex.EMPTY.links.isEmpty())
    }

    @Test fun extraClipsAreOnlyTheUnmappedOnes() {
        val idx = ThreeDIndex(ThreeDMapFile(exercises = mapOf("a" to ThreeDLink("c1", "exact"))), listOf(ClipInfo("c1", "B"), ClipInfo("c2", "A")))
        assertEquals(listOf("c2"), idx.extraClips.map { it.id })
        assertTrue(index.extraClips.isEmpty()) // the default build bundles only mapped clips
    }

    @Test fun catalogueHasMusclesAndMistakesForEveryClip() {
        index.clips.values.forEach {
            assertTrue("${it.id} has no muscles", it.muscles.isNotEmpty())
            assertTrue("${it.id} has no mistakes", it.mistakes.isNotEmpty())
            assertTrue(it.frames > 0 && it.fps > 0)
        }
    }

    private fun header(bytes: ByteArray): JsonObject {
        assertEquals("TTF1", String(bytes, 0, 4, Charsets.ISO_8859_1))
        val start = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).getInt(4)
        return Json.parseToJsonElement(String(bytes, 8, start - 8, Charsets.UTF_8)).jsonObject
    }

    companion object {
        /** FitAtlas muscle ids -> muscle names used by the 3D catalogue. */
        val MUSCLES = mapOf(
            "neck" to listOf("Neck", "Traps"), "upper_traps" to listOf("Traps"), "mid_traps" to listOf("Traps", "Upper Back"),
            "lower_traps" to listOf("Traps", "Upper Back"), "rhomboids" to listOf("Upper Back", "Traps"), "lats" to listOf("Lats"),
            "teres_major" to listOf("Lats", "Upper Back"), "erectors" to listOf("Lower Back"), "front_delt" to listOf("Front Delts"),
            "side_delt" to listOf("Side Delts"), "rear_delt" to listOf("Rear Delts"),
            "rotator_cuff" to listOf("Rear Delts", "Front Delts", "Upper Back", "Side Delts"),
            "serratus" to listOf("Chest", "Front Delts", "Core"), "upper_chest" to listOf("Chest"), "mid_chest" to listOf("Chest"),
            "lower_chest" to listOf("Chest"), "biceps_long" to listOf("Biceps"), "biceps_short" to listOf("Biceps"),
            "brachialis" to listOf("Biceps", "Forearms"), "brachioradialis" to listOf("Forearms", "Biceps"),
            "triceps_long" to listOf("Triceps"), "triceps_lateral" to listOf("Triceps"), "triceps_medial" to listOf("Triceps"),
            "forearm_flexors" to listOf("Forearms"), "forearm_extensors" to listOf("Forearms"), "grip" to listOf("Forearms"),
            "rectus_abdominis" to listOf("Core"), "obliques" to listOf("Obliques", "Core"), "tva" to listOf("Core"),
            "hip_flexors" to listOf("Hip Flexors"), "glute_max" to listOf("Glutes"), "glute_med" to listOf("Abductors", "Glutes"),
            "hip_rotators" to listOf("Glutes", "Abductors", "Adductors"), "adductors" to listOf("Adductors"), "quads" to listOf("Quads"),
            "rectus_femoris" to listOf("Quads", "Hip Flexors"), "vastus_lateralis" to listOf("Quads"), "vastus_medialis" to listOf("Quads"),
            "hams_bf" to listOf("Hamstrings"), "hams_medial" to listOf("Hamstrings"), "gastrocnemius" to listOf("Calves"),
            "soleus" to listOf("Calves"), "tibialis" to listOf("Tibialis", "Calves"),
        )
    }
}
