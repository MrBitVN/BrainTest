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
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class MergeHandler(private val puzzle: Puzzle) : InteractionHandler {

    private data class Recipe(
        val a: String,
        val b: String,
        val resultId: String,
        val label: String,
        val shape: String,
        val colorHex: String?
    )

    private val initialObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val currentObjects: MutableList<SceneObject> = initialObjects.toMutableList()
    private val homePositions: MutableMap<String, Pair<Float, Float>> =
        initialObjects.associate { it.id to (it.x to it.y) }.toMutableMap()

    private val recipes: List<Recipe> = parseRecipes(puzzle.params)
    private val answerId: String = (puzzle.answer as? JsonPrimitive)?.contentOrNull ?: ""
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
                handleMergeDrop(event.itemId, event.nx, event.ny)
            }
            else -> PuzzleResult.Progress(snapshot())
        }
    }

    private fun handleMergeDrop(itemId: String, nx: Float, ny: Float): PuzzleResult {
        val target = DragEngine.findDropTarget(currentObjects, itemId, nx, ny)
        if (target == null) {
            snapBack(itemId)
            return PuzzleResult.Progress(snapshot())
        }

        val recipe = recipes.firstOrNull {
            (it.a == itemId && it.b == target.id) || (it.b == itemId && it.a == target.id)
        }

        if (recipe == null) {
            snapBack(itemId)
            return PuzzleResult.Wrong("Those two don't combine!")
        }

        // Hide both ingredients and show/spawn merged result at target position
        setVisibility(itemId, false)
        setVisibility(target.id, false)

        val existingIdx = currentObjects.indexOfFirst { it.id == recipe.resultId }
        if (existingIdx >= 0) {
            currentObjects[existingIdx] = currentObjects[existingIdx].copy(
                x = target.x,
                y = target.y,
                visible = true
            )
        } else {
            currentObjects.add(
                SceneObject(
                    id = recipe.resultId,
                    x = target.x,
                    y = target.y,
                    width = 0.26f,
                    height = 0.20f,
                    shape = recipe.shape,
                    label = recipe.label,
                    colorHex = recipe.colorHex,
                    visible = true,
                    zOrder = target.zOrder + 1
                )
            )
        }
        homePositions[recipe.resultId] = target.x to target.y

        return if (recipe.resultId == answerId) {
            PuzzleResult.Correct(puzzle.successMessage)
        } else {
            PuzzleResult.Progress(snapshot())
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

    companion object {
        private fun parseRecipes(params: JsonObject): List<Recipe> {
            val arr = params["recipes"] as? JsonArray ?: return emptyList()
            return arr.mapNotNull { el ->
                val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                val a = obj["a"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val b = obj["b"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val result = obj["result"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                Recipe(
                    a = a,
                    b = b,
                    resultId = result,
                    label = obj["label"]?.jsonPrimitive?.contentOrNull ?: result,
                    shape = obj["shape"]?.jsonPrimitive?.contentOrNull ?: "circle",
                    colorHex = obj["colorHex"]?.jsonPrimitive?.contentOrNull
                )
            }
        }
    }
}
