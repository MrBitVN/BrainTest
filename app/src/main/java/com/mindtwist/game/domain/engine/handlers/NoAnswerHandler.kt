package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.CartoonCounterControl
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.MintGreen
import com.mindtwist.game.ui.theme.SkyBlue
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.theme.TwistOrange
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class NoAnswerHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val expectedAction: String =
        (puzzle.answer as? JsonPrimitive)?.contentOrNull ?: NO_DIFFERENCES_ID

    override fun onGesture(event: GestureEvent): PuzzleResult {
        return when (event) {
            is GestureEvent.Tap -> {
                if (event.targetId == expectedAction || event.targetId == NO_DIFFERENCES_ID) {
                    PuzzleResult.Correct(puzzle.successMessage)
                } else {
                    PuzzleResult.Wrong("Look closer — are there really any differences?")
                }
            }
            is GestureEvent.SubmitNumber -> {
                if (event.rawNumber.trim() == "0") {
                    PuzzleResult.Correct(puzzle.successMessage)
                } else {
                    PuzzleResult.Wrong("Are you sure? Count again!")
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
        var diffCount by rememberSaveable(puzzle.id) { mutableIntStateOf(0) }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LighthousePaintingCard(
                    onClick = { onGesture(GestureEvent.Tap("image_a")) },
                    modifier = Modifier.weight(1f)
                )
                LighthousePaintingCard(
                    onClick = { onGesture(GestureEvent.Tap("image_b")) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            CartoonCounterControl(
                value = diffCount,
                onValueChange = { diffCount = it },
                onSubmit = { onGesture(GestureEvent.SubmitNumber(diffCount.toString())) }
            )
        }
    }

    companion object {
        const val NO_DIFFERENCES_ID = "no_differences"
    }
}

@Composable
private fun LighthousePaintingCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .aspectRatio(0.85f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(5.dp, Color(0xFF8D6E63)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        ) {
            val w = size.width
            val h = size.height
            // Sea & grass
            drawRect(SkyBlue.copy(alpha = 0.45f), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
            drawRect(MintGreen, Offset(0f, h * 0.65f), Size(w * 0.55f, h * 0.14f))
            // Sun
            drawCircle(SunnyYellow, radius = w * 0.11f, center = Offset(w * 0.22f, h * 0.20f))
            // Lighthouse tower
            val tower = Path().apply {
                moveTo(w * 0.36f, h * 0.65f)
                lineTo(w * 0.42f, h * 0.28f)
                lineTo(w * 0.56f, h * 0.28f)
                lineTo(w * 0.62f, h * 0.65f)
                close()
            }
            drawPath(tower, Color.White)
            drawPath(tower, InkDark, style = Stroke(3.5f))
            drawRect(TwistOrange, Offset(w * 0.41f, h * 0.40f), Size(w * 0.16f, h * 0.10f))
            drawCircle(SunnyYellow, radius = w * 0.08f, center = Offset(w * 0.49f, h * 0.22f))
            // Tree
            drawCircle(MintGreen, radius = w * 0.12f, center = Offset(w * 0.18f, h * 0.56f))
            // Bird V
            drawLine(InkDark, Offset(w * 0.68f, h * 0.22f), Offset(w * 0.74f, h * 0.26f), 3f, StrokeCap.Round)
            drawLine(InkDark, Offset(w * 0.74f, h * 0.26f), Offset(w * 0.80f, h * 0.22f), 3f, StrokeCap.Round)
        }
    }
}
