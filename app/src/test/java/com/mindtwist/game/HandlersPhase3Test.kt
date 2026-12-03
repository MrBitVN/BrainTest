package com.mindtwist.game

import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.PuzzleType
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.data.model.TrickType
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.domain.engine.handlers.ColorMixHandler
import com.mindtwist.game.domain.engine.handlers.DarknessHandler
import com.mindtwist.game.domain.engine.handlers.DragDropHandler
import com.mindtwist.game.domain.engine.handlers.DragRevealHandler
import com.mindtwist.game.domain.engine.handlers.DragTextHandler
import com.mindtwist.game.domain.engine.handlers.MergeHandler
import com.mindtwist.game.domain.engine.handlers.TwoFingerHandler
import com.mindtwist.game.ui.components.DragEngine
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HandlersPhase3Test {

    @Test
    fun `drag engine clamps objects inside normalized bounds`() {
        val obj = SceneObject(id = "a", x = 0.5f, y = 0.5f, width = 0.2f, height = 0.2f)
        val (cx, cy) = DragEngine.clampPosition(obj, -0.5f, 1.5f)
        assertEquals(0.1f, cx, 0.001f)
        assertEquals(0.9f, cy, 0.001f)
    }

    @Test
    fun `drag drop supports multi-step sequence`() {
        val assets = buildJsonObject {
            put("objects", buildJsonArray {
                add(buildJsonObject { put("id", "door_closed"); put("x", 0.7f); put("y", 0.5f); put("visible", true) })
                add(buildJsonObject { put("id", "door_open"); put("x", 0.7f); put("y", 0.5f); put("visible", false) })
                add(buildJsonObject { put("id", "item"); put("x", 0.2f); put("y", 0.5f); put("visible", true) })
            })
        }
        val params = buildJsonObject {
            put("steps", buildJsonArray {
                add(buildJsonObject {
                    put("action", "tap"); put("id", "door_closed")
                    put("hide", buildJsonArray { add(JsonPrimitive("door_closed")) })
                    put("show", buildJsonArray { add(JsonPrimitive("door_open")) })
                })
                add(buildJsonObject {
                    put("action", "drag"); put("item", "item"); put("to", "door_open"); put("hideItemOnDrop", true)
                })
                add(buildJsonObject {
                    put("action", "tap"); put("id", "door_open")
                })
            })
        }
        val puzzle = Puzzle(
            id = 17, type = PuzzleType.DRAG_DROP, trickType = TrickType.GESTURE,
            question = "Fridge", answer = JsonPrimitive("door_closed"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok", assets = assets, params = params
        )
        val handler = DragDropHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.DragEnd("item", 0.7f, 0.5f)) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.Tap("door_closed")) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.DragEnd("item", 0.7f, 0.5f)) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.Tap("door_open")) is PuzzleResult.Correct)
    }

    @Test
    fun `drag reveal exposes hidden target after blocker moves`() {
        val assets = buildJsonObject {
            put("objects", buildJsonArray {
                add(buildJsonObject { put("id", "key"); put("x", 0.3f); put("y", 0.5f); put("visible", false); put("revealedBy", "rug") })
                add(buildJsonObject { put("id", "rug"); put("x", 0.3f); put("y", 0.5f); put("visible", true) })
            })
        }
        val puzzle = Puzzle(
            id = 18, type = PuzzleType.DRAG_REVEAL, trickType = TrickType.MISDIRECTION,
            question = "Key", answer = JsonPrimitive("key"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok", assets = assets,
            params = buildJsonObject { put("revealDistance", 0.14f) }
        )
        val handler = DragRevealHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.Tap("key")) is PuzzleResult.Progress)
        handler.onGesture(GestureEvent.DragMove("rug", 0.7f, 0.5f))
        handler.onGesture(GestureEvent.DragEnd("rug", 0.7f, 0.5f))
        assertTrue(handler.onGesture(GestureEvent.Tap("key")) is PuzzleResult.Correct)
    }

    @Test
    fun `merge handler combines recipe items and rejects wrong pairs`() {
        val assets = buildJsonObject {
            put("objects", buildJsonArray {
                add(buildJsonObject { put("id", "bread"); put("x", 0.2f); put("y", 0.5f) })
                add(buildJsonObject { put("id", "cheese"); put("x", 0.8f); put("y", 0.5f) })
                add(buildJsonObject { put("id", "shoe"); put("x", 0.5f); put("y", 0.8f) })
            })
        }
        val params = buildJsonObject {
            put("recipes", buildJsonArray {
                add(buildJsonObject { put("a", "bread"); put("b", "cheese"); put("result", "sandwich") })
            })
        }
        val puzzle = Puzzle(
            id = 20, type = PuzzleType.MERGE, trickType = TrickType.GESTURE,
            question = "Sandwich", answer = JsonPrimitive("sandwich"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok", assets = assets, params = params
        )
        val handler = MergeHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.DragEnd("shoe", 0.2f, 0.5f)) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.DragEnd("bread", 0.8f, 0.5f)) is PuzzleResult.Correct)
    }

    @Test
    fun `drag text handler triggers on matching word dropped on target`() {
        val assets = buildJsonObject {
            put("objects", buildJsonArray {
                add(buildJsonObject { put("id", "ice"); put("x", 0.5f); put("y", 0.5f) })
            })
        }
        val params = buildJsonObject {
            put("draggableWords", buildJsonArray { add(JsonPrimitive("sun")) })
            put("effect", buildJsonObject { put("word", "sun"); put("target", "ice") })
        }
        val puzzle = Puzzle(
            id = 22, type = PuzzleType.DRAG_TEXT, trickType = TrickType.TEXT_AS_OBJECT,
            question = "Melt with sun!", answer = JsonPrimitive("ice"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok", assets = assets, params = params
        )
        val handler = DragTextHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.DragTextDrop("melt", 0.5f, 0.5f)) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.DragTextDrop("sun", 0.5f, 0.5f)) is PuzzleResult.Correct)
    }

    @Test
    fun `color mix handler validates resulting color`() {
        val assets = buildJsonObject {
            put("objects", buildJsonArray {
                add(buildJsonObject { put("id", "red"); put("x", 0.2f); put("y", 0.5f) })
                add(buildJsonObject { put("id", "blue"); put("x", 0.8f); put("y", 0.5f) })
                add(buildJsonObject { put("id", "yellow"); put("x", 0.5f); put("y", 0.8f) })
            })
        }
        val puzzle = Puzzle(
            id = 24, type = PuzzleType.COLOR_MIX, trickType = TrickType.GESTURE,
            question = "Make green", answer = JsonPrimitive("green"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok", assets = assets
        )
        val handler = ColorMixHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.DragEnd("red", 0.8f, 0.5f)) is PuzzleResult.Wrong)
        assertTrue(handler.onGesture(GestureEvent.DragEnd("blue", 0.5f, 0.8f)) is PuzzleResult.Correct)
    }

    @Test
    fun `darkness handler requires light near target before tap`() {
        val assets = buildJsonObject {
            put("objects", buildJsonArray {
                add(buildJsonObject { put("id", "cat"); put("x", 0.2f); put("y", 0.2f) })
            })
        }
        val puzzle = Puzzle(
            id = 26, type = PuzzleType.DARKNESS, trickType = TrickType.GESTURE,
            question = "Find cat", answer = JsonPrimitive("cat"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok", assets = assets,
            params = buildJsonObject { put("lightRadius", 0.2f) }
        )
        val handler = DarknessHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.TapAt(0.2f, 0.2f)) is PuzzleResult.Wrong)
        handler.onGesture(GestureEvent.LightMove(0.2f, 0.2f))
        assertTrue(handler.onGesture(GestureEvent.TapAt(0.2f, 0.2f)) is PuzzleResult.Correct)
    }

    @Test
    fun `two finger handler solves when target scale reached`() {
        val puzzle = Puzzle(
            id = 28, type = PuzzleType.TWO_FINGER, trickType = TrickType.GESTURE,
            question = "Zoom in", answer = JsonPrimitive("spread"),
            hint1 = "h1", hint2 = "h2", successMessage = "ok", assets = JsonObject(emptyMap()),
            params = buildJsonObject { put("mode", "spread"); put("targetScale", 1.8f) }
        )
        val handler = TwoFingerHandler(puzzle)
        assertTrue(handler.onGesture(GestureEvent.TwoFingerZoom(1.4f)) is PuzzleResult.Progress)
        assertTrue(handler.onGesture(GestureEvent.TwoFingerZoom(1.4f)) is PuzzleResult.Correct)
    }
}
