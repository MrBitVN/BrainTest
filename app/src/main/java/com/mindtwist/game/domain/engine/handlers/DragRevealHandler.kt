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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonPrimitive

class DragRevealHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val initialObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val currentObjects: MutableList<SceneObject> = initialObjects.toMutableList()
    private val homePositions: Map<String, Pair<Float, Float>> =
        initialObjects.associate { it.id to (it.x to it.y) }

    private val revealDistance: Float =
        (puzzle.params["revealDistance"] as? JsonPrimitive)?.floatOrNull ?: 0.14f
    private val autoWinOnReveal: Boolean =
        (puzzle.params["autoWinOnReveal"] as? JsonPrimitive)?.booleanOrNull ?: false
    private val requireAllBlockers: Boolean =
        (puzzle.params["requireAllBlockers"] as? JsonPrimitive)?.booleanOrNull ?: false
    private val hideIdOnReveal: String? =
        (puzzle.params["hideOnReveal"] as? JsonPrimitive)?.contentOrNull
    private val targetId: String =
        (puzzle.answer as? JsonPrimitive)?.contentOrNull ?: ""
    private val draggableIds: Set<String> =
        (puzzle.params["blockerIds"] as? JsonArray)
            ?.mapNotNull { it.jsonPrimitive.contentOrNull }
            ?.toSet()
            ?: initialObjects.filter { it.visible && it.id != targetId }.map { it.id }.toSet()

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
                    checkReveal(event.itemId, cx, cy)
                }
                PuzzleResult.Progress(snapshot())
            }
            is GestureEvent.DragEnd -> {
                draggingId = null
                val idx = currentObjects.indexOfFirst { it.id == event.itemId }
                if (idx >= 0) {
                    val obj = currentObjects[idx]
                    checkReveal(event.itemId, obj.x, obj.y)
                }
                if (autoWinOnReveal && currentObjects.any { it.id == targetId && it.visible }) {
                    PuzzleResult.Correct(puzzle.successMessage)
                } else {
                    PuzzleResult.Progress(snapshot())
                }
            }
            is GestureEvent.Tap -> handleTap(event.targetId)
            is GestureEvent.TapAt -> {
                val hit = SceneObject.hitTest(currentObjects, event.nx, event.ny)
                if (hit != null) handleTap(hit.id) else PuzzleResult.Progress(snapshot())
            }
            else -> PuzzleResult.Progress(snapshot())
        }
    }

    private fun checkReveal(blockerId: String, nx: Float, ny: Float) {
        if (requireAllBlockers) {
            val allMoved = draggableIds.all { id ->
                val home = homePositions[id] ?: return@all true
                val cur = currentObjects.firstOrNull { it.id == id } ?: return@all true
                DragEngine.distance(home.first, home.second, cur.x, cur.y) >= revealDistance
            }
            if (allMoved) {
                for (i in currentObjects.indices) {
                    val obj = currentObjects[i]
                    if (!obj.visible && obj.revealedBy != null) {
                        currentObjects[i] = obj.copy(visible = true)
                    } else if (hideIdOnReveal != null && obj.id == hideIdOnReveal) {
                        currentObjects[i] = obj.copy(visible = false)
                    }
                }
            }
            return
        }

        val home = homePositions[blockerId] ?: return
        if (DragEngine.distance(home.first, home.second, nx, ny) >= revealDistance) {
            for (i in currentObjects.indices) {
                val obj = currentObjects[i]
                if (!obj.visible && obj.revealedBy == blockerId) {
                    currentObjects[i] = obj.copy(visible = true)
                } else if (hideIdOnReveal != null && obj.id == hideIdOnReveal) {
                    currentObjects[i] = obj.copy(visible = false)
                }
            }
        }
    }

    private fun handleTap(tappedId: String): PuzzleResult {
        val obj = currentObjects.firstOrNull { it.id == tappedId } ?: return PuzzleResult.Progress(snapshot())
        if (!obj.visible) return PuzzleResult.Progress(snapshot())
        return if (tappedId == targetId) {
            PuzzleResult.Correct(puzzle.successMessage)
        } else {
            PuzzleResult.Wrong("Keep looking!")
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

        DraggableSceneLayer(
            objects = objs,
            draggableIds = draggableIds,
            draggingId = dragging,
            onDragStart = { id, nx, ny -> onGesture(GestureEvent.DragStart(id, nx, ny)) },
            onDragMove = { id, nx, ny -> onGesture(GestureEvent.DragMove(id, nx, ny)) },
            onDragEnd = { id, nx, ny -> onGesture(GestureEvent.DragEnd(id, nx, ny)) },
            onTap = { id, _, _ -> onGesture(GestureEvent.Tap(id)) },
            modifier = modifier
        )
    }
}
