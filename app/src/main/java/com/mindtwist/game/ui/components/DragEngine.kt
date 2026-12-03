package com.mindtwist.game.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.ui.theme.InkDark
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Shared resolution-independent drag & drop engine utilities (0f..1f normalized coordinates).
 */
object DragEngine {
    fun clampPosition(obj: SceneObject, nx: Float, ny: Float): Pair<Float, Float> {
        val minX = (obj.width / 2f).coerceIn(0.05f, 0.45f)
        val maxX = (1f - minX).coerceAtLeast(minX)
        val minY = (obj.height / 2f).coerceIn(0.05f, 0.45f)
        val maxY = (1f - minY).coerceAtLeast(minY)
        return nx.coerceIn(minX, maxX) to ny.coerceIn(minY, maxY)
    }

    fun findDropTarget(
        objects: List<SceneObject>,
        draggedId: String,
        nx: Float,
        ny: Float,
        extraRadius: Float = 0.05f
    ): SceneObject? {
        return objects
            .filter { it.visible && it.id != draggedId }
            .sortedByDescending { it.zOrder }
            .firstOrNull { target ->
                val halfW = target.width / 2f + extraRadius
                val halfH = target.height / 2f + extraRadius
                nx in (target.x - halfW)..(target.x + halfW) &&
                    ny in (target.y - halfH)..(target.y + halfH)
            }
    }

    fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float =
        hypot(x1 - x2, y1 - y2)
}

/**
 * Shared 60-120fps draggable + tappable scene layer:
 * - Tracks drag offset locally via graphicsLayer (zero parent recomposition during drag)
 * - Pickup scale (1.08x) while dragging
 * - Spring snap-back animation when dropped on invalid zones
 * - Single-pointer lock (multi-touch safe) & screen-edge clamping
 */
@Composable
fun DraggableSceneLayer(
    objects: List<SceneObject>,
    draggableIds: Set<String>,
    draggingId: String? = null,
    highlightedIds: Set<String> = emptySet(),
    onDragStart: (String, Float, Float) -> Unit,
    onDragMove: (String, Float, Float) -> Unit,
    onDragEnd: (String, Float, Float) -> Unit,
    onTap: ((String, Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var localDragId by remember { mutableStateOf<String?>(null) }
    var localDragDeltaPx by remember { mutableStateOf(Offset.Zero) }
    val latestObjects by rememberUpdatedState(objects)
    val latestDraggableIds by rememberUpdatedState(draggableIds)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnTap by rememberUpdatedState(onTap)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val activePointer: PointerId = down.id
                    val w = size.width.coerceAtLeast(1).toFloat()
                    val h = size.height.coerceAtLeast(1).toFloat()
                    val startNx = (down.position.x / w).coerceIn(0f, 1f)
                    val startNy = (down.position.y / h).coerceIn(0f, 1f)
                    val hit = SceneObject.hitTest(latestObjects, startNx, startNy) ?: return@awaitEachGesture

                    if (hit.id !in latestDraggableIds) {
                        var upPos = down.position
                        var cancelled = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == activePointer } ?: break
                            if (!change.pressed) {
                                upPos = change.position
                                break
                            }
                            if (hypot(change.position.x - down.position.x, change.position.y - down.position.y) > 24f) {
                                cancelled = true
                            }
                        }
                        if (!cancelled) {
                            val nx = (upPos.x / w).coerceIn(0f, 1f)
                            val ny = (upPos.y / h).coerceIn(0f, 1f)
                            latestOnTap?.invoke(hit.id, nx, ny)
                        }
                        return@awaitEachGesture
                    }

                    var isDragging = false
                    var lastClampedNx = hit.x
                    var lastClampedNy = hit.y

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == activePointer } ?: break

                        if (!isDragging && hypot(change.position.x - down.position.x, change.position.y - down.position.y) > 10f) {
                            isDragging = true
                            localDragId = hit.id
                            localDragDeltaPx = Offset.Zero
                            latestOnDragStart(hit.id, startNx, startNy)
                        }

                        if (isDragging) {
                            change.consume()
                            val deltaX = change.position.x - down.position.x
                            val deltaY = change.position.y - down.position.y
                            val rawNx = hit.x + (deltaX / w)
                            val rawNy = hit.y + (deltaY / h)
                            val (cx, cy) = DragEngine.clampPosition(hit, rawNx, rawNy)
                            lastClampedNx = cx
                            lastClampedNy = cy
                            localDragDeltaPx = Offset((cx - hit.x) * w, (cy - hit.y) * h)
                        }

                        if (!change.pressed) {
                            break
                        }
                    }

                    if (isDragging) {
                        localDragId = null
                        localDragDeltaPx = Offset.Zero
                        latestOnDragMove(hit.id, lastClampedNx, lastClampedNy)
                        latestOnDragEnd(hit.id, lastClampedNx, lastClampedNy)
                    } else {
                        latestOnTap?.invoke(hit.id, startNx, startNy)
                    }
                }
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val activeDrag = localDragId ?: draggingId

        val ordered = objects
            .filter { it.visible }
            .sortedBy { it.zOrder }

        ordered.forEach { obj ->
            key(obj.id) {
                val isBeingDragged = obj.id == activeDrag
                val animX by animateFloatAsState(
                    targetValue = obj.x,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "drag_snap_x_${obj.id}"
                )
                val animY by animateFloatAsState(
                    targetValue = obj.y,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "drag_snap_y_${obj.id}"
                )
                val dragScale by animateFloatAsState(
                    targetValue = if (isBeingDragged) 1.08f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "drag_scale_${obj.id}"
                )

                val drawX = if (isBeingDragged) obj.x else animX
                val drawY = if (isBeingDragged) obj.y else animY
                val objW = obj.width * widthPx
                val objH = obj.height * heightPx
                val leftPx = (drawX * widthPx) - objW / 2f
                val topPx = (drawY * heightPx) - objH / 2f

                val objWdp = with(density) { objW.toDp() }
                val objHdp = with(density) { objH.toDp() }

                Box(
                    modifier = Modifier
                        .zIndex(if (isBeingDragged) 100f else obj.zOrder.toFloat())
                        .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                        .graphicsLayer {
                            if (obj.id == localDragId) {
                                translationX = localDragDeltaPx.x
                                translationY = localDragDeltaPx.y
                            }
                            scaleX = dragScale
                            scaleY = dragScale
                        }
                        .size(width = objWdp, height = objHdp),
                    contentAlignment = Alignment.Center
                ) {
                    SceneObjectVector(
                        obj = obj,
                        isHighlighted = obj.id in highlightedIds || isBeingDragged,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!obj.label.isNullOrBlank() && shouldRenderObjectLabel(obj.shape)) {
                        Text(
                            text = obj.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = InkDark,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
