package com.mindtwist.game.data.repository

import android.content.Context
import com.mindtwist.game.data.model.Puzzle
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class PuzzleRepository(
    private val jsonProvider: () -> String
) {
    constructor(context: Context) : this(
        jsonProvider = {
            context.assets.open("puzzles_en.json").bufferedReader().use { it.readText() }
        }
    )

    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
    }

    @Volatile
    private var cachedPuzzles: List<Puzzle>? = null

    fun getPuzzles(): List<Puzzle> {
        cachedPuzzles?.let { return it }
        val raw = jsonProvider()
        val parsed = parseAndValidate(raw)
        cachedPuzzles = parsed
        return parsed
    }

    fun getPuzzleById(id: Int): Puzzle? = getPuzzles().firstOrNull { it.id == id }

    fun getPuzzleByIndex(index: Int): Puzzle? = getPuzzles().getOrNull(index)

    internal fun parseAndValidate(rawJson: String): List<Puzzle> {
        val puzzles = json.decodeFromString<List<Puzzle>>(rawJson)
        require(puzzles.isNotEmpty()) { "puzzles_en.json must contain at least one puzzle." }

        val seenIds = HashSet<Int>(puzzles.size)
        for (puzzle in puzzles) {
            require(puzzle.id > 0) { "Puzzle id must be positive, got ${puzzle.id}." }
            require(seenIds.add(puzzle.id)) { "Duplicate puzzle id detected: ${puzzle.id}." }
            require(puzzle.question.isNotBlank()) { "Puzzle ${puzzle.id} has a blank question." }
            require(!isAnswerEmpty(puzzle.answer)) { "Puzzle ${puzzle.id} has an empty answer." }
        }
        return puzzles.sortedBy { it.id }
    }

    private fun isAnswerEmpty(answer: kotlinx.serialization.json.JsonElement): Boolean =
        when (answer) {
            is JsonNull -> true
            is JsonPrimitive -> answer.content.isBlank()
            is JsonArray -> answer.isEmpty()
            is JsonObject -> answer.isEmpty()
        }
}
