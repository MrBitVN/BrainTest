package com.mindtwist.game

import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.PuzzleType
import com.mindtwist.game.data.model.TrickType
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.domain.engine.handlers.MemorySequenceHandler
import com.mindtwist.game.domain.engine.handlers.RealtimeCatchHandler
import com.mindtwist.game.domain.engine.handlers.ShakeHandler
import com.mindtwist.game.domain.engine.handlers.TiltFlipHandler
import com.mindtwist.game.domain.engine.handlers.TimerTrapHandler
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertTrue
import org.junit.Test

class HandlersPhase4Test {

    @Test
    fun `shake handler counts debounced shakes above threshold and supports fallback`() {
        val puzzle = Puzzle(
            id = 30, type = PuzzleType.SHAKE, trickType = TrickType.SENSOR,
            question = "Shake", answer = JsonPrimitive("shake"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok",
            params = buildJsonObject {
                put("threshold", 10.0f)
                put("shakes", 2)
                put("debounceMs", 200L)
            }
        )
        val handler = ShakeHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.ShakeSample(0f, 9.81f, 0f, 100L)) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.ShakeSample(25f, 0f, 0f, 500L)) is PuzzleResult.Progress)
        // Within debounce window -> ignored
        assertTrue(handler.onGesture(GestureEvent.ShakeSample(25f, 0f, 0f, 550L)) is PuzzleResult.Progress)
        // After debounce -> solves
        assertTrue(handler.onGesture(GestureEvent.ShakeSample(25f, 0f, 0f, 800L)) is PuzzleResult.Correct)
    }

    @Test
    fun `tilt flip handler detects upside down orientation`() {
        val puzzle = Puzzle(
            id = 32, type = PuzzleType.TILT_FLIP, trickType = TrickType.SENSOR,
            question = "Flip", answer = JsonPrimitive("upside_down"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok",
            params = buildJsonObject { put("direction", "upside_down"); put("angle", 135f) }
        )
        val handler = TiltFlipHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.TiltSample(0f, 9.81f, 0f)) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.TiltSample(0f, -9.81f, 0f)) is PuzzleResult.Correct)
    }

    @Test
    fun `realtime catch handler resets on timeout and moves basket`() {
        val puzzle = Puzzle(
            id = 34, type = PuzzleType.REALTIME_CATCH, trickType = TrickType.REALTIME,
            question = "Catch", answer = JsonPrimitive(5),
            hint1 = "h1", hint2 = "h2", successMessage = "ok",
            params = buildJsonObject { put("targetCatches", 5); put("timeLimit", 0.1f) }
        )
        val handler = RealtimeCatchHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.BasketMove(0.3f)) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.FrameTick(0.05f)) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.FrameTick(0.06f)) is PuzzleResult.Wrong)
    }

    @Test
    fun `memory sequence handler hides tapped symbols and resets on mistake`() {
        val puzzle = Puzzle(
            id = 36, type = PuzzleType.MEMORY_SEQUENCE, trickType = TrickType.MEMORY,
            question = "Memory",
            answer = JsonArray(listOf(JsonPrimitive("a"), JsonPrimitive("b"))),
            hint1 = "h1", hint2 = "h2", successMessage = "ok",
            params = buildJsonObject {
                put("order", buildJsonArray { add(JsonPrimitive("a")); add(JsonPrimitive("b")) })
            }
        )
        val handler = MemorySequenceHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.Tap("b")) is PuzzleResult.Wrong)
        val p = handler.onGesture(GestureEvent.Tap("a")) as PuzzleResult.Progress
        @Suppress("UNCHECKED_CAST")
        assertTrue("a" in (p.state["hiddenIds"] as Set<String>))
        assertTrue(handler.onGesture(GestureEvent.Tap("b")) is PuzzleResult.Correct)
    }

    @Test
    fun `timer trap requires freezing timer before main action`() {
        val puzzle = Puzzle(
            id = 38, type = PuzzleType.TIMER_TRAP, trickType = TrickType.REALTIME,
            question = "Stop timer", answer = JsonPrimitive("go_btn"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok",
            assets = JsonObject(emptyMap()),
            params = buildJsonObject { put("durationSec", 5f); put("timerId", "timer") }
        )
        val handler = TimerTrapHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.Tap("go_btn")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.Tap("timer")) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.Tap("go_btn")) is PuzzleResult.Correct)
    }
}
