package com.mindtwist.game.domain.engine.handlers

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.DragEngine
import com.mindtwist.game.ui.components.DraggableSceneLayer
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class ColorMixHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val initialObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val currentObjects: MutableList<SceneObject> = initialObjects.toMutableList()
    private val homePositions: Map<String, Pair<Float, Float>> =
        initialObjects.associate { it.id to (it.x to it.y) }

    private val expectedColor: String =
        (puzzle.answer as? JsonPrimitive)?.contentOrNull?.lowercase() ?: ""
    private var draggingId: String? = null

    override fun onGesture(event: GestureEvent): PuzzleResult {
        return when (event) {
            is GestureEvent.DragStart -> {
                draggingId = event.itemId
                PuzzleResult.Progress(snapshot())
            }
            is GestureEvent.DragMove -> {
                val idx = currentObjects.indexOfFirst { it.id == event.itemId }
                if (idx >= 0) {
                    val obj = currentObjects[idx]
                    val (cx, cy) = DragEngine.clampPosition(obj, event.nx, event.ny)
                    currentObjects[idx] = obj.copy(x = cx, y = cy)
                }
                PuzzleResult.Progress(snapshot())
            }
            is GestureEvent.DragEnd -> {
                draggingId = null
                handleColorDrop(event.itemId, event.nx, event.ny)
            }
            else -> PuzzleResult.Progress(snapshot())
        }
    }

    private fun handleColorDrop(itemId: String, nx: Float, ny: Float): PuzzleResult {
        val target = DragEngine.findDropTarget(currentObjects, itemId, nx, ny)
        if (target == null) {
            snapBack(itemId)
            return PuzzleResult.Progress(snapshot())
        }

        val mixed = mixColors(itemId, target.id)
        if (mixed == null) {
            snapBack(itemId)
            return PuzzleResult.Wrong("Try mixing two different colors!")
        }

        if (mixed.first == expectedColor) {
            setVisibility(itemId, false)
            val idx = currentObjects.indexOfFirst { it.id == target.id }
            if (idx >= 0) {
                currentObjects[idx] = currentObjects[idx].copy(
                    label = mixed.first.replaceFirstChar { it.uppercase() },
                    colorHex = mixed.second
                )
            }
            return PuzzleResult.Correct(puzzle.successMessage)
        }

        snapBack(itemId)
        return PuzzleResult.Wrong("That makes ${mixed.first}, not $expectedColor!")
    }

    private fun mixColors(c1: String, c2: String): Pair<String, String>? {
        val pair = setOf(c1.lowercase(), c2.lowercase())
        return when (pair) {
            setOf("red", "blue") -> "purple" to "#AB47BC"
            setOf("blue", "yellow") -> "green" to "#66BB6A"
            setOf("red", "yellow") -> "orange" to "#FFA726"
            setOf("red", "white") -> "pink" to "#F48FB1"
            setOf("black", "white") -> "gray" to "#90A4AE"
            else -> null
        }
    }

    private fun snapBack(id: String) {
        val home = homePositions[id] ?: return
        val idx = currentObjects.indexOfFirst { it.id == id }
        if (idx >= 0) {
            currentObjects[idx] = currentObjects[idx].copy(x = home.first, y = home.second)
        }
    }

    private fun setVisibility(id: String, visible: Boolean) {
        val idx = currentObjects.indexOfFirst { it.id == id }
        if (idx >= 0) {
            currentObjects[idx] = currentObjects[idx].copy(visible = visible)
        }
    }

    private fun snapshot(): Map<String, Any?> = mapOf(
        "objects" to currentObjects.toList(),
        "draggingId" to draggingId
    )

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        @Suppress("UNCHECKED_CAST")
        val objs = progressState["objects"] as? List<SceneObject> ?: currentObjects.toList()
        val dragging = progressState["draggingId"] as? String
        val draggableIds = objs.filter { it.visible }.map { it.id }.toSet()

        DraggableSceneLayer(
            objects = objs,
            draggableIds = draggableIds,
            draggingId = dragging,
            onDragStart = { id, nx, ny -> onGesture(GestureEvent.DragStart(id, nx, ny)) },
            onDragMove = { id, nx, ny -> onGesture(GestureEvent.DragMove(id, nx, ny)) },
            onDragEnd = { id, nx, ny -> onGesture(GestureEvent.DragEnd(id, nx, ny)) },
            modifier = modifier
        )
    }
}
