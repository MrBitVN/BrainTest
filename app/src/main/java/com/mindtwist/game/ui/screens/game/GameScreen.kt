package com.mindtwist.game.ui.screens.game

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mindtwist.game.ui.components.ConfettiOverlay
import com.mindtwist.game.ui.components.LimeGreenButton
import com.mindtwist.game.ui.components.NotebookHeaderDivider
import com.mindtwist.game.ui.components.NotebookPageContainer
import com.mindtwist.game.ui.components.VictoryScreenOverlay
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.SkyBlue
import com.mindtwist.game.ui.theme.SunnyYellow
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onNavigateHome: () -> Unit,
    onNavigateLevels: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateStore: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val activity = LocalActivity.current
    val shakeOffset = remember { Animatable(0f) }
    var showVictoryDialog by remember(uiState.puzzle?.id) { mutableStateOf(false) }

    LaunchedEffect(uiState.isSolved, uiState.puzzle?.id) {
        if (uiState.isSolved) {
            showVictoryDialog = false
            delay(900L)
            showVictoryDialog = true
        } else {
            showVictoryDialog = false
        }
    }

    LaunchedEffect(uiState.wrongFeedbackToken) {
        if (uiState.wrongFeedbackToken > 0L) {
            if (uiState.vibrationEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            val keyframes = listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f)
            for (target in keyframes) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 38))
            }
        }
    }

    NotebookPageContainer {
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@NotebookPageContainer
        }

        val puzzle = uiState.puzzle
        if (puzzle == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = uiState.errorMessage ?: "Unable to load puzzle.",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onNavigateHome) {
                        Text("Back to Home")
                    }
                }
            }
            return@NotebookPageContainer
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Notebook Bar: Settings, Detail (••• -> Levels), LEVEL X, Bulbs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = onNavigateSettings,
                            shape = CircleShape,
                            color = SunnyYellow,
                            border = BorderStroke(2.dp, InkDark),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = InkDark,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Surface(
                            onClick = onNavigateLevels,
                            shape = CircleShape,
                            color = SunnyYellow,
                            border = BorderStroke(2.dp, InkDark),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Levels",
                                tint = InkDark,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Text(
                        text = "LEVEL ${puzzle.id}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkDark
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(2.dp, InkDark),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable { viewModel.setHintDialogVisible(true) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${uiState.bulbs}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkDark
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            LightBulbIcon(modifier = Modifier.size(22.dp))
                        }
                    }
                }

                NotebookHeaderDivider()

                AnimatedContent(
                    targetState = puzzle.id,
                    transitionSpec = {
                        (slideInHorizontally { it / 3 } + fadeIn(tween(220)))
                            .togetherWith(slideOutHorizontally { -it / 3 } + fadeOut(tween(180)))
                    },
                    label = "level_transition",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) { animatedPuzzleId ->
                    Column(modifier = Modifier.fillMaxSize()) {
                        val handler = viewModel.getHandler()

                        if (handler?.handlesQuestionHeader != true) {
                            Text(
                                text = puzzle.question.takeIf { animatedPuzzleId == puzzle.id } ?: puzzle.question,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InkDark,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        if (uiState.wrongMessage != null) {
                            Text(
                                text = uiState.wrongMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                        ) {
                            handler?.RenderScene(
                                puzzle = puzzle,
                                progressState = uiState.progressState,
                                onGesture = viewModel::onGesture,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Bottom Cartoon Action Bar: Hint, Watch Ad +1, Skip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { viewModel.setHintDialogVisible(true) },
                        shape = CircleShape,
                        color = SkyBlue.copy(alpha = 0.35f),
                        border = BorderStroke(2.5.dp, InkDark),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Hint",
                            tint = InkDark,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Surface(
                        onClick = { viewModel.onWatchAdForBulb(activity) },
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFCE93D8).copy(alpha = 0.45f),
                        border = BorderStroke(2.5.dp, InkDark),
                        modifier = Modifier.defaultMinSize(minWidth = 72.dp, minHeight = 52.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "+1",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkDark
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            LightBulbIcon(modifier = Modifier.size(20.dp))
                        }
                    }

                    Surface(
                        onClick = viewModel::onSkipLevel,
                        shape = CircleShape,
                        color = Color(0xFFFF8A80).copy(alpha = 0.55f),
                        border = BorderStroke(2.5.dp, InkDark),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Skip Level",
                            tint = InkDark,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            ConfettiOverlay(visible = uiState.isSolved)

            // Big green checkmark shown on the scene immediately when solved
            AnimatedVisibility(
                visible = uiState.isSolved && !showVictoryDialog,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = CircleShape,
                    color = LimeGreenButton,
                    border = BorderStroke(4.dp, InkDark),
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(110.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Correct",
                        tint = InkDark,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
            // Victory screen right on the notebook page (confetti + clapping arms + punchline + NEXT)
            if (showVictoryDialog && !uiState.isCampaignComplete) {
                VictoryScreenOverlay(
                    levelId = puzzle.id,
                    punchline = uiState.successMessage,
                    onNextClick = { viewModel.onNextLevel(activity) },
                    onWatchAdClick = { viewModel.onWatchAdForBulb(activity) }
                )
            }
        }
    }

    // Coming soon screen/dialog after last level
    if (uiState.isCampaignComplete) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = "Coming Soon!",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Text(
                    text = "You've solved all ${uiState.totalLevels} available levels! More mind-bending puzzles are coming soon.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(onClick = onNavigateLevels) {
                    Text("Levels")
                }
            },
            dismissButton = {
                TextButton(onClick = onNavigateHome) {
                    Text("Home")
                }
            }
        )
    }

    // 2-tier Hint & Skip dialog
    if (uiState.showHintDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setHintDialogVisible(false) },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LightBulbIcon(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hints (Bulbs: ${uiState.bulbs})", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (uiState.hintTier >= 1) {
                        Text(
                            text = "Hint 1: ${uiState.puzzle?.hint1.orEmpty()}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (uiState.hintTier >= 2) {
                        Text(
                            text = "Hint 2: ${uiState.puzzle?.hint2.orEmpty()}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (uiState.hintTier == 0) {
                        Text(
                            text = "Need a nudge? Spend 1 bulb for a hint or to skip this level.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (!uiState.hintStatusMessage.isNullOrBlank()) {
                        Text(
                            text = uiState.hintStatusMessage!!,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    HorizontalDivider()

                    if (uiState.bulbs > 0) {
                        if (uiState.hintTier < 2) {
                            Button(
                                onClick = viewModel::onUseHint,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val label = if (uiState.hintTier == 0) {
                                    "Hint 1 (1 bulb)"
                                } else {
                                    "Exact Hint 2 (1 bulb)"
                                }
                                Text(label)
                            }
                        }
                        OutlinedButton(
                            onClick = viewModel::onSkipLevel,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Skip level (1 bulb)")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.onWatchAdForBulb(activity) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Watch ad for +1 bulb")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.setHintDialogVisible(false)
                                onNavigateStore()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Buy bulbs")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.setHintDialogVisible(false) }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun LightBulbIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val bulbRadius = size.minDimension * 0.32f
        val bulbCenter = Offset(cx, size.height * 0.4f)
        drawCircle(color = SunnyYellow, radius = bulbRadius, center = bulbCenter)
        drawCircle(
            color = Color(0xFF22223B),
            radius = bulbRadius,
            center = bulbCenter,
            style = Stroke(width = 3.5f)
        )
        drawLine(
            color = Color(0xFF22223B),
            start = Offset(cx - bulbRadius * 0.45f, size.height * 0.78f),
            end = Offset(cx + bulbRadius * 0.45f, size.height * 0.78f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF22223B),
            start = Offset(cx - bulbRadius * 0.35f, size.height * 0.90f),
            end = Offset(cx + bulbRadius * 0.35f, size.height * 0.90f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
    }
}
