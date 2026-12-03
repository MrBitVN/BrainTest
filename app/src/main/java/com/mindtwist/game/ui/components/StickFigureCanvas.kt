package com.mindtwist.game.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext

@Composable
fun StickFigureIllustration(
    key: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val spriteName = when (key) {
        "runner_stick_figure" -> "car_red"
        "sheep_stick_figure" -> "mouse"
        "calendar_stick_figure" -> "sun"
        "pizza" -> "pizza"
        "apple" -> "apple"
        "cat" -> "cat"
        "lion" -> "lion"
        "bulb" -> "bulb"
        else -> "brain_mascot"
    }
    val bitmap = remember(spriteName) {
        SpriteAssetCache.getOrLoad(context, spriteName)
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = spriteName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            BrainMascotCanvas(modifier = Modifier.fillMaxSize())
        }
    }
}
