package com.mindtwist.game

import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.PuzzleType
import com.mindtwist.game.data.model.TrickType
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.HandlerRegistry
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.domain.engine.handlers.ChoiceHandler
import com.mindtwist.game.domain.engine.handlers.InputNumberHandler
import com.mindtwist.game.domain.engine.handlers.InputTextHandler
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertTrue
import org.junit.Test

class HandlersPhase1Test {

    @Test
    fun `registry supports all 20 puzzle types without crashing`() {
        val registry = HandlerRegistry()
        assertTrue(registry.supportsAllTypes())
        for (type in PuzzleType.entries) {
            val puzzle = Puzzle(
                id = 1,
                type = type,
                trickType = TrickType.WORDPLAY,
                question = "Test?",
                answer = JsonPrimitive("ans"),
                hint1 = "h1",
                hint2 = "h2",
                successMessage = "ok"
            )
            registry.createHandler(puzzle)
        }
    }

    @Test
    fun `choice handler returns Correct and Wrong appropriately`() {
        val puzzle = Puzzle(
            id = 1,
            type = PuzzleType.CHOICE,
            trickType = TrickType.WORDPLAY,
            question = "Pick B",
            options = listOf("A", "B"),
            answer = JsonPrimitive("B"),
            hint1 = "h1",
            hint2 = "h2",
            successMessage = "Nice!"
        )
        val handler = ChoiceHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.SelectOption("A")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.SelectOption("b")) is PuzzleResult.Correct)
    }

    @Test
    fun `input text handler normalizes case and whitespace and supports multiple answers`() {
        val puzzle = Puzzle(
            id = 5,
            type = PuzzleType.INPUT_TEXT,
            trickType = TrickType.WORDPLAY,
            question = "Short?",
            answer = JsonArray(listOf(JsonPrimitive("short"), JsonPrimitive("shorter"))),
            hint1 = "h1",
            hint2 = "h2",
            successMessage = "Yes!"
        )
        val handler = InputTextHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.SubmitText("   ")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.SubmitText("long")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.SubmitText("  SHORTER ")) is PuzzleResult.Correct)
    }

    @Test
    fun `input number handler validates numeric answers`() {
        val puzzle = Puzzle(
            id = 2,
            type = PuzzleType.INPUT_NUMBER,
            trickType = TrickType.WORDPLAY,
            question = "How many?",
            answer = JsonPrimitive(8),
            hint1 = "h1",
            hint2 = "h2",
            successMessage = "8!"
        )
        val handler = InputNumberHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.SubmitNumber("abc")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.SubmitNumber("7")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.SubmitNumber("8")) is PuzzleResult.Correct)
        assertTrue(handler.onGesture(GestureEvent.SubmitNumber("8.0")) is PuzzleResult.Correct)
    }
}
