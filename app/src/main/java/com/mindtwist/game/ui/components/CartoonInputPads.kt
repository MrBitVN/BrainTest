package com.mindtwist.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.SkyBlue
import com.mindtwist.game.ui.theme.SunnyYellow

@Composable
fun CartoonCounterControl(
    value: Int,
    onValueChange: (Int) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { onValueChange((value - 1).coerceAtLeast(0)) },
                shape = CircleShape,
                color = Color(0xFFFFCDD2),
                border = BorderStroke(2.5.dp, InkDark),
                modifier = Modifier.defaultMinSize(minWidth = 54.dp, minHeight = 54.dp)
            ) {
                Text(
                    text = "-",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(2.5.dp, InkDark),
                modifier = Modifier.defaultMinSize(minWidth = 84.dp, minHeight = 54.dp)
            ) {
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                )
            }

            Surface(
                onClick = { onValueChange(value + 1) },
                shape = CircleShape,
                color = LimeGreenButton,
                border = BorderStroke(2.5.dp, InkDark),
                modifier = Modifier.defaultMinSize(minWidth = 54.dp, minHeight = 54.dp)
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onSubmit,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(2.5.dp, InkDark),
            colors = ButtonDefaults.buttonColors(
                containerColor = SunnyYellow,
                contentColor = InkDark
            ),
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .defaultMinSize(minHeight = 50.dp)
        ) {
            Text(
                text = "SUBMIT",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun CartoonNumpadControl(
    text: String,
    onAppendDigit: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(2.5.dp, InkDark),
                modifier = Modifier.defaultMinSize(minWidth = 140.dp, minHeight = 52.dp)
            ) {
                Text(
                    text = text.ifEmpty { "?" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (text.isEmpty()) InkDark.copy(alpha = 0.35f) else InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }

            Surface(
                onClick = onClear,
                shape = CircleShape,
                color = Color(0xFFFF8A80),
                border = BorderStroke(2.5.dp, InkDark),
                modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 52.dp)
            ) {
                Text(
                    text = "X",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            Surface(
                onClick = onSubmit,
                shape = CircleShape,
                color = LimeGreenButton,
                border = BorderStroke(2.5.dp, InkDark),
                modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 52.dp)
            ) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        val rows = listOf(
            listOf("1", "2", "3", "4", "5"),
            listOf("6", "7", "8", "9", "0")
        )
        rows.forEach { rowDigits ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowDigits.forEach { d ->
                    Surface(
                        onClick = { onAppendDigit(d) },
                        shape = RoundedCornerShape(14.dp),
                        color = SkyBlue.copy(alpha = 0.28f),
                        border = BorderStroke(2.dp, InkDark),
                        modifier = Modifier.defaultMinSize(minWidth = 50.dp, minHeight = 48.dp)
                    ) {
                        Text(
                            text = d,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkDark,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartoonAlphabetControl(
    text: String,
    onSelectLetter: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(2.5.dp, InkDark),
                modifier = Modifier.defaultMinSize(minWidth = 120.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = text.ifEmpty { "?" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
            Surface(
                onClick = onClear,
                shape = CircleShape,
                color = Color(0xFFFF8A80),
                border = BorderStroke(2.dp, InkDark),
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = "X",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            Surface(
                onClick = onSubmit,
                shape = CircleShape,
                color = LimeGreenButton,
                border = BorderStroke(2.dp, InkDark),
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ('A'..'Z').forEach { ch ->
                Surface(
                    onClick = { onSelectLetter(ch.toString()) },
                    shape = CircleShape,
                    color = SunnyYellow.copy(alpha = 0.5f),
                    border = BorderStroke(1.5.dp, InkDark),
                    modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                ) {
                    Text(
                        text = ch.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkDark,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
