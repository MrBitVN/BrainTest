package com.mindtwist.game.domain.engine.handlers

import android.view.Choreographer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.SpriteAssetCache
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.MintGreen
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.theme.TwistOrange
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

class RealtimeCatchHandler(private val puzzle: Puzzle) : InteractionHandler {

    data class FallingItem(
        val id: Int,
        val x: Float,
        val y: Float,
        val speed: Float,
        val isDecoy: Boolean
    )

    private val mode: String =
        (puzzle.params["mode"] as? JsonPrimitive)?.contentOrNull ?: "basket"
    private val targetCatches: Int =
        (puzzle.params["targetCatches"] as? JsonPrimitive)?.intOrNull?.coerceAtLeast(1) ?: 5
    private val timeLimitSec: Float =
        (puzzle.params["timeLimit"] as? JsonPrimitive)?.floatOrNull ?: 15f
    private val hasDecoys: Boolean =
        (puzzle.params["hasDecoys"] as? JsonPrimitive)?.booleanOrNull ?: false

    override val handlesQuestionHeader: Boolean
        get() = mode == "tap_apples"

    private var basketX: Float = 0.5f
    private var catches: Int = 0
    private var timeLeft: Float = timeLimitSec
    private var spawnTimer: Float = 0f
    private var nextId: Int = 1
    private val items = mutableListOf<FallingItem>()
    private var solved = false

    override fun onGesture(event: GestureEvent): PuzzleResult {
        if (solved) return PuzzleResult.Correct(puzzle.successMessage)

        return when (event) {
            is GestureEvent.BasketMove -> {
                basketX = event.nx.coerceIn(0.12f, 0.88f)
                PuzzleResult.Progress(snapshot())
            }
            is GestureEvent.TapAt -> {
                if (mode != "tap_apples") return PuzzleResult.Progress(snapshot())
                val hitIdx = items.indexOfFirst { hypot(it.x - event.nx, it.y - event.ny) <= 0.14f }
                if (hitIdx >= 0) {
                    items.removeAt(hitIdx)
                    catches++
                    if (catches >= targetCatches) {
                        solved = true
                        return PuzzleResult.Correct(puzzle.successMessage)
                    }
                }
                PuzzleResult.Progress(snapshot())
            }
            is GestureEvent.FrameTick -> {
                val dt = event.dtSeconds.coerceIn(0f, 0.05f)
                timeLeft -= dt
                if (timeLeft <= 0f) {
                    catches = 0
                    timeLeft = timeLimitSec
                    items.clear()
                    spawnTimer = 0f
                    return PuzzleResult.Wrong("Time's up! Try again.")
                }

                spawnTimer -= dt
                if (spawnTimer <= 0f) {
                    spawnTimer = if (mode == "tap_apples") 0.85f else 0.75f
                    val isDecoy = hasDecoys && (nextId % 3 == 0)
                    items.add(
                        FallingItem(
                            id = nextId++,
                            x = Random.nextFloat() * 0.72f + 0.14f,
                            y = 0.06f,
                            speed = if (mode == "tap_apples") 0.30f else 0.36f + Random.nextFloat() * 0.14f,
                            isDecoy = isDecoy
                        )
                    )
                }

                var hitDecoy = false
                val iter = items.listIterator()
                while (iter.hasNext()) {
                    val item = iter.next()
                    val newY = item.y + item.speed * dt
                    if (mode == "basket" && newY in 0.80f..0.91f && abs(item.x - basketX) <= 0.14f) {
                        iter.remove()
                        if (item.isDecoy) {
                            hitDecoy = true
                            catches = (catches - 1).coerceAtLeast(0)
                        } else {
                            catches++
                            if (catches >= targetCatches) {
                                solved = true
                                return PuzzleResult.Correct(puzzle.successMessage)
                            }
                        }
                    } else if (newY > 1.05f) {
                        iter.remove()
                    } else {
                        iter.set(item.copy(y = newY))
                    }
                }

                if (hitDecoy) PuzzleResult.Wrong("Watch out for bombs!") else PuzzleResult.Progress(snapshot())
            }
            else -> PuzzleResult.Progress(snapshot())
        }
    }

    private fun snapshot(): Map<String, Any?> = mapOf(
        "basketX" to basketX,
        "catches" to catches,
        "timeLeft" to timeLeft,
        "items" to items.toList()
    )

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, puzzle.id) {
            var running = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            var lastNanos = 0L

            val callback = object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    if (!running) return
                    if (lastNanos != 0L) {
                        val dt = (frameTimeNanos - lastNanos) / 1_000_000_000f
                        onGesture(GestureEvent.FrameTick(dt))
                    }
                    lastNanos = frameTimeNanos
                    Choreographer.getInstance().postFrameCallback(this)
                }
            }
            if (running) Choreographer.getInstance().postFrameCallback(callback)

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        if (!running) {
                            running = true; lastNanos = 0L
                            Choreographer.getInstance().postFrameCallback(callback)
                        }
                    }
                    Lifecycle.Event.ON_PAUSE -> {
                        running = false
                        Choreographer.getInstance().removeFrameCallback(callback)
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                running = false
                lifecycleOwner.lifecycle.removeObserver(observer)
                Choreographer.getInstance().removeFrameCallback(callback)
            }
        }

        val currentBasketX = progressState["basketX"] as? Float ?: 0.5f
        val currentCatches = progressState["catches"] as? Int ?: 0
        val currentTime = progressState["timeLeft"] as? Float ?: timeLimitSec
        @Suppress("UNCHECKED_CAST")
        val currentItems = progressState["items"] as? List<FallingItem> ?: emptyList()

        val context = LocalContext.current
        val appleBitmap = remember { SpriteAssetCache.getOrLoad(context, "apple") }
        val density = LocalDensity.current

        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .then(
                    if (mode == "tap_apples") {
                        Modifier.pointerInput(puzzle.id) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onGesture(GestureEvent.TapAt(nx, ny))
                            }
                        }
                    } else {
                        Modifier.pointerInput(puzzle.id) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onGesture(GestureEvent.BasketMove(nx))
                            }
                        }
                    }
                )
        ) {
            val wPx = with(density) { maxWidth.toPx() }
            val hPx = with(density) { maxHeight.toPx() }

            if (mode == "tap_apples") {
                val remaining = (targetCatches - currentCatches).coerceAtLeast(0)
                Text(
                    text = "Catch $remaining Falling Apples!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                )

                currentItems.forEach { item ->
                    val sizePx = wPx * 0.16f
                    val sizeDp = with(density) { sizePx.toDp() }
                    val lx = (item.x * wPx - sizePx / 2f).roundToInt()
                    val ty = (item.y * hPx - sizePx / 2f).roundToInt()
                    if (appleBitmap != null) {
                        Image(
                            bitmap = appleBitmap,
                            contentDescription = "Apple",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .offset { IntOffset(lx, ty) }
                                .size(sizeDp)
                        )
                    }
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    currentItems.forEach { item ->
                        val cx = item.x * w
                        val cy = item.y * h
                        val r = w * 0.045f
                        drawCircle(if (item.isDecoy) Color(0xFF37474F) else SunnyYellow, r, Offset(cx, cy))
                        drawCircle(InkDark, r, Offset(cx, cy), style = Stroke(4f))
                    }
                    val basketW = w * 0.24f
                    val basketH = h * 0.07f
                    val left = (currentBasketX * w) - basketW / 2f
                    val top = h * 0.85f
                    drawRoundRect(TwistOrange, Offset(left, top), Size(basketW, basketH), CornerRadius(18f, 18f))
                    drawRoundRect(InkDark, Offset(left, top), Size(basketW, basketH), CornerRadius(18f, 18f), style = Stroke(5f))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Caught: $currentCatches / $targetCatches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MintGreen)
                    Text("${currentTime.toInt().coerceAtLeast(0)}s", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkDark)
                }
            }
        }
    }
}
