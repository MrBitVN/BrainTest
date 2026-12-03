package com.mindtwist.game.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.MintGreen
import com.mindtwist.game.ui.theme.SkyBlue
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.theme.TwistOrange
import kotlin.math.roundToInt

@Composable
fun SceneObjectLayer(
    objects: List<SceneObject>,
    highlightedIds: Set<String> = emptySet(),
    badges: Map<String, String> = emptyMap(),
    progressRings: Map<String, Float> = emptyMap(),
    onTapNormalized: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (onTapNormalized != null) {
                    Modifier.pointerInput(objects) {
                        detectTapGestures { offset ->
                            val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onTapNormalized(nx, ny)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        objects.filter { it.visible }.sortedBy { it.zOrder }.forEach { obj ->
            val objW = obj.width * widthPx
            val objH = obj.height * heightPx
            val leftPx = (obj.x * widthPx) - objW / 2f
            val topPx = (obj.y * heightPx) - objH / 2f

            val objWdp = with(density) { objW.toDp() }
            val objHdp = with(density) { objH.toDp() }

            val isHighlighted = obj.id in highlightedIds
            val ringProgress = progressRings[obj.id] ?: 0f
            val badgeText = badges[obj.id]

            var appeared by remember(obj.id) { mutableStateOf(false) }
            LaunchedEffect(obj.id) { appeared = true }
            val scale by animateFloatAsState(
                targetValue = if (appeared) 1f else 0.75f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "scene_obj_scale"
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                    .size(width = objWdp, height = objHdp)
                    .scale(scale),
                contentAlignment = Alignment.Center
            ) {
                SceneObjectVector(
                    obj = obj,
                    isHighlighted = isHighlighted,
                    ringProgress = ringProgress,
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
                if (!badgeText.isNullOrBlank()) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = TwistOrange,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
        }
    }
}

@Composable
fun SceneObjectVector(
    obj: SceneObject,
    isHighlighted: Boolean = false,
    ringProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    val fillColor = parseHexColor(obj.colorHex) ?: when (obj.shape) {
        "sun", "star", "bulb" -> SunnyYellow
        "cloud", "water", "ice" -> SkyBlue
        "leaf", "tree", "apple_green" -> MintGreen
        "egg", "rock" -> Color(0xFFEDE7DC)
        else -> TwistOrange.copy(alpha = 0.85f)
    }
    val strokeColor = if (isHighlighted) MintGreen else InkDark
    val strokeWidth = if (isHighlighted) 7f else 4.5f

    CartoonSprite(
        obj = obj,
        fillColor = fillColor,
        strokeColor = strokeColor,
        strokeWidth = strokeWidth,
        ringProgress = ringProgress,
        modifier = modifier
    )
}

private fun parseHexColor(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrNull()
}
