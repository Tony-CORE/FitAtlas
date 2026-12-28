package com.fitatlas.app.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** ADLC (FR-001, FR-002): library lookups and search, which had no automated test before v2.1. */
class ContentRepositoryTest {
    private val repo = ContentRepository(
        listOf("src/main/assets/fitness_content.json", "app/src/main/assets/fitness_content.json").map(::File).first { it.exists() }.readText(),
    )

    @Test fun searchRanksNameMatchesFirst() {
        val r = repo.search("bench press")
        assertTrue(r.isNotEmpty())
        assertTrue("name matches come before muscle/equipment matches", r.first().exercise.name.contains("bench press", ignoreCase = true))
    }

    @Test fun searchIsCaseAndWhitespaceInsensitive() {
        assertEquals(repo.search("squat").map { it.exercise.id }, repo.search("  SQUAT ").map { it.exercise.id })
    }

    @Test fun blankOrUnknownQueriesReturnNothing() {
        assertTrue(repo.search("").isEmpty())
        assertTrue(repo.search("   ").isEmpty())
        assertTrue(repo.search("zzzz-no-such-exercise").isEmpty())
    }

    @Test fun searchFindsExercisesByMuscleName() {
        assertTrue(repo.search("hamstrings").any { ref -> ref.exercise.primary.any { it.startsWith("hams") } })
    }

    @Test fun reverseLookupSeparatesPrimaryAndSecondary() {
        val (primary, secondary) = repo.exercisesFor("glute_max")
        assertTrue(primary.isNotEmpty())
        primary.forEach { assertTrue("glute_max" in it.exercise.primary) }
        secondary.forEach { assertTrue("glute_max" in it.exercise.secondary && "glute_max" !in it.exercise.primary) }
    }

    @Test fun everyExerciseIsReachableFromItsGroup() {
        repo.allExercises.forEach { ref ->
            assertNotNull(repo.exercise(ref.exercise.id))
            assertNotNull("group ${ref.group.id}", repo.group(ref.group.id))
            ref.sub?.let { assertNotNull("sub ${it.id}", repo.sub(it.id)) }
        }
    }
}
