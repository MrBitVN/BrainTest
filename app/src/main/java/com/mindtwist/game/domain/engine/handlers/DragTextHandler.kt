package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.DraggableSceneLayer
import com.mindtwist.game.ui.components.SceneObjectLayer
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.theme.TwistOrange
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

class DragTextHandler(private val puzzle: Puzzle) : InteractionHandler {

    override val handlesQuestionHeader: Boolean = true

    private val initialObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val currentObjects: MutableList<SceneObject> = initialObjects.toMutableList()
    private val mode: String =
        (puzzle.params["mode"] as? JsonPrimitive)?.contentOrNull ?: "word_to_object"
    private val draggableWords: Set<String> =
        (puzzle.params["draggableWords"] as? JsonArray)
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.lowercase() }
            ?.toSet()
            ?: emptySet()

    private val effectWord: String =
        (puzzle.params["effect"] as? JsonObject)?.get("word")?.jsonPrimitive?.contentOrNull ?: ""
    private val effectTarget: String =
        (puzzle.params["effect"] as? JsonObject)?.get("target")?.jsonPrimitive?.contentOrNull
            ?: (puzzle.answer as? JsonPrimitive)?.contentOrNull
            ?: ""

    private fun matchesTarget(id: String): Boolean {
        return if (effectTarget.endsWith("*")) {
            id.startsWith(effectTarget.dropLast(1), ignoreCase = true)
        } else {
            id.equals(effectTarget, ignoreCase = true)
        }
    }

    override fun onGesture(event: GestureEvent): PuzzleResult {
        if (mode == "object_to_word") {
            return when (event) {
                is GestureEvent.DragTextDrop -> {
                    val clean = event.word.trim()
                    if (matchesTarget(clean)) {
                        PuzzleResult.Correct(puzzle.successMessage)
                    } else {
                        PuzzleResult.Wrong("Feed the cat with the right food!")
                    }
                }
                is GestureEvent.Tap -> PuzzleResult.Wrong("Try dragging the food to the word \"cat\"!")
                else -> PuzzleResult.Progress()
            }
        }

        if (event !is GestureEvent.DragTextDrop) {
            return PuzzleResult.Progress()
        }
        val hit = SceneObject.hitTest(currentObjects, event.nx, event.ny)
            ?: return PuzzleResult.Progress()

        val cleanWord = event.word.trim().trimEnd('.', ',', '!', '?')
        return if (cleanWord.equals(effectWord, ignoreCase = true) && matchesTarget(hit.id)) {
            PuzzleResult.Correct(puzzle.successMessage)
        } else {
            PuzzleResult.Wrong("That word doesn't do anything there!")
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        val tokens = remember(puzzle.id) { puzzle.question.split(" ") }
        var sceneRootOrigin by remember { mutableStateOf(Offset.Zero) }
        var sceneSize by remember { mutableStateOf(IntSize(1, 1)) }
        var draggedWord by remember { mutableStateOf<String?>(null) }
        var dragRootPos by remember { mutableStateOf(Offset.Zero) }
        var containerRootOrigin by remember { mutableStateOf(Offset.Zero) }
        var targetWordBounds by remember { mutableStateOf<Rect?>(null) }
        var draggedObjectId by remember { mutableStateOf<String?>(null) }

        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    containerRootOrigin = coords.positionInRoot()
                }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SunnyYellow.copy(alpha = 0.22f)
                    )
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tokens.forEach { token ->
                            val clean = token.trim().trimEnd('.', ',', '!', '?').lowercase()
                            val isDraggable = mode != "object_to_word" && clean in draggableWords
                            val isDropTargetWord = mode == "object_to_word" && clean.equals(effectWord, ignoreCase = true)
                            if (isDraggable) {
                                var chipCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TwistOrange.copy(alpha = 0.16f),
                                    border = BorderStroke(1.5.dp, TwistOrange),
                                    modifier = Modifier
                                        .onGloballyPositioned { chipCoords = it }
                                        .pointerInput(token) {
                                            detectDragGestures(
                                                onDragStart = { localOffset ->
                                                    val root = chipCoords?.positionInRoot() ?: Offset.Zero
                                                    draggedWord = token
                                                    dragRootPos = root + localOffset
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragRootPos += dragAmount
                                                },
                                                onDragEnd = {
                                                    val w = sceneSize.width.coerceAtLeast(1).toFloat()
                                                    val h = sceneSize.height.coerceAtLeast(1).toFloat()
                                                    val nx = ((dragRootPos.x - sceneRootOrigin.x) / w).coerceIn(0f, 1f)
                                                    val ny = ((dragRootPos.y - sceneRootOrigin.y) / h).coerceIn(0f, 1f)
                                                    val word = draggedWord
                                                    draggedWord = null
                                                    if (word != null) {
                                                        onGesture(GestureEvent.DragTextDrop(word, nx, ny))
                                                    }
                                                },
                                                onDragCancel = { draggedWord = null }
                                            )
                                        }
                                ) {
                                    Text(
                                        text = token,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = InkDark,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = token,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark,
                                    modifier = Modifier
                                        .then(
                                            if (isDropTargetWord) {
                                                Modifier.onGloballyPositioned { coords ->
                                                    targetWordBounds = coords.boundsInRoot()
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            sceneRootOrigin = coords.positionInRoot()
                            sceneSize = coords.size
                        }
                ) {
                    if (mode == "object_to_word") {
                        DraggableSceneLayer(
                            objects = currentObjects,
                            draggableIds = currentObjects.map { it.id }.toSet(),
                            draggingId = draggedObjectId,
                            onDragStart = { id, nx, ny ->
                                draggedObjectId = id
                                dragRootPos = Offset(
                                    sceneRootOrigin.x + nx * sceneSize.width,
                                    sceneRootOrigin.y + ny * sceneSize.height
                                )
                            },
                            onDragMove = { _, nx, ny ->
                                dragRootPos = Offset(
                                    sceneRootOrigin.x + nx * sceneSize.width,
                                    sceneRootOrigin.y + ny * sceneSize.height
                                )
                            },
                            onDragEnd = { id, nx, ny ->
                                draggedObjectId = null
                                val dropPos = Offset(
                                    sceneRootOrigin.x + nx * sceneSize.width,
                                    sceneRootOrigin.y + ny * sceneSize.height
                                )
                                val rect = targetWordBounds?.inflate(48f)
                                if (ny <= 0.15f || (rect != null && rect.contains(dropPos))) {
                                    onGesture(GestureEvent.DragTextDrop(id, nx, ny))
                                }
                            },
                            onTap = { id, _, _ -> onGesture(GestureEvent.Tap(id)) },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        SceneObjectLayer(
                            objects = currentObjects,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            if (draggedWord != null) {
                val localPos = dragRootPos - containerRootOrigin
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TwistOrange,
                    shadowElevation = 6.dp,
                    modifier = Modifier.offset {
                        IntOffset((localPos.x - 40f).roundToInt(), (localPos.y - 30f).roundToInt())
                    }
                ) {
                    Text(
                        text = draggedWord ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
