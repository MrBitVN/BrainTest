package com.mindtwist.game

import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.PuzzleType
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.data.model.TrickType
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.domain.engine.handlers.LongPressHandler
import com.mindtwist.game.domain.engine.handlers.MultiTapHandler
import com.mindtwist.game.domain.engine.handlers.NoAnswerHandler
import com.mindtwist.game.domain.engine.handlers.OrderedTapHandler
import com.mindtwist.game.domain.engine.handlers.TapHandler
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HandlersPhase2Test {

    @Test
    fun `scene object hitTest respects zOrder and visibility`() {
        val objects = listOf(
            SceneObject(id = "back", x = 0.5f, y = 0.5f, width = 0.4f, height = 0.4f, zOrder = 1),
            SceneObject(id = "front", x = 0.5f, y = 0.5f, width = 0.2f, height = 0.2f, zOrder = 2),
            SceneObject(id = "hidden", x = 0.5f, y = 0.5f, width = 0.4f, height = 0.4f, visible = false, zOrder = 5)
        )
        assertEquals("front", SceneObject.hitTest(objects, 0.5f, 0.5f)?.id)
        assertEquals("back", SceneObject.hitTest(objects, 0.35f, 0.5f)?.id)
        assertNull(SceneObject.hitTest(objects, 0.05f, 0.05f))
    }

    @Test
    fun `tap handler distinguishes target and decoy`() {
        val assets = buildJsonObject {
            put("objects", buildJsonArray {
                add(buildJsonObject { put("id", "decoy"); put("x", 0.2f); put("y", 0.5f) })
                add(buildJsonObject { put("id", "target"); put("x", 0.8f); put("y", 0.5f) })
            })
        }
        val puzzle = Puzzle(
            id = 6,
            type = PuzzleType.TAP,
            trickType = TrickType.MISDIRECTION,
            question = "Tap target",
            answer = JsonPrimitive("target"),
            hint1 = "h1",
            hint2 = "h2",
            successMessage = "ok",
            assets = assets
        )
        val handler = TapHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.TapAt(0.2f, 0.5f)) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.TapAt(0.8f, 0.5f)) is PuzzleResult.Correct)
    }

    @Test
    fun `multi tap handler counts taps and reveals hidden target`() {
        val assets = buildJsonObject {
            put("objects", buildJsonArray {
                add(buildJsonObject { put("id", "cloud"); put("x", 0.3f); put("y", 0.5f); put("visible", true) })
                add(buildJsonObject {
                    put("id", "star")
                    put("x", 0.7f)
                    put("y", 0.5f)
                    put("visible", false)
                    put("revealedBy", "cloud:1")
                })
            })
        }
        val puzzle = Puzzle(
            id = 9,
            type = PuzzleType.MULTI_TAP,
            trickType = TrickType.MISDIRECTION,
            question = "Reveal star and tap 3 times",
            answer = JsonPrimitive("star"),
            hint1 = "h1",
            hint2 = "h2",
            successMessage = "ok",
            assets = assets,
            params = buildJsonObject { put("taps", 3) }
        )
        val handler = MultiTapHandler(puzzle)

        val revealRes = handler.onGesture(GestureEvent.TapAt(0.3f, 0.5f)) as PuzzleResult.Progress
        @Suppress("UNCHECKED_CAST")
        val revealed = revealRes.state["revealedIds"] as Set<String>
        assertTrue("star" in revealed)

        assertTrue(handler.onGesture(GestureEvent.TapAt(0.7f, 0.5f)) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.TapAt(0.7f, 0.5f)) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.TapAt(0.7f, 0.5f)) is PuzzleResult.Correct)
    }

    @Test
    fun `ordered tap handler resets on wrong tap and succeeds in order`() {
        val puzzle = Puzzle(
            id = 10,
            type = PuzzleType.ORDERED_TAP,
            trickType = TrickType.GESTURE,
            question = "1-2-3",
            answer = JsonArray(listOf(JsonPrimitive("a"), JsonPrimitive("b"), JsonPrimitive("c"))),
            hint1 = "h1",
            hint2 = "h2",
            successMessage = "ok",
            params = buildJsonObject {
                put("order", buildJsonArray {
                    add(JsonPrimitive("a")); add(JsonPrimitive("b")); add(JsonPrimitive("c"))
                })
            }
        )
        val handler = OrderedTapHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.Tap("a")) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.Tap("c")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.Tap("b")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.Tap("a")) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.Tap("b")) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.Tap("c")) is PuzzleResult.Correct)
    }

    @Test
    fun `long press handler tracks progress, cancels on release, and completes at holdMs`() {
        val puzzle = Puzzle(
            id = 12,
            type = PuzzleType.LONG_PRESS,
            trickType = TrickType.GESTURE,
            question = "Hold",
            answer = JsonPrimitive("btn"),
            hint1 = "h1",
            hint2 = "h2",
            successMessage = "ok",
            params = buildJsonObject { put("holdMs", 1500) }
        )
        val handler = LongPressHandler(puzzle)

        assertTrue(handler.onGesture(GestureEvent.LongPressStart("decoy")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.LongPressStart("btn")) is PuzzleResult.Progress)

        val mid = handler.onGesture(GestureEvent.LongPressTick("btn", 750)) as PuzzleResult.Progress
        assertEquals(0.5f, mid.state["progress"] as Float, 0.01f)

        val canceled = handler.onGesture(GestureEvent.LongPressEnd("btn")) as PuzzleResult.Progress
        assertEquals(0f, canceled.state["progress"] as Float, 0.01f)

        handler.onGesture(GestureEvent.LongPressStart("btn"))
        assertTrue(handler.onGesture(GestureEvent.LongPressTick("btn", 1500)) is PuzzleResult.Correct)
    }

    @Test
    fun `no answer handler fails on image tap and succeeds on no_differences`() {
        val puzzle = Puzzle(
            id = 14,
            type = PuzzleType.NO_ANSWER,
            trickType = TrickType.MISDIRECTION,
            question = "Spot differences",
            answer = JsonPrimitive("no_differences"),
            hint1 = "h1",
            hint2 = "h2",
            successMessage = "ok",
            assets = JsonObject(emptyMap())
        )
        val handler = NoAnswerHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.Tap("image_a")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.Tap("image_b")) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.Tap("no_differences")) is PuzzleResult.Correct)
    }
}
