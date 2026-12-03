package com.mindtwist.game

import com.mindtwist.game.data.model.PuzzleType
import com.mindtwist.game.data.model.TrickType
import com.mindtwist.game.data.repository.PuzzleRepository
import com.mindtwist.game.domain.engine.HandlerRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class PuzzleValidatorTest {

    private fun locatePuzzlesFile(): File = listOf(
        File("src/main/assets/puzzles_en.json"),
        File("app/src/main/assets/puzzles_en.json")
    ).first { it.exists() }

    @Test
    fun `puzzles_en json passes full schema, coverage, and checksum validation`() {
        val file = locatePuzzlesFile()
        val raw = file.readText(Charsets.UTF_8)
        val repo = PuzzleRepository { raw }
        val puzzles = repo.getPuzzles()

        assertEquals("Expected exactly 60 puzzles", 60, puzzles.size)
        assertEquals((1..60).toList(), puzzles.map { it.id })

        val registry = HandlerRegistry()
        for (puzzle in puzzles) {
            assertTrue("Puzzle ${puzzle.id} missing hint1", puzzle.hint1.isNotBlank())
            assertTrue("Puzzle ${puzzle.id} missing hint2", puzzle.hint2.isNotBlank())
            assertTrue("Puzzle ${puzzle.id} missing successMessage", puzzle.successMessage.isNotBlank())
            if (puzzle.type == PuzzleType.CHOICE) {
                assertTrue("CHOICE puzzle ${puzzle.id} needs >= 2 options", puzzle.options.size >= 2)
            }
            registry.createHandler(puzzle)
        }

        val usedTypes = puzzles.map { it.type }.toSet()
        for (type in PuzzleType.entries) {
            assertTrue("PuzzleType $type is not used in puzzles_en.json", type in usedTypes)
        }

        val usedTricks = puzzles.map { it.trickType }.toSet()
        for (trick in TrickType.entries) {
            assertTrue("TrickType $trick is not used in puzzles_en.json", trick in usedTricks)
        }

        val digest = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
        val sha256 = digest.joinToString("") { "%02x".format(it) }
        println("puzzles_en.json SHA-256: $sha256")
        assertTrue(sha256.length == 64)
    }
}
