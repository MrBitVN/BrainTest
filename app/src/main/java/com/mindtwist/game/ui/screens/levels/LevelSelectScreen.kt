package com.mindtwist.game.ui.screens.levels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.UserProgress
import com.mindtwist.game.ui.components.LimeGreenButton
import com.mindtwist.game.ui.components.NotebookHeaderDivider
import com.mindtwist.game.ui.components.NotebookPageContainer
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.theme.TwistOrange

@Composable
fun LevelSelectScreen(
    puzzles: List<Puzzle>,
    progress: UserProgress,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    val gridState = rememberLazyGridState()

    LaunchedEffect(progress.currentLevelId, puzzles.size) {
        val index = puzzles.indexOfFirst { it.id == progress.currentLevelId }
        if (index >= 0) {
            gridState.scrollToItem(index)
        }
    }

    NotebookPageContainer {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = SunnyYellow,
                    border = BorderStroke(2.dp, InkDark),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = InkDark,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text(
                    text = "LEVELS",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(2.dp, InkDark)
                ) {
                    Text(
                        text = "${progress.solvedLevelIds.size}/${puzzles.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            NotebookHeaderDivider()

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(puzzles, key = { _, p -> p.id }) { _, puzzle ->
                    val isSolved = puzzle.id in progress.solvedLevelIds
                    val isCurrent = puzzle.id == progress.currentLevelId
                    val isUnlocked = progress.isLevelUnlocked(puzzle.id)

                    val containerColor = when {
                        isCurrent -> Color(0xFFFFA74C)
                        isSolved -> LimeGreenButton
                        else -> Color.White
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = containerColor),
                        border = BorderStroke(2.dp, InkDark),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .then(
                                if (isUnlocked) {
                                    Modifier.clickable { onSelectLevel(puzzle.id) }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${puzzle.id}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isUnlocked) InkDark else InkDark.copy(alpha = 0.45f)
                            )

                            if (isSolved) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Solved",
                                    tint = InkDark,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.BottomEnd)
                                )
                            } else if (!isUnlocked) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = InkDark,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.BottomEnd)
                                )
                            } else if (isCurrent) {
                                Text(
                                    text = "★",
                                    color = TwistOrange,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
