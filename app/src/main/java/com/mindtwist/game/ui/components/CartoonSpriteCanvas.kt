package com.mindtwist.game.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.MintGreen
import com.mindtwist.game.ui.theme.SkyBlue
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.theme.TwistOrange
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

object SpriteAssetCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()
    private val missing = ConcurrentHashMap.newKeySet<String>()
    private val preloaded = AtomicBoolean(false)

    fun preloadAllAsync(context: Context) {
        if (!preloaded.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val files = runCatching { appContext.assets.list("sprites") }.getOrNull().orEmpty()
            files.forEach { file ->
                if (file.endsWith(".png", ignoreCase = true)) {
                    val key = file.removeSuffix(".png").lowercase()
                    getOrLoad(appContext, key)
                }
            }
        }
    }

    fun getOrLoad(context: Context, shape: String): ImageBitmap? {
        val key = shape.lowercase()
        cache[key]?.let { return it }
        if (key in missing) return null
        val loaded = runCatching {
            context.assets.open("sprites/$key.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        if (loaded != null) {
            cache[key] = loaded
        } else {
            missing.add(key)
        }
        return loaded
    }
}

private val TEXT_SHAPE_TYPES = setOf("box", "rect", "button", "circle", "line_zone", "chalkboard", "slider_knob")

fun shouldRenderObjectLabel(shape: String): Boolean = shape.lowercase() in TEXT_SHAPE_TYPES

private val IDLE_ANIMATED_SHAPES = setOf(
    "lion", "cat", "dog", "owl", "ufo", "balloon", "sun", "flame", "bulb",
    "flower_bloom", "flower_bud", "frog", "rabbit", "fish", "sheep", "cow",
    "bull", "calves", "cloud", "mouse", "sloth", "zebra", "elephant", "brain_mascot"
)

@Composable
fun CartoonSprite(
    obj: SceneObject,
    fillColor: Color,
    strokeColor: Color,
    strokeWidth: Float,
    ringProgress: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val spriteBitmap = remember(obj.shape) {
        SpriteAssetCache.getOrLoad(context, obj.shape)
    }

    val shapeKey = obj.shape.lowercase()
    val hasIdleMotion = shapeKey in IDLE_ANIMATED_SHAPES
    val motionModifier = if (hasIdleMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "idle_${obj.id}")
        val phaseOffset = remember(obj.id) { (obj.id.hashCode() and 0xFF) * 6 }
        val bobY by infiniteTransition.animateFloat(
            initialValue = -2.5f,
            targetValue = 2.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400 + phaseOffset, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bob_${obj.id}"
        )
        val breathe by infiniteTransition.animateFloat(
            initialValue = 0.985f,
            targetValue = 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600 + phaseOffset, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe_${obj.id}"
        )
        modifier.graphicsLayer {
            translationY = bobY
            scaleX = breathe
            scaleY = breathe
        }
    } else {
        modifier
    }

    if (spriteBitmap != null) {
        Box(modifier = motionModifier, contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOval(
                    color = Color.Black.copy(alpha = 0.12f),
                    topLeft = Offset(size.width * 0.16f, size.height * 0.80f),
                    size = Size(size.width * 0.68f, size.height * 0.16f)
                )
            }
            Image(
                bitmap = spriteBitmap,
                contentDescription = obj.label ?: obj.shape,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            if (ringProgress > 0f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sweep = (ringProgress.coerceIn(0f, 1f)) * 360f
                    val pad = 6f
                    drawArc(
                        color = MintGreen,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = Size(size.width - pad * 2, size.height - pad * 2),
                        style = Stroke(width = 10f, cap = StrokeCap.Round)
                    )
                }
            }
        }
        return
    }

    Canvas(modifier = motionModifier) {
        val w = size.width
        val h = size.height

        drawOval(
            color = Color.Black.copy(alpha = 0.12f),
            topLeft = Offset(w * 0.14f, h * 0.84f),
            size = Size(w * 0.72f, h * 0.14f)
        )

        when (obj.shape.lowercase()) {
            "bunting" -> drawBunting(w, h, strokeColor, strokeWidth)
            "pumpkin" -> drawPumpkin(w, h, strokeColor, strokeWidth)
            "outlet" -> drawOutlet(w, h, strokeColor, strokeWidth)
            "gift" -> drawGift(w, h, fillColor, strokeColor, strokeWidth)
            "dice_1" -> drawDice(w, h, pips = 1, strokeColor, strokeWidth)
            "dice_2" -> drawDice(w, h, pips = 2, strokeColor, strokeWidth)
            "curtain" -> drawCurtain(w, h, fillColor, strokeColor, strokeWidth)
            "fish" -> drawFish(w, h, strokeColor, strokeWidth)
            "cheese" -> drawCheese(w, h, strokeColor, strokeWidth)
            "mushroom" -> drawMushroom(w, h, strokeColor, strokeWidth)
            "frog" -> drawFrog(w, h, strokeColor, strokeWidth)
            "rabbit" -> drawRabbit(w, h, strokeColor, strokeWidth)
            "house" -> drawHouse(w, h, strokeColor, strokeWidth)
            "tree" -> drawTree(w, h, strokeColor, strokeWidth)
            "fence" -> drawFence(w, h, strokeColor, strokeWidth)
            "shoe" -> drawShoe(w, h, strokeColor, strokeWidth)
            "guard" -> drawGuard(w, h, strokeColor, strokeWidth)
            "hat" -> drawHat(w, h, strokeColor, strokeWidth)
            "rock", "stone" -> drawRock(w, h, strokeColor, strokeWidth)
            "paper", "paper_a_plus" -> drawPaper(w, h, isAPlus = obj.shape == "paper_a_plus", strokeColor, strokeWidth)
            "scissors" -> drawScissors(w, h, strokeColor, strokeWidth)
            "ufo" -> drawUfo(w, h, strokeColor, strokeWidth)
            "cow", "calf", "calves" -> drawCow(w, h, strokeColor, strokeWidth)
            "bull" -> drawBull(w, h, fillColor, strokeColor, strokeWidth)
            "sheep" -> drawSheep(w, h, fillColor, strokeColor, strokeWidth)
            "dog" -> drawDog(w, h, fillColor, strokeColor, strokeWidth)
            "boy" -> drawPerson(w, h, isGirl = false, shirtColor = fillColor, strokeColor, strokeWidth)
            "girl" -> drawPerson(w, h, isGirl = true, shirtColor = fillColor, strokeColor, strokeWidth)
            "moon" -> drawMoon(w, h, strokeColor, strokeWidth)
            "cookie" -> drawCookie(w, h, strokeColor, strokeWidth)
            "maze" -> drawMaze(w, h, strokeColor, strokeWidth)
            "stove" -> drawStove(w, h, strokeColor, strokeWidth)
            "can" -> drawCan(w, h, fillColor, strokeColor, strokeWidth)
            "balloon" -> drawBalloon(w, h, fillColor, strokeColor, strokeWidth)
            "rings" -> drawRings(w, h, strokeColor, strokeWidth)
            "shovel" -> drawShovel(w, h, strokeColor, strokeWidth)
            "bone" -> drawBone(w, h, strokeColor, strokeWidth)
            "dirt" -> drawDirt(w, h, strokeColor, strokeWidth)
            "owl" -> drawOwl(w, h, strokeColor, strokeWidth)
            "snowman" -> drawSnowman(w, h, strokeColor, strokeWidth)
            "diamond" -> drawDiamond(w, h, fillColor, strokeColor, strokeWidth)
            "chalkboard" -> drawChalkboard(w, h, fillColor, strokeColor, strokeWidth)
            "slider_knob" -> drawSliderBar(w, h, fillColor, strokeColor, strokeWidth)
            "platform" -> drawPlatform(w, h, strokeColor, strokeWidth)
            "door" -> drawDoor(w, h, fillColor, strokeColor, strokeWidth)
            "pump" -> drawPump(w, h, strokeColor, strokeWidth)
            "bell", "gong" -> drawBell(w, h, strokeColor, strokeWidth)
            "ball" -> drawBall(w, h, fillColor, strokeColor, strokeWidth)
            "soup" -> drawSoup(w, h, fillColor, strokeColor, strokeWidth)
            "ice" -> drawIce(w, h, strokeColor, strokeWidth)
            "pitcher" -> drawPitcher(w, h, strokeColor, strokeWidth)
            "bush" -> drawBush(w, h, strokeColor, strokeWidth)
            "treasure" -> drawTreasure(w, h, strokeColor, strokeWidth)
            "chocolate" -> drawChocolate(w, h, strokeColor, strokeWidth)
            "wrapper" -> drawWrapper(w, h, strokeColor, strokeWidth)
            "spider" -> drawSpider(w, h, strokeColor, strokeWidth)
            "turtle" -> drawTurtle(w, h, fillColor, strokeColor, strokeWidth)
            "six_fingers", "hand_six" -> drawSixFingers(w, h, strokeColor, strokeWidth)
            "face_happy" -> drawSmiley(w, h, happy = true, strokeColor, strokeWidth)
            "bridge" -> drawBridge(w, h, strokeColor, strokeWidth)
            "desk" -> drawDesk(w, h, strokeColor, strokeWidth)
            "trap" -> drawTrap(w, h, strokeColor, strokeWidth)
            "star", "turbo" -> drawStar(w, h, fillColor, strokeColor, strokeWidth)
            "egg" -> drawEgg(w, h, fillColor, strokeColor, strokeWidth)
            "rect", "box", "button", "line_zone" -> {
                drawRoundRect(fillColor, cornerRadius = CornerRadius(24f, 24f), size = Size(w, h))
                drawRoundRect(strokeColor, cornerRadius = CornerRadius(24f, 24f), size = Size(w, h), style = Stroke(strokeWidth))
            }
            else -> {
                val r = minOf(w, h) * 0.42f
                val c = Offset(w / 2f, h / 2f)
                drawCircle(fillColor, radius = r, center = c)
                drawCircle(strokeColor, radius = r, center = c, style = Stroke(strokeWidth))
            }
        }

        if (ringProgress > 0f) {
            val sweep = (ringProgress.coerceIn(0f, 1f)) * 360f
            val pad = 6f
            drawArc(
                color = MintGreen,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = Size(w - pad * 2, h - pad * 2),
                style = Stroke(width = 10f, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawFish(w: Float, h: Float, ink: Color, sw: Float) {
    val tail = Path().apply {
        moveTo(w * 0.28f, h * 0.50f)
        lineTo(w * 0.08f, h * 0.26f)
        lineTo(w * 0.08f, h * 0.74f)
        close()
    }
    drawPath(tail, TwistOrange); drawPath(tail, ink, style = Stroke(sw))
    drawOval(SkyBlue, Offset(w * 0.24f, h * 0.24f), Size(w * 0.64f, h * 0.52f))
    drawOval(ink, Offset(w * 0.24f, h * 0.24f), Size(w * 0.64f, h * 0.52f), style = Stroke(sw))
    drawCircle(Color.White, radius = w * 0.07f, center = Offset(w * 0.70f, h * 0.42f))
    drawCircle(ink, radius = w * 0.035f, center = Offset(w * 0.71f, h * 0.42f))
}

private fun DrawScope.drawCheese(w: Float, h: Float, ink: Color, sw: Float) {
    val path = Path().apply {
        moveTo(w * 0.14f, h * 0.74f)
        lineTo(w * 0.86f, h * 0.74f)
        lineTo(w * 0.74f, h * 0.22f)
        close()
    }
    drawPath(path, SunnyYellow); drawPath(path, ink, style = Stroke(sw))
    drawCircle(Color(0xFFFFA726), radius = w * 0.07f, center = Offset(w * 0.52f, h * 0.56f))
    drawCircle(Color(0xFFFFA726), radius = w * 0.05f, center = Offset(w * 0.70f, h * 0.62f))
}

private fun DrawScope.drawMushroom(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFFFFF8E1), Offset(w * 0.36f, h * 0.48f), Size(w * 0.28f, h * 0.40f), CornerRadius(14f, 14f))
    drawRoundRect(ink, Offset(w * 0.36f, h * 0.48f), Size(w * 0.28f, h * 0.40f), CornerRadius(14f, 14f), style = Stroke(sw))
    drawArc(Color(0xFFEF5350), 180f, 180f, true, Offset(w * 0.14f, h * 0.12f), Size(w * 0.72f, h * 0.72f))
    drawArc(ink, 180f, 180f, true, Offset(w * 0.14f, h * 0.12f), Size(w * 0.72f, h * 0.72f), style = Stroke(sw))
    drawCircle(Color.White, radius = w * 0.07f, center = Offset(w * 0.34f, h * 0.34f))
    drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.58f, h * 0.30f))
}

private fun DrawScope.drawFrog(w: Float, h: Float, ink: Color, sw: Float) {
    val green = Color(0xFF81C784)
    drawCircle(green, radius = w * 0.12f, center = Offset(w * 0.34f, h * 0.26f))
    drawCircle(ink, radius = w * 0.12f, center = Offset(w * 0.34f, h * 0.26f), style = Stroke(sw))
    drawCircle(green, radius = w * 0.12f, center = Offset(w * 0.66f, h * 0.26f))
    drawCircle(ink, radius = w * 0.12f, center = Offset(w * 0.66f, h * 0.26f), style = Stroke(sw))
    drawOval(green, Offset(w * 0.18f, h * 0.28f), Size(w * 0.64f, h * 0.54f))
    drawOval(ink, Offset(w * 0.18f, h * 0.28f), Size(w * 0.64f, h * 0.54f), style = Stroke(sw))
    drawCircle(Color.White, radius = w * 0.06f, center = Offset(w * 0.34f, h * 0.26f))
    drawCircle(Color.White, radius = w * 0.06f, center = Offset(w * 0.66f, h * 0.26f))
    drawCircle(ink, radius = 4f, center = Offset(w * 0.34f, h * 0.26f))
    drawCircle(ink, radius = 4f, center = Offset(w * 0.66f, h * 0.26f))
    drawArc(ink, 15f, 150f, false, Offset(w * 0.34f, h * 0.44f), Size(w * 0.32f, h * 0.18f), style = Stroke(4f, cap = StrokeCap.Round))
}

private fun DrawScope.drawRabbit(w: Float, h: Float, ink: Color, sw: Float) {
    val fur = Color(0xFFFFFBF2)
    drawOval(fur, Offset(w * 0.30f, h * 0.06f), Size(w * 0.14f, h * 0.38f))
    drawOval(ink, Offset(w * 0.30f, h * 0.06f), Size(w * 0.14f, h * 0.38f), style = Stroke(sw))
    drawOval(fur, Offset(w * 0.56f, h * 0.06f), Size(w * 0.14f, h * 0.38f))
    drawOval(ink, Offset(w * 0.56f, h * 0.06f), Size(w * 0.14f, h * 0.38f), style = Stroke(sw))
    drawCircle(fur, radius = minOf(w, h) * 0.28f, center = Offset(w * 0.5f, h * 0.62f))
    drawCircle(ink, radius = minOf(w, h) * 0.28f, center = Offset(w * 0.5f, h * 0.62f), style = Stroke(sw))
    drawCircle(ink, radius = 4f, center = Offset(w * 0.42f, h * 0.56f))
    drawCircle(ink, radius = 4f, center = Offset(w * 0.58f, h * 0.56f))
    drawCircle(Color(0xFFF48FB1), radius = 5f, center = Offset(w * 0.50f, h * 0.64f))
}

private fun DrawScope.drawHouse(w: Float, h: Float, ink: Color, sw: Float) {
    drawRect(Color(0xFFFFE0B2), Offset(w * 0.20f, h * 0.44f), Size(w * 0.60f, h * 0.46f))
    drawRect(ink, Offset(w * 0.20f, h * 0.44f), Size(w * 0.60f, h * 0.46f), style = Stroke(sw))
    val roof = Path().apply {
        moveTo(w * 0.12f, h * 0.46f); lineTo(w * 0.50f, h * 0.12f); lineTo(w * 0.88f, h * 0.46f); close()
    }
    drawPath(roof, TwistOrange); drawPath(roof, ink, style = Stroke(sw))
    drawRoundRect(SkyBlue, Offset(w * 0.40f, h * 0.58f), Size(w * 0.20f, h * 0.32f), CornerRadius(8f, 8f))
    drawRoundRect(ink, Offset(w * 0.40f, h * 0.58f), Size(w * 0.20f, h * 0.32f), CornerRadius(8f, 8f), style = Stroke(sw))
}

private fun DrawScope.drawTree(w: Float, h: Float, ink: Color, sw: Float) {
    drawRect(Color(0xFF8D6E63), Offset(w * 0.42f, h * 0.52f), Size(w * 0.16f, h * 0.38f))
    drawRect(ink, Offset(w * 0.42f, h * 0.52f), Size(w * 0.16f, h * 0.38f), style = Stroke(sw))
    drawCircle(MintGreen, radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.38f))
    drawCircle(ink, radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.38f), style = Stroke(sw))
}

private fun DrawScope.drawFence(w: Float, h: Float, ink: Color, sw: Float) {
    val wood = Color(0xFFD7CCC8)
    drawRect(wood, Offset(w * 0.10f, h * 0.30f), Size(w * 0.80f, h * 0.14f))
    drawRect(wood, Offset(w * 0.10f, h * 0.62f), Size(w * 0.80f, h * 0.14f))
    drawRoundRect(wood, Offset(w * 0.24f, h * 0.12f), Size(w * 0.20f, h * 0.78f), CornerRadius(8f, 8f))
    drawRoundRect(ink, Offset(w * 0.24f, h * 0.12f), Size(w * 0.20f, h * 0.78f), CornerRadius(8f, 8f), style = Stroke(sw))
    drawRoundRect(wood, Offset(w * 0.56f, h * 0.12f), Size(w * 0.20f, h * 0.78f), CornerRadius(8f, 8f))
    drawRoundRect(ink, Offset(w * 0.56f, h * 0.12f), Size(w * 0.20f, h * 0.78f), CornerRadius(8f, 8f), style = Stroke(sw))
}

private fun DrawScope.drawShoe(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(SkyBlue, Offset(w * 0.16f, h * 0.38f), Size(w * 0.68f, h * 0.40f), CornerRadius(20f, 20f))
    drawRoundRect(ink, Offset(w * 0.16f, h * 0.38f), Size(w * 0.68f, h * 0.40f), CornerRadius(20f, 20f), style = Stroke(sw))
    drawRect(Color.White, Offset(w * 0.16f, h * 0.66f), Size(w * 0.68f, h * 0.12f))
}

private fun DrawScope.drawGuard(w: Float, h: Float, ink: Color, sw: Float) {
    drawCircle(Color(0xFFFFCCBC), radius = minOf(w, h) * 0.26f, center = Offset(w * 0.5f, h * 0.56f))
    drawCircle(ink, radius = minOf(w, h) * 0.26f, center = Offset(w * 0.5f, h * 0.56f), style = Stroke(sw))
    drawRoundRect(Color(0xFF3949AB), Offset(w * 0.24f, h * 0.18f), Size(w * 0.52f, h * 0.20f), CornerRadius(10f, 10f))
    drawCircle(ink, radius = 4f, center = Offset(w * 0.42f, h * 0.54f))
    drawCircle(ink, radius = 4f, center = Offset(w * 0.58f, h * 0.54f))
}

private fun DrawScope.drawHat(w: Float, h: Float, ink: Color, sw: Float) {
    val dark = Color(0xFF37474F)
    drawRoundRect(dark, Offset(w * 0.24f, h * 0.18f), Size(w * 0.52f, h * 0.54f), CornerRadius(14f, 14f))
    drawRoundRect(ink, Offset(w * 0.24f, h * 0.18f), Size(w * 0.52f, h * 0.54f), CornerRadius(14f, 14f), style = Stroke(sw))
    drawRect(TwistOrange, Offset(w * 0.24f, h * 0.54f), Size(w * 0.52f, h * 0.10f))
    drawRoundRect(dark, Offset(w * 0.10f, h * 0.68f), Size(w * 0.80f, h * 0.14f), CornerRadius(12f, 12f))
    drawRoundRect(ink, Offset(w * 0.10f, h * 0.68f), Size(w * 0.80f, h * 0.14f), CornerRadius(12f, 12f), style = Stroke(sw))
}

private fun DrawScope.drawRock(w: Float, h: Float, ink: Color, sw: Float) {
    drawOval(Color(0xFFB0BEC5), Offset(w * 0.14f, h * 0.22f), Size(w * 0.72f, h * 0.56f))
    drawOval(ink, Offset(w * 0.14f, h * 0.22f), Size(w * 0.72f, h * 0.56f), style = Stroke(sw))
}

private fun DrawScope.drawPaper(w: Float, h: Float, isAPlus: Boolean, ink: Color, sw: Float) {
    drawRoundRect(Color.White, Offset(w * 0.18f, h * 0.12f), Size(w * 0.64f, h * 0.76f), CornerRadius(12f, 12f))
    drawRoundRect(ink, Offset(w * 0.18f, h * 0.12f), Size(w * 0.64f, h * 0.76f), CornerRadius(12f, 12f), style = Stroke(sw))
    val lineCol = if (isAPlus) MintGreen else SkyBlue
    drawLine(lineCol, Offset(w * 0.28f, h * 0.34f), Offset(w * 0.72f, h * 0.34f), 5f, StrokeCap.Round)
    drawLine(lineCol, Offset(w * 0.28f, h * 0.52f), Offset(w * 0.72f, h * 0.52f), 5f, StrokeCap.Round)
    drawLine(lineCol, Offset(w * 0.28f, h * 0.70f), Offset(w * 0.60f, h * 0.70f), 5f, StrokeCap.Round)
}

private fun DrawScope.drawScissors(w: Float, h: Float, ink: Color, sw: Float) {
    drawLine(Color(0xFF90A4AE), Offset(w * 0.28f, h * 0.62f), Offset(w * 0.78f, h * 0.24f), 10f, StrokeCap.Round)
    drawLine(Color(0xFF90A4AE), Offset(w * 0.28f, h * 0.38f), Offset(w * 0.78f, h * 0.76f), 10f, StrokeCap.Round)
    drawCircle(SkyBlue, radius = w * 0.12f, center = Offset(w * 0.26f, h * 0.34f), style = Stroke(8f))
    drawCircle(SkyBlue, radius = w * 0.12f, center = Offset(w * 0.26f, h * 0.66f), style = Stroke(8f))
}

private fun DrawScope.drawUfo(w: Float, h: Float, ink: Color, sw: Float) {
    drawArc(SkyBlue, 180f, 180f, true, Offset(w * 0.28f, h * 0.16f), Size(w * 0.44f, h * 0.44f))
    drawArc(ink, 180f, 180f, true, Offset(w * 0.28f, h * 0.16f), Size(w * 0.44f, h * 0.44f), style = Stroke(sw))
    drawOval(MintGreen, Offset(w * 0.10f, h * 0.38f), Size(w * 0.80f, h * 0.30f))
    drawOval(ink, Offset(w * 0.10f, h * 0.38f), Size(w * 0.80f, h * 0.30f), style = Stroke(sw))
    drawCircle(SunnyYellow, radius = 6f, center = Offset(w * 0.30f, h * 0.53f))
    drawCircle(SunnyYellow, radius = 6f, center = Offset(w * 0.50f, h * 0.53f))
    drawCircle(SunnyYellow, radius = 6f, center = Offset(w * 0.70f, h * 0.53f))
}

private fun DrawScope.drawCow(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color.White, Offset(w * 0.18f, h * 0.30f), Size(w * 0.64f, h * 0.48f), CornerRadius(22f, 22f))
    drawRoundRect(ink, Offset(w * 0.18f, h * 0.30f), Size(w * 0.64f, h * 0.48f), CornerRadius(22f, 22f), style = Stroke(sw))
    drawCircle(ink, radius = w * 0.10f, center = Offset(w * 0.38f, h * 0.52f))
    drawCircle(ink, radius = w * 0.08f, center = Offset(w * 0.64f, h * 0.46f))
    drawCircle(ink, radius = 4f, center = Offset(w * 0.72f, h * 0.40f))
}

private fun DrawScope.drawDoor(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawRoundRect(fill, Offset(w * 0.20f, h * 0.10f), Size(w * 0.60f, h * 0.82f), CornerRadius(14f, 14f))
    drawRoundRect(ink, Offset(w * 0.20f, h * 0.10f), Size(w * 0.60f, h * 0.82f), CornerRadius(14f, 14f), style = Stroke(sw))
    drawCircle(SunnyYellow, radius = 7f, center = Offset(w * 0.68f, h * 0.52f))
}

private fun DrawScope.drawPump(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(TwistOrange, Offset(w * 0.32f, h * 0.34f), Size(w * 0.36f, h * 0.54f), CornerRadius(12f, 12f))
    drawRoundRect(ink, Offset(w * 0.32f, h * 0.34f), Size(w * 0.36f, h * 0.54f), CornerRadius(12f, 12f), style = Stroke(sw))
    drawLine(ink, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.34f), 8f, StrokeCap.Round)
    drawLine(ink, Offset(w * 0.28f, h * 0.16f), Offset(w * 0.72f, h * 0.16f), 10f, StrokeCap.Round)
}

private fun DrawScope.drawBell(w: Float, h: Float, ink: Color, sw: Float) {
    drawArc(SunnyYellow, 180f, 180f, true, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.70f))
    drawArc(ink, 180f, 180f, true, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.70f), style = Stroke(sw))
    drawCircle(TwistOrange, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.72f))
}

private fun DrawScope.drawBall(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    val r = minOf(w, h) * 0.38f
    val c = Offset(w / 2f, h / 2f)
    drawCircle(fill, radius = r, center = c)
    drawCircle(ink, radius = r, center = c, style = Stroke(sw))
    drawCircle(Color.White.copy(alpha = 0.5f), radius = r * 0.25f, center = Offset(c.x - r * 0.3f, c.y - r * 0.3f))
}

private fun DrawScope.drawSoup(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawArc(SkyBlue, 0f, 180f, true, Offset(w * 0.14f, h * 0.30f), Size(w * 0.72f, h * 0.54f))
    drawArc(ink, 0f, 180f, true, Offset(w * 0.14f, h * 0.30f), Size(w * 0.72f, h * 0.54f), style = Stroke(sw))
    drawOval(fill, Offset(w * 0.16f, h * 0.44f), Size(w * 0.68f, h * 0.18f))
}

private fun DrawScope.drawIce(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFFB3E5FC), Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), CornerRadius(18f, 18f))
    drawRoundRect(ink, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), CornerRadius(18f, 18f), style = Stroke(sw))
    drawLine(Color.White, Offset(w * 0.28f, h * 0.30f), Offset(w * 0.46f, h * 0.48f), 6f, StrokeCap.Round)
}

private fun DrawScope.drawPitcher(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFF81D4FA), Offset(w * 0.24f, h * 0.22f), Size(w * 0.52f, h * 0.64f), CornerRadius(18f, 18f))
    drawRoundRect(ink, Offset(w * 0.24f, h * 0.22f), Size(w * 0.52f, h * 0.64f), CornerRadius(18f, 18f), style = Stroke(sw))
    drawRect(Color(0xFF29B6F6), Offset(w * 0.26f, h * 0.56f), Size(w * 0.48f, h * 0.28f))
}

private fun DrawScope.drawBush(w: Float, h: Float, ink: Color, sw: Float) {
    val g = MintGreen
    drawCircle(g, radius = h * 0.32f, center = Offset(w * 0.30f, h * 0.58f))
    drawCircle(g, radius = h * 0.38f, center = Offset(w * 0.50f, h * 0.44f))
    drawCircle(g, radius = h * 0.30f, center = Offset(w * 0.70f, h * 0.58f))
    drawRoundRect(ink, Offset(w * 0.16f, h * 0.36f), Size(w * 0.68f, h * 0.46f), CornerRadius(32f, 32f), style = Stroke(sw))
}

private fun DrawScope.drawTreasure(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFF8D6E63), Offset(w * 0.16f, h * 0.28f), Size(w * 0.68f, h * 0.54f), CornerRadius(14f, 14f))
    drawRoundRect(ink, Offset(w * 0.16f, h * 0.28f), Size(w * 0.68f, h * 0.54f), CornerRadius(14f, 14f), style = Stroke(sw))
    drawRect(SunnyYellow, Offset(w * 0.44f, h * 0.44f), Size(w * 0.12f, h * 0.16f))
}

private fun DrawScope.drawChocolate(w: Float, h: Float, ink: Color, sw: Float) {
    val choco = Color(0xFF6D4C41)
    drawRoundRect(choco, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.52f), CornerRadius(10f, 10f))
    drawRoundRect(ink, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.52f), CornerRadius(10f, 10f), style = Stroke(sw))
    drawLine(ink, Offset(w * 0.38f, h * 0.24f), Offset(w * 0.38f, h * 0.76f), 3f)
    drawLine(ink, Offset(w * 0.62f, h * 0.24f), Offset(w * 0.62f, h * 0.76f), 3f)
}

private fun DrawScope.drawWrapper(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFFCE93D8), Offset(w * 0.12f, h * 0.22f), Size(w * 0.76f, h * 0.56f), CornerRadius(14f, 14f))
    drawRoundRect(ink, Offset(w * 0.12f, h * 0.22f), Size(w * 0.76f, h * 0.56f), CornerRadius(14f, 14f), style = Stroke(sw))
}

private fun DrawScope.drawSpider(w: Float, h: Float, ink: Color, sw: Float) {
    drawCircle(ink, radius = minOf(w, h) * 0.24f, center = Offset(w / 2f, h / 2f))
    for (dy in listOf(-0.12f, 0f, 0.12f)) {
        drawLine(ink, Offset(w * 0.28f, h * (0.5f + dy)), Offset(w * 0.10f, h * (0.45f + dy * 1.5f)), 4f, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.72f, h * (0.5f + dy)), Offset(w * 0.90f, h * (0.45f + dy * 1.5f)), 4f, StrokeCap.Round)
    }
}

private fun DrawScope.drawTurtle(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawArc(fill, 180f, 180f, true, Offset(w * 0.20f, h * 0.22f), Size(w * 0.56f, h * 0.64f))
    drawArc(ink, 180f, 180f, true, Offset(w * 0.20f, h * 0.22f), Size(w * 0.56f, h * 0.64f), style = Stroke(sw))
    drawCircle(MintGreen, radius = w * 0.12f, center = Offset(w * 0.80f, h * 0.46f))
    drawCircle(ink, radius = w * 0.12f, center = Offset(w * 0.80f, h * 0.46f), style = Stroke(sw))
}

private fun DrawScope.drawSixFingers(w: Float, h: Float, ink: Color, sw: Float) {
    val skin = Color(0xFFFFCCBC)
    drawRoundRect(skin, Offset(w * 0.24f, h * 0.44f), Size(w * 0.52f, h * 0.42f), CornerRadius(20f, 20f))
    drawRoundRect(ink, Offset(w * 0.24f, h * 0.44f), Size(w * 0.52f, h * 0.42f), CornerRadius(20f, 20f), style = Stroke(sw))
    // 6 fingers!
    for (i in 0 until 6) {
        val fx = w * (0.20f + i * 0.11f)
        drawRoundRect(skin, Offset(fx, h * 0.16f), Size(w * 0.09f, h * 0.34f), CornerRadius(10f, 10f))
        drawRoundRect(ink, Offset(fx, h * 0.16f), Size(w * 0.09f, h * 0.34f), CornerRadius(10f, 10f), style = Stroke(sw))
    }
}

private fun DrawScope.drawSmiley(w: Float, h: Float, happy: Boolean, ink: Color, sw: Float) {
    val r = minOf(w, h) * 0.40f
    val c = Offset(w / 2f, h / 2f)
    drawCircle(SunnyYellow, radius = r, center = c)
    drawCircle(ink, radius = r, center = c, style = Stroke(sw))
    drawCircle(ink, radius = 5f, center = Offset(c.x - r * 0.35f, c.y - r * 0.2f))
    drawCircle(ink, radius = 5f, center = Offset(c.x + r * 0.35f, c.y - r * 0.2f))
    drawArc(
        ink,
        startAngle = if (happy) 20f else 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.4f, c.y - (if (happy) 0f else r * 0.1f)),
        size = Size(r * 0.8f, r * 0.45f),
        style = Stroke(5f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawBridge(w: Float, h: Float, ink: Color, sw: Float) {
    drawRect(Color(0xFFBCAAA4), Offset(w * 0.08f, h * 0.48f), Size(w * 0.34f, h * 0.22f))
    drawRect(Color(0xFFBCAAA4), Offset(w * 0.58f, h * 0.48f), Size(w * 0.34f, h * 0.22f))
    drawLine(ink, Offset(w * 0.08f, h * 0.48f), Offset(w * 0.42f, h * 0.48f), sw)
    drawLine(ink, Offset(w * 0.58f, h * 0.48f), Offset(w * 0.92f, h * 0.48f), sw)
}

private fun DrawScope.drawDesk(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFFBCAAA4), Offset(w * 0.14f, h * 0.28f), Size(w * 0.72f, h * 0.22f), CornerRadius(10f, 10f))
    drawRoundRect(ink, Offset(w * 0.14f, h * 0.28f), Size(w * 0.72f, h * 0.22f), CornerRadius(10f, 10f), style = Stroke(sw))
    drawRect(Color(0xFF8D6E63), Offset(w * 0.20f, h * 0.50f), Size(w * 0.10f, h * 0.36f))
    drawRect(Color(0xFF8D6E63), Offset(w * 0.70f, h * 0.50f), Size(w * 0.10f, h * 0.36f))
}

private fun DrawScope.drawTrap(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFFFFCC80), Offset(w * 0.14f, h * 0.30f), Size(w * 0.72f, h * 0.46f), CornerRadius(12f, 12f))
    drawRoundRect(ink, Offset(w * 0.14f, h * 0.30f), Size(w * 0.72f, h * 0.46f), CornerRadius(12f, 12f), style = Stroke(sw))
    drawLine(Color(0xFF90A4AE), Offset(w * 0.26f, h * 0.44f), Offset(w * 0.74f, h * 0.44f), 6f)
}

private fun DrawScope.drawStar(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    val path = Path()
    val cx = w / 2f
    val cy = h / 2f
    val outer = minOf(w, h) * 0.45f
    val inner = outer * 0.45f
    for (i in 0 until 10) {
        val angle = Math.toRadians((i * 36 - 90).toDouble())
        val r = if (i % 2 == 0) outer else inner
        val px = cx + (r * cos(angle)).toFloat()
        val py = cy + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color = fill)
    drawPath(path, color = ink, style = Stroke(sw))
}

private fun DrawScope.drawEgg(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawOval(fill, Offset(w * 0.16f, h * 0.08f), Size(w * 0.68f, h * 0.84f))
    drawOval(ink, Offset(w * 0.16f, h * 0.08f), Size(w * 0.68f, h * 0.84f), style = Stroke(sw))
}

private fun DrawScope.drawBull(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawRoundRect(fill, Offset(w * 0.18f, h * 0.28f), Size(w * 0.64f, h * 0.56f), CornerRadius(24f, 24f))
    drawRoundRect(ink, Offset(w * 0.18f, h * 0.28f), Size(w * 0.64f, h * 0.56f), CornerRadius(24f, 24f), style = Stroke(sw))
    val leftHorn = Path().apply {
        moveTo(w * 0.26f, h * 0.30f)
        quadraticTo(w * 0.10f, h * 0.14f, w * 0.22f, h * 0.08f)
        lineTo(w * 0.32f, h * 0.24f)
        close()
    }
    val rightHorn = Path().apply {
        moveTo(w * 0.74f, h * 0.30f)
        quadraticTo(w * 0.90f, h * 0.14f, w * 0.78f, h * 0.08f)
        lineTo(w * 0.68f, h * 0.24f)
        close()
    }
    drawPath(leftHorn, Color(0xFFFFF8E1))
    drawPath(leftHorn, ink, style = Stroke(sw))
    drawPath(rightHorn, Color(0xFFFFF8E1))
    drawPath(rightHorn, ink, style = Stroke(sw))
    drawCircle(ink, w * 0.04f, Offset(w * 0.36f, h * 0.46f))
    drawCircle(ink, w * 0.04f, Offset(w * 0.64f, h * 0.46f))
    drawCircle(Color(0xFFFFD54F), w * 0.08f, Offset(w * 0.50f, h * 0.70f), style = Stroke(5f))
}

private fun DrawScope.drawSheep(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    val puffs = listOf(
        Offset(w * 0.34f, h * 0.42f) to w * 0.22f,
        Offset(w * 0.52f, h * 0.36f) to w * 0.24f,
        Offset(w * 0.68f, h * 0.44f) to w * 0.20f,
        Offset(w * 0.42f, h * 0.60f) to w * 0.22f,
        Offset(w * 0.60f, h * 0.60f) to w * 0.22f
    )
    puffs.forEach { (c, r) ->
        drawCircle(fill, r, c)
        drawCircle(ink, r, c, style = Stroke(sw))
    }
    drawOval(Color(0xFF4E342E), Offset(w * 0.16f, h * 0.36f), Size(w * 0.24f, h * 0.28f))
    drawOval(ink, Offset(w * 0.16f, h * 0.36f), Size(w * 0.24f, h * 0.28f), style = Stroke(sw))
    drawCircle(Color.White, w * 0.03f, Offset(w * 0.24f, h * 0.46f))
    drawLine(ink, Offset(w * 0.38f, h * 0.78f), Offset(w * 0.38f, h * 0.92f), sw)
    drawLine(ink, Offset(w * 0.62f, h * 0.78f), Offset(w * 0.62f, h * 0.92f), sw)
}

private fun DrawScope.drawDog(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawRoundRect(fill, Offset(w * 0.22f, h * 0.34f), Size(w * 0.56f, h * 0.50f), CornerRadius(24f, 24f))
    drawRoundRect(ink, Offset(w * 0.22f, h * 0.34f), Size(w * 0.56f, h * 0.50f), CornerRadius(24f, 24f), style = Stroke(sw))
    drawOval(Color(0xFF8D6E63), Offset(w * 0.14f, h * 0.28f), Size(w * 0.16f, h * 0.30f))
    drawOval(ink, Offset(w * 0.14f, h * 0.28f), Size(w * 0.16f, h * 0.30f), style = Stroke(sw))
    drawOval(Color(0xFF8D6E63), Offset(w * 0.70f, h * 0.28f), Size(w * 0.16f, h * 0.30f))
    drawOval(ink, Offset(w * 0.70f, h * 0.28f), Size(w * 0.16f, h * 0.30f), style = Stroke(sw))
    drawCircle(ink, w * 0.045f, Offset(w * 0.38f, h * 0.50f))
    drawCircle(ink, w * 0.045f, Offset(w * 0.62f, h * 0.50f))
    drawOval(ink, Offset(w * 0.43f, h * 0.58f), Size(w * 0.14f, h * 0.10f))
}

private fun DrawScope.drawPerson(w: Float, h: Float, isGirl: Boolean, shirtColor: Color, ink: Color, sw: Float) {
    drawCircle(Color(0xFFFFE0B2), w * 0.20f, Offset(w * 0.50f, h * 0.28f))
    drawCircle(ink, w * 0.20f, Offset(w * 0.50f, h * 0.28f), style = Stroke(sw))
    if (isGirl) {
        drawArc(Color(0xFF5D4037), 180f, 180f, true, Offset(w * 0.28f, h * 0.08f), Size(w * 0.44f, h * 0.24f))
    } else {
        drawArc(Color(0xFF3E2723), 180f, 180f, true, Offset(w * 0.30f, h * 0.08f), Size(w * 0.40f, h * 0.18f))
    }
    drawCircle(ink, w * 0.03f, Offset(w * 0.43f, h * 0.27f))
    drawCircle(ink, w * 0.03f, Offset(w * 0.57f, h * 0.27f))
    drawRoundRect(shirtColor, Offset(w * 0.28f, h * 0.50f), Size(w * 0.44f, h * 0.40f), CornerRadius(18f, 18f))
    drawRoundRect(ink, Offset(w * 0.28f, h * 0.50f), Size(w * 0.44f, h * 0.40f), CornerRadius(18f, 18f), style = Stroke(sw))
}

private fun DrawScope.drawMoon(w: Float, h: Float, ink: Color, sw: Float) {
    val path = Path().apply {
        moveTo(w * 0.66f, h * 0.14f)
        cubicTo(w * 0.24f, h * 0.16f, w * 0.24f, h * 0.84f, w * 0.66f, h * 0.86f)
        cubicTo(w * 0.44f, h * 0.72f, w * 0.44f, h * 0.28f, w * 0.66f, h * 0.14f)
        close()
    }
    drawPath(path, Color(0xFFFFF176))
    drawPath(path, ink, style = Stroke(sw))
}

private fun DrawScope.drawCookie(w: Float, h: Float, ink: Color, sw: Float) {
    val r = minOf(w, h) * 0.42f
    val c = Offset(w / 2f, h / 2f)
    drawCircle(Color(0xFFD7A86E), r, c)
    drawCircle(ink, r, c, style = Stroke(sw))
    val chips = listOf(
        Offset(w * 0.36f, h * 0.36f),
        Offset(w * 0.62f, h * 0.34f),
        Offset(w * 0.48f, h * 0.54f),
        Offset(w * 0.34f, h * 0.64f),
        Offset(w * 0.64f, h * 0.64f)
    )
    chips.forEach { drawCircle(Color(0xFF4E342E), r * 0.13f, it) }
}

private fun DrawScope.drawMaze(w: Float, h: Float, ink: Color, sw: Float) {
    drawRect(Color(0xFFF5F5F5), Offset(w * 0.06f, h * 0.06f), Size(w * 0.88f, h * 0.88f))
    drawRect(ink, Offset(w * 0.06f, h * 0.06f), Size(w * 0.88f, h * 0.88f), style = Stroke(sw))
    drawLine(ink, Offset(w * 0.30f, h * 0.06f), Offset(w * 0.30f, h * 0.70f), sw)
    drawLine(ink, Offset(w * 0.56f, h * 0.30f), Offset(w * 0.56f, h * 0.94f), sw)
    drawLine(ink, Offset(w * 0.30f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), sw)
    drawLine(ink, Offset(w * 0.56f, h * 0.24f), Offset(w * 0.94f, h * 0.24f), sw)
}

private fun DrawScope.drawStove(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFFCFD8DC), Offset(w * 0.10f, h * 0.22f), Size(w * 0.80f, h * 0.66f), CornerRadius(14f, 14f))
    drawRoundRect(ink, Offset(w * 0.10f, h * 0.22f), Size(w * 0.80f, h * 0.66f), CornerRadius(14f, 14f), style = Stroke(sw))
    drawOval(Color(0xFFFF7043), Offset(w * 0.24f, h * 0.30f), Size(w * 0.52f, h * 0.20f))
    drawOval(ink, Offset(w * 0.24f, h * 0.30f), Size(w * 0.52f, h * 0.20f), style = Stroke(sw * 0.8f))
    drawCircle(ink, w * 0.05f, Offset(w * 0.32f, h * 0.72f))
    drawCircle(ink, w * 0.05f, Offset(w * 0.50f, h * 0.72f))
    drawCircle(ink, w * 0.05f, Offset(w * 0.68f, h * 0.72f))
}

private fun DrawScope.drawCan(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawRoundRect(fill, Offset(w * 0.22f, h * 0.16f), Size(w * 0.56f, h * 0.72f), CornerRadius(12f, 12f))
    drawRoundRect(ink, Offset(w * 0.22f, h * 0.16f), Size(w * 0.56f, h * 0.72f), CornerRadius(12f, 12f), style = Stroke(sw))
    drawOval(Color(0xFFECEFF1), Offset(w * 0.22f, h * 0.10f), Size(w * 0.56f, h * 0.14f))
    drawOval(ink, Offset(w * 0.22f, h * 0.10f), Size(w * 0.56f, h * 0.14f), style = Stroke(sw))
}

private fun DrawScope.drawBalloon(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawOval(fill, Offset(w * 0.18f, h * 0.08f), Size(w * 0.64f, h * 0.68f))
    drawOval(ink, Offset(w * 0.18f, h * 0.08f), Size(w * 0.64f, h * 0.68f), style = Stroke(sw))
    drawLine(ink, Offset(w * 0.50f, h * 0.76f), Offset(w * 0.50f, h * 0.96f), sw * 0.8f)
}

private fun DrawScope.drawRings(w: Float, h: Float, ink: Color, sw: Float) {
    drawCircle(Color(0xFFFFD54F), minOf(w, h) * 0.24f, Offset(w * 0.38f, h * 0.54f), style = Stroke(10f))
    drawCircle(ink, minOf(w, h) * 0.24f, Offset(w * 0.38f, h * 0.54f), style = Stroke(sw * 0.6f))
    drawCircle(Color(0xFFFFCA28), minOf(w, h) * 0.24f, Offset(w * 0.62f, h * 0.54f), style = Stroke(10f))
    drawCircle(ink, minOf(w, h) * 0.24f, Offset(w * 0.62f, h * 0.54f), style = Stroke(sw * 0.6f))
}

private fun DrawScope.drawShovel(w: Float, h: Float, ink: Color, sw: Float) {
    drawLine(Color(0xFF8D6E63), Offset(w * 0.26f, h * 0.14f), Offset(w * 0.68f, h * 0.64f), 10f, cap = StrokeCap.Round)
    val blade = Path().apply {
        moveTo(w * 0.56f, h * 0.54f)
        lineTo(w * 0.84f, h * 0.72f)
        lineTo(w * 0.72f, h * 0.90f)
        lineTo(w * 0.48f, h * 0.68f)
        close()
    }
    drawPath(blade, Color(0xFFB0BEC5))
    drawPath(blade, ink, style = Stroke(sw))
}

private fun DrawScope.drawBone(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFFFFF8E1), Offset(w * 0.22f, h * 0.38f), Size(w * 0.56f, h * 0.24f), CornerRadius(8f, 8f))
    drawRoundRect(ink, Offset(w * 0.22f, h * 0.38f), Size(w * 0.56f, h * 0.24f), CornerRadius(8f, 8f), style = Stroke(sw))
    listOf(
        Offset(w * 0.20f, h * 0.34f), Offset(w * 0.20f, h * 0.66f),
        Offset(w * 0.80f, h * 0.34f), Offset(w * 0.80f, h * 0.66f)
    ).forEach {
        drawCircle(Color(0xFFFFF8E1), w * 0.10f, it)
        drawCircle(ink, w * 0.10f, it, style = Stroke(sw))
    }
}

private fun DrawScope.drawDirt(w: Float, h: Float, ink: Color, sw: Float) {
    val mound = Path().apply {
        moveTo(w * 0.08f, h * 0.80f)
        quadraticTo(w * 0.50f, h * 0.14f, w * 0.92f, h * 0.80f)
        close()
    }
    drawPath(mound, Color(0xFF8D6E63))
    drawPath(mound, ink, style = Stroke(sw))
}

private fun DrawScope.drawOwl(w: Float, h: Float, ink: Color, sw: Float) {
    drawOval(Color(0xFF8D6E63), Offset(w * 0.20f, h * 0.16f), Size(w * 0.60f, h * 0.72f))
    drawOval(ink, Offset(w * 0.20f, h * 0.16f), Size(w * 0.60f, h * 0.72f), style = Stroke(sw))
    drawCircle(Color.White, w * 0.13f, Offset(w * 0.38f, h * 0.40f))
    drawCircle(ink, w * 0.13f, Offset(w * 0.38f, h * 0.40f), style = Stroke(sw))
    drawCircle(Color.White, w * 0.13f, Offset(w * 0.62f, h * 0.40f))
    drawCircle(ink, w * 0.13f, Offset(w * 0.62f, h * 0.40f), style = Stroke(sw))
    drawLine(ink, Offset(w * 0.32f, h * 0.42f), Offset(w * 0.44f, h * 0.42f), sw)
    drawLine(ink, Offset(w * 0.56f, h * 0.42f), Offset(w * 0.68f, h * 0.42f), sw)
}

private fun DrawScope.drawSnowman(w: Float, h: Float, ink: Color, sw: Float) {
    drawCircle(Color.White, w * 0.28f, Offset(w * 0.50f, h * 0.70f))
    drawCircle(ink, w * 0.28f, Offset(w * 0.50f, h * 0.70f), style = Stroke(sw))
    drawCircle(Color.White, w * 0.20f, Offset(w * 0.50f, h * 0.34f))
    drawCircle(ink, w * 0.20f, Offset(w * 0.50f, h * 0.34f), style = Stroke(sw))
    drawCircle(ink, w * 0.03f, Offset(w * 0.44f, h * 0.30f))
    drawCircle(ink, w * 0.03f, Offset(w * 0.56f, h * 0.30f))
    drawCircle(Color(0xFFFF7043), w * 0.04f, Offset(w * 0.50f, h * 0.37f))
}

private fun DrawScope.drawDiamond(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    val path = Path().apply {
        moveTo(w * 0.28f, h * 0.20f)
        lineTo(w * 0.72f, h * 0.20f)
        lineTo(w * 0.90f, h * 0.44f)
        lineTo(w * 0.50f, h * 0.88f)
        lineTo(w * 0.10f, h * 0.44f)
        close()
    }
    drawPath(path, fill)
    drawPath(path, ink, style = Stroke(sw))
}

private fun DrawScope.drawChalkboard(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFF8D6E63), Offset(0f, 0f), Size(w, h), CornerRadius(18f, 18f))
    drawRoundRect(fill, Offset(w * 0.04f, h * 0.08f), Size(w * 0.92f, h * 0.84f), CornerRadius(12f, 12f))
    drawRoundRect(ink, Offset(0f, 0f), Size(w, h), CornerRadius(18f, 18f), style = Stroke(sw))
}

private fun DrawScope.drawSliderBar(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawRoundRect(fill, Offset(0f, 0f), Size(w, h), CornerRadius(h / 2f, h / 2f))
    drawRoundRect(ink, Offset(0f, 0f), Size(w, h), CornerRadius(h / 2f, h / 2f), style = Stroke(sw))
}

private fun DrawScope.drawPlatform(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFF66BB6A), Offset(0f, 0f), Size(w, h * 0.32f), CornerRadius(10f, 10f))
    drawRoundRect(Color(0xFF8D6E63), Offset(0f, h * 0.28f), Size(w, h * 0.72f), CornerRadius(10f, 10f))
    drawRoundRect(ink, Offset(0f, 0f), Size(w, h), CornerRadius(10f, 10f), style = Stroke(sw))
}

private fun DrawScope.drawBunting(w: Float, h: Float, ink: Color, sw: Float) {
    drawLine(ink, Offset(0f, h * 0.22f), Offset(w, h * 0.22f), sw)
    val colors = listOf(Color(0xFFEF5350), Color(0xFFFFD54F), Color(0xFF66BB6A), Color(0xFF42A5F5), Color(0xFFAB47BC))
    val count = 5
    val seg = w / count
    for (i in 0 until count) {
        val flag = Path().apply {
            moveTo(i * seg + 4f, h * 0.22f)
            lineTo((i + 1) * seg - 4f, h * 0.22f)
            lineTo((i + 0.5f) * seg, h * 0.88f)
            close()
        }
        drawPath(flag, colors[i % colors.size])
        drawPath(flag, ink, style = Stroke(sw * 0.85f))
    }
}

private fun DrawScope.drawPumpkin(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFF43A047), Offset(w * 0.44f, h * 0.08f), Size(w * 0.12f, h * 0.18f), CornerRadius(4f, 4f))
    drawRoundRect(ink, Offset(w * 0.44f, h * 0.08f), Size(w * 0.12f, h * 0.18f), CornerRadius(4f, 4f), style = Stroke(sw))
    drawOval(Color(0xFFFF9800), Offset(w * 0.10f, h * 0.22f), Size(w * 0.80f, h * 0.68f))
    drawOval(ink, Offset(w * 0.10f, h * 0.22f), Size(w * 0.80f, h * 0.68f), style = Stroke(sw))
    drawCircle(ink, w * 0.05f, Offset(w * 0.36f, h * 0.48f))
    drawCircle(ink, w * 0.05f, Offset(w * 0.64f, h * 0.48f))
    drawArc(ink, 20f, 140f, false, Offset(w * 0.32f, h * 0.56f), Size(w * 0.36f, h * 0.18f), style = Stroke(sw))
}

private fun DrawScope.drawOutlet(w: Float, h: Float, ink: Color, sw: Float) {
    drawRoundRect(Color(0xFFECEFF1), Offset(w * 0.12f, h * 0.10f), Size(w * 0.76f, h * 0.80f), CornerRadius(14f, 14f))
    drawRoundRect(ink, Offset(w * 0.12f, h * 0.10f), Size(w * 0.76f, h * 0.80f), CornerRadius(14f, 14f), style = Stroke(sw))
    drawCircle(Color(0xFFCFD8DC), w * 0.24f, Offset(w * 0.50f, h * 0.50f))
    drawCircle(ink, w * 0.24f, Offset(w * 0.50f, h * 0.50f), style = Stroke(sw * 0.8f))
    drawCircle(ink, w * 0.05f, Offset(w * 0.40f, h * 0.50f))
    drawCircle(ink, w * 0.05f, Offset(w * 0.60f, h * 0.50f))
}

private fun DrawScope.drawGift(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawRoundRect(fill, Offset(w * 0.14f, h * 0.28f), Size(w * 0.72f, h * 0.62f), CornerRadius(12f, 12f))
    drawRoundRect(ink, Offset(w * 0.14f, h * 0.28f), Size(w * 0.72f, h * 0.62f), CornerRadius(12f, 12f), style = Stroke(sw))
    drawRect(Color(0xFFFFD54F), Offset(w * 0.43f, h * 0.28f), Size(w * 0.14f, h * 0.62f))
    drawRect(Color(0xFFFFD54F), Offset(w * 0.14f, h * 0.52f), Size(w * 0.72f, h * 0.14f))
    drawCircle(Color(0xFFFFD54F), w * 0.10f, Offset(w * 0.40f, h * 0.20f))
    drawCircle(ink, w * 0.10f, Offset(w * 0.40f, h * 0.20f), style = Stroke(sw * 0.8f))
    drawCircle(Color(0xFFFFD54F), w * 0.10f, Offset(w * 0.60f, h * 0.20f))
    drawCircle(ink, w * 0.10f, Offset(w * 0.60f, h * 0.20f), style = Stroke(sw * 0.8f))
}

private fun DrawScope.drawDice(w: Float, h: Float, pips: Int, ink: Color, sw: Float) {
    drawRoundRect(Color.White, Offset(w * 0.10f, h * 0.10f), Size(w * 0.80f, h * 0.80f), CornerRadius(20f, 20f))
    drawRoundRect(ink, Offset(w * 0.10f, h * 0.10f), Size(w * 0.80f, h * 0.80f), CornerRadius(20f, 20f), style = Stroke(sw))
    val r = minOf(w, h) * 0.085f
    if (pips == 1) {
        drawCircle(Color(0xFFEF5350), r * 1.25f, Offset(w * 0.50f, h * 0.50f))
    } else {
        drawCircle(ink, r, Offset(w * 0.32f, h * 0.32f))
        drawCircle(ink, r, Offset(w * 0.68f, h * 0.68f))
    }
}

private fun DrawScope.drawCurtain(w: Float, h: Float, fill: Color, ink: Color, sw: Float) {
    drawRoundRect(fill, Offset(w * 0.06f, h * 0.04f), Size(w * 0.88f, h * 0.90f), CornerRadius(14f, 14f))
    drawRoundRect(ink, Offset(w * 0.06f, h * 0.04f), Size(w * 0.88f, h * 0.90f), CornerRadius(14f, 14f), style = Stroke(sw))
    for (i in 1..3) {
        val x = w * (0.06f + 0.88f * i / 4f)
        drawLine(ink.copy(alpha = 0.45f), Offset(x, h * 0.08f), Offset(x, h * 0.90f), sw * 0.75f)
    }
}
