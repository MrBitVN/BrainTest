package com.mindtwist.game.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindtwist.game.ui.components.BrainMascotCanvas
import com.mindtwist.game.ui.components.NotebookHeaderDivider
import com.mindtwist.game.ui.components.NotebookPageContainer
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.components.LimeGreenButton

@Composable
fun HomeScreen(
    currentLevelId: Int,
    bulbs: Int,
    onPlayClick: () -> Unit,
    onLevelsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    NotebookPageContainer {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top notebook bar: Settings, Detail (••• -> Levels), Bulbs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = onSettingsClick,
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
                        onClick = onLevelsClick,
                        shape = CircleShape,
                        color = SunnyYellow,
                        border = BorderStroke(2.dp, InkDark),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "All Levels",
                            tint = InkDark,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(2.dp, InkDark)
                ) {
                    Text(
                        text = "$bulbs Bulbs",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            NotebookHeaderDivider()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "MIND TWIST",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "ARE YOU READY TO TEST YOUR BRAIN?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onPlayClick,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(2.5.dp, InkDark),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LimeGreenButton,
                        contentColor = InkDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .defaultMinSize(minHeight = 64.dp)
                ) {
                    Text(
                        text = "LEVEL $currentLevelId",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                BrainMascotCanvas(
                    modifier = Modifier.size(140.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onLevelsClick,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(2.dp, InkDark),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunnyYellow,
                        contentColor = InkDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = "ALL LEVELS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
