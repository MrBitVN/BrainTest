package com.mindtwist.game

import com.mindtwist.game.data.model.PuzzleType
import com.mindtwist.game.data.repository.PuzzleRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.File

class PuzzleRepositoryTest {

    @Test
    fun `production puzzles_en json loads 60 valid puzzles covering all types`() {
        val assetFile = listOf(
            File("src/main/assets/puzzles_en.json"),
            File("app/src/main/assets/puzzles_en.json")
        ).first { it.exists() }

        val repo = PuzzleRepository { assetFile.readText() }
        val puzzles = repo.getPuzzles()

        assertEquals(60, puzzles.size)
        assertEquals(PuzzleType.entries.toSet(), puzzles.map { it.type }.toSet())
    }

    @Test
    fun `rejects duplicate puzzle ids`() {
        val json = """
            [
              {"id":1,"type":"CHOICE","trickType":"WORDPLAY","question":"Q1","options":["A"],"answer":"A","hint1":"h1","hint2":"h2","successMessage":"ok"},
              {"id":1,"type":"CHOICE","trickType":"WORDPLAY","question":"Q2","options":["B"],"answer":"B","hint1":"h1","hint2":"h2","successMessage":"ok"}
            ]
        """.trimIndent()
        val repo = PuzzleRepository { json }
        assertThrows(IllegalArgumentException::class.java) {
            repo.getPuzzles()
        }
    }

    @Test
    fun `rejects empty answer`() {
        val json = """
            [
              {"id":1,"type":"INPUT_TEXT","trickType":"WORDPLAY","question":"Q1","options":[],"answer":"   ","hint1":"h1","hint2":"h2","successMessage":"ok"}
            ]
        """.trimIndent()
        val repo = PuzzleRepository { json }
        assertThrows(IllegalArgumentException::class.java) {
            repo.getPuzzles()
        }
    }

    @Test
    fun `rejects invalid puzzle type`() {
        val json = """
            [
              {"id":1,"type":"NOT_A_TYPE","trickType":"WORDPLAY","question":"Q1","options":[],"answer":"A","hint1":"h1","hint2":"h2","successMessage":"ok"}
            ]
        """.trimIndent()
        val repo = PuzzleRepository { json }
        assertThrows(Exception::class.java) {
            repo.getPuzzles()
        }
    }
}
