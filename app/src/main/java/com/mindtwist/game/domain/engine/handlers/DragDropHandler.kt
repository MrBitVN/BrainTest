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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.hypot

class DragDropHandler(private val puzzle: Puzzle) : InteractionHandler {

    private data class StepRule(
        val action: String,
        val id: String? = null,
        val item: String? = null,
        val to: String? = null,
        val showIds: List<String> = emptyList(),
        val hideIds: List<String> = emptyList(),
        val hideItemOnDrop: Boolean = false,
        val minDistance: Float = 0.15f
    )

    private val initialObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val currentObjects: MutableList<SceneObject> = initialObjects.toMutableList()
    private val homePositions: Map<String, Pair<Float, Float>> =
        initialObjects.associate { it.id to (it.x to it.y) }

    private val steps: List<StepRule> = parseSteps(puzzle.params)
    private var stepIndex: Int = 0
    private var draggingId: String? = null

    private val draggableIds: Set<String> = parseDraggableIds(puzzle, initialObjects)
    private val slideTargetId: String? =
        (puzzle.params["slideTarget"] as? JsonPrimitive)?.contentOrNull
    private val slideThreshold: Float =
        (puzzle.params["slideThreshold"] as? JsonPrimitive)?.floatOrNull ?: 0.30f
    private val targetZoneId: String =
        (puzzle.params["targetZone"] as? JsonPrimitive)?.contentOrNull
            ?: (puzzle.answer as? JsonObject)?.get("to")?.jsonPrimitive?.contentOrNull
            ?: ""
    private val targetItemId: String =
        (puzzle.params["targetItem"] as? JsonPrimitive)?.contentOrNull
            ?: (puzzle.answer as? JsonPrimitive)?.contentOrNull
            ?: (puzzle.answer as? JsonObject)?.get("item")?.jsonPrimitive?.contentOrNull
            ?: ""

    override fun onGesture(event: GestureEvent): PuzzleResult {
        return when (event) {
            is GestureEvent.DragStart -> {
                draggingId = event.itemId
                PuzzleResult.Progress(snapshot())
            }
            is GestureEvent.DragMove -> {
                updatePosition(event.itemId, event.nx, event.ny)
                PuzzleResult.Progress(snapshot())
            }
            is GestureEvent.DragEnd -> {
                draggingId = null
                handleDrop(event.itemId, event.nx, event.ny)
            }
            is GestureEvent.Tap -> handleTap(event.targetId)
            is GestureEvent.TapAt -> {
                val hit = SceneObject.hitTest(currentObjects, event.nx, event.ny)
                if (hit != null) handleTap(hit.id) else PuzzleResult.Progress(snapshot())
            }
            else -> PuzzleResult.Progress(snapshot())
        }
    }

    private fun handleTap(targetId: String): PuzzleResult {
        if (steps.isEmpty()) return PuzzleResult.Progress(snapshot())
        val step = steps.getOrNull(stepIndex) ?: return PuzzleResult.Progress(snapshot())
        if (step.action == "tap" && step.id == targetId) {
            applyVisibility(step.showIds, step.hideIds)
            stepIndex++
            return if (stepIndex >= steps.size) {
                PuzzleResult.Correct(puzzle.successMessage)
            } else {
                PuzzleResult.Progress(snapshot())
            }
        }
        return PuzzleResult.Wrong("Try another step first!")
    }

    private fun handleDrop(itemId: String, nx: Float, ny: Float): PuzzleResult {
        if (slideTargetId != null && itemId == slideTargetId) {
            if (nx <= slideThreshold) {
                return PuzzleResult.Correct(puzzle.successMessage)
            }
            snapBack(itemId)
            return PuzzleResult.Progress(snapshot())
        }

        val dropTarget = DragEngine.findDropTarget(currentObjects, itemId, nx, ny)
        if (steps.isNotEmpty()) {
            val step = steps.getOrNull(stepIndex)
            if (step != null && step.action == "drag_away" && step.item == itemId) {
                val home = homePositions[itemId] ?: (nx to ny)
                val dist = hypot((nx - home.first).toDouble(), (ny - home.second).toDouble()).toFloat()
                if (dist >= step.minDistance) {
                    updatePosition(itemId, nx, ny)
                    applyVisibility(step.showIds, step.hideIds)
                    stepIndex++
                    return if (stepIndex >= steps.size) {
                        PuzzleResult.Correct(puzzle.successMessage)
                    } else {
                        PuzzleResult.Progress(snapshot())
                    }
                }
                snapBack(itemId)
                return PuzzleResult.Progress(snapshot())
            }
            if (step != null && step.action == "drag" && step.item == itemId && dropTarget?.id == step.to) {
                if (step.hideItemOnDrop) {
                    setObjectVisibility(itemId, false)
                } else {
                    updatePosition(itemId, dropTarget!!.x, dropTarget.y)
                }
                applyVisibility(step.showIds, step.hideIds)
                stepIndex++
                return if (stepIndex >= steps.size) {
                    PuzzleResult.Correct(puzzle.successMessage)
                } else {
                    PuzzleResult.Progress(snapshot())
                }
            }
            snapBack(itemId)
            return if (dropTarget != null) {
                PuzzleResult.Wrong("Not right now!")
            } else {
                PuzzleResult.Progress(snapshot())
            }
        }

        if (dropTarget != null && itemId == targetItemId && dropTarget.id == targetZoneId) {
            updatePosition(itemId, dropTarget.x, dropTarget.y)
            return PuzzleResult.Correct(puzzle.successMessage)
        }

        snapBack(itemId)
        return if (dropTarget != null) {
            PuzzleResult.Wrong("Wrong spot!")
        } else {
            PuzzleResult.Progress(snapshot())
        }
    }

    private fun updatePosition(id: String, nx: Float, ny: Float) {
        val idx = currentObjects.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val obj = currentObjects[idx]
            val (cx, cy) = DragEngine.clampPosition(obj, nx, ny)
            currentObjects[idx] = obj.copy(x = cx, y = cy)
        }
    }

    private fun snapBack(id: String) {
        val home = homePositions[id] ?: return
        val idx = currentObjects.indexOfFirst { it.id == id }
        if (idx >= 0) {
            currentObjects[idx] = currentObjects[idx].copy(x = home.first, y = home.second)
        }
    }

    private fun setObjectVisibility(id: String, visible: Boolean) {
        val idx = currentObjects.indexOfFirst { it.id == id }
        if (idx >= 0) {
            currentObjects[idx] = currentObjects[idx].copy(visible = visible)
        }
    }

    private fun applyVisibility(showIds: List<String>, hideIds: List<String>) {
        showIds.forEach { setObjectVisibility(it, true) }
        hideIds.forEach { setObjectVisibility(it, false) }
    }

    private fun snapshot(): Map<String, Any?> = mapOf(
        "objects" to currentObjects.toList(),
        "draggingId" to draggingId,
        "stepIndex" to stepIndex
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

    companion object {
        private fun parseSteps(params: JsonObject): List<StepRule> {
            val arr = params["steps"] as? JsonArray ?: return emptyList()
            return arr.mapNotNull { el ->
                val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                val action = obj["action"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                StepRule(
                    action = action,
                    id = obj["id"]?.jsonPrimitive?.contentOrNull,
                    item = obj["item"]?.jsonPrimitive?.contentOrNull,
                    to = obj["to"]?.jsonPrimitive?.contentOrNull,
                    showIds = (obj["show"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList(),
                    hideIds = (obj["hide"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList(),
                    hideItemOnDrop = obj["hideItemOnDrop"]?.jsonPrimitive?.booleanOrNull ?: false,
                    minDistance = obj["minDistance"]?.jsonPrimitive?.floatOrNull ?: 0.15f
                )
            }
        }

        private fun parseDraggableIds(puzzle: Puzzle, objects: List<SceneObject>): Set<String> {
            val fromParams = (puzzle.params["draggableIds"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?.toSet()
            if (!fromParams.isNullOrEmpty()) return fromParams
            return objects.filter { it.shape != "box" && it.shape != "rect" }.map { it.id }.toSet()
        }
    }
}
