package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.domain.sensors.ObserveAccelerometer
import com.mindtwist.game.domain.sensors.rememberAccelerometerAvailable
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.SkyBlue
import com.mindtwist.game.ui.theme.SunnyYellow
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.roundToInt
import kotlin.math.sqrt

class TiltFlipHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val direction: String =
        (puzzle.params["direction"] as? JsonPrimitive)?.contentOrNull ?: "upside_down"
    private val targetAngle: Float =
        (puzzle.params["angle"] as? JsonPrimitive)?.floatOrNull
            ?: if (direction == "upside_down") 135f else 45f

    private var solved = false

    override fun onGesture(event: GestureEvent): PuzzleResult {
        if (solved) return PuzzleResult.Correct(puzzle.successMessage)

        return when (event) {
            is GestureEvent.TiltSample -> {
                val g = sqrt(event.ax * event.ax + event.ay * event.ay + event.az * event.az)
                    .coerceAtLeast(0.1f)
                val angleDeg = when (direction) {
                    "left" -> Math.toDegrees(asin((event.ax / g).coerceIn(-1f, 1f).toDouble())).toFloat()
                    "right" -> Math.toDegrees(asin((-event.ax / g).coerceIn(-1f, 1f).toDouble())).toFloat()
                    else -> Math.toDegrees(acos((event.ay / g).coerceIn(-1f, 1f).toDouble())).toFloat()
                }
                if (angleDeg >= targetAngle) {
                    solved = true
                    PuzzleResult.Correct(puzzle.successMessage)
                } else {
                    PuzzleResult.Progress(mapOf("angleDeg" to angleDeg))
                }
            }
            is GestureEvent.Tap -> {
                if (event.targetId == FALLBACK_TILT_ID) {
                    solved = true
                    PuzzleResult.Correct(puzzle.successMessage)
                } else {
                    PuzzleResult.Progress()
                }
            }
            else -> PuzzleResult.Progress()
        }
    }

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        val hasSensor = rememberAccelerometerAvailable()
        val angleDeg = progressState["angleDeg"] as? Float ?: 0f

        ObserveAccelerometer(enabled = hasSensor) { ax, ay, az, _ ->
            onGesture(GestureEvent.TiltSample(ax, ay, az))
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Canvas(modifier = Modifier.size(160.dp)) {
                val r = size.minDimension * 0.42f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(SunnyYellow.copy(alpha = 0.25f), radius = r, center = c)
                drawCircle(InkDark, radius = r, center = c, style = Stroke(6f))
                // Upright vs current angle indicator
                val rad = Math.toRadians((angleDeg - 90f).toDouble())
                val end = Offset(
                    c.x + (r * 0.78f * kotlin.math.cos(rad)).toFloat(),
                    c.y + (r * 0.78f * kotlin.math.sin(rad)).toFloat()
                )
                drawLine(SkyBlue, c, end, strokeWidth = 10f, cap = StrokeCap.Round)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Tilt: ${angleDeg.roundToInt()}° / ${targetAngle.roundToInt()}°",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (!hasSensor) {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { onGesture(GestureEvent.Tap(FALLBACK_TILT_ID)) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Simulate Tilt/Flip (No Sensor)")
                }
            }
        }
    }

    companion object {
        const val FALLBACK_TILT_ID = "fallback_tilt"
    }
}
