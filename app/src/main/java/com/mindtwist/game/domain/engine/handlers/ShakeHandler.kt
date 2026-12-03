package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.domain.sensors.ObserveAccelerometer
import com.mindtwist.game.domain.sensors.rememberAccelerometerAvailable
import com.mindtwist.game.ui.components.StickFigureIllustration
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.math.abs
import kotlin.math.sqrt

class ShakeHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val threshold: Float =
        (puzzle.params["threshold"] as? JsonPrimitive)?.floatOrNull ?: 12.0f
    private val requiredShakes: Int =
        (puzzle.params["shakes"] as? JsonPrimitive)?.intOrNull?.coerceAtLeast(1) ?: 2
    private val debounceMs: Long =
        (puzzle.params["debounceMs"] as? JsonPrimitive)?.longOrNull ?: 300L

    private var shakeCount = 0
    private var lastShakeMs = 0L
    private var solved = false

    override fun onGesture(event: GestureEvent): PuzzleResult {
        if (solved) return PuzzleResult.Correct(puzzle.successMessage)

        return when (event) {
            is GestureEvent.ShakeSample -> {
                val total = sqrt(event.ax * event.ax + event.ay * event.ay + event.az * event.az)
                val net = abs(total - 9.81f)
                if (net >= threshold && (event.timestampMs - lastShakeMs) >= debounceMs) {
                    lastShakeMs = event.timestampMs
                    shakeCount++
                    if (shakeCount >= requiredShakes) {
                        solved = true
                        PuzzleResult.Correct(puzzle.successMessage)
                    } else {
                        PuzzleResult.Progress(snapshot(net))
                    }
                } else {
                    PuzzleResult.Progress(snapshot(net))
                }
            }
            is GestureEvent.Tap -> {
                if (event.targetId == FALLBACK_SHAKE_ID) {
                    solved = true
                    PuzzleResult.Correct(puzzle.successMessage)
                } else {
                    PuzzleResult.Progress(snapshot(0f))
                }
            }
            else -> PuzzleResult.Progress(snapshot(0f))
        }
    }

    private fun snapshot(netAccel: Float): Map<String, Any?> = mapOf(
        "shakes" to shakeCount,
        "required" to requiredShakes,
        "netAccel" to netAccel
    )

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        val hasSensor = rememberAccelerometerAvailable()
        val shakes = progressState["shakes"] as? Int ?: 0
        val illustration = (puzzle.assets["illustration"] as? JsonPrimitive)?.contentOrNull

        ObserveAccelerometer(enabled = hasSensor) { ax, ay, az, ts ->
            onGesture(GestureEvent.ShakeSample(ax, ay, az, ts))
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            StickFigureIllustration(
                key = illustration,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            LinearProgressIndicator(
                progress = { (shakes.toFloat() / requiredShakes).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(10.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Shakes: $shakes / $requiredShakes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (!hasSensor) {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { onGesture(GestureEvent.Tap(FALLBACK_SHAKE_ID)) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Simulate Shake (No Sensor)")
                }
            }
        }
    }

    companion object {
        const val FALLBACK_SHAKE_ID = "fallback_shake"
    }
}
