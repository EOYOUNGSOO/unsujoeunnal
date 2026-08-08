package com.dept.unsujoeunnal.ui.screens.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dept.unsujoeunnal.game.LadderResult

@Composable
fun LadderProgressCards(
    participants: List<String>,
    characters: Map<String, String>,
    result: LadderResult,
    progressByIndex: Map<Int, Float>,
    reveal: Boolean,
    clickEnabled: Boolean,
    onCharacterClick: (Int) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val columns = if (isLandscape) 4 else 2
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(participants, key = { _, name -> name }) { index, name ->
            val isWinner = name in result.winnerParticipants
            val cardProgress = (progressByIndex[index] ?: 0f).coerceIn(0f, 1f)
            val done = cardProgress >= 1f
            val running = cardProgress > 0f && cardProgress < 1f
            val canClick = clickEnabled && !done && !running

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        reveal && isWinner -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                        canClick -> ladderTraceColor(index).copy(alpha = 0.12f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = canClick) { onCharacterClick(index) }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "${characters[name] ?: ""} $name",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LinearProgressIndicator(
                        progress = { cardProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        color = ladderTraceColor(index)
                    )
                    Text(
                        text = when {
                            reveal && done -> if (isWinner) "당첨" else "미당첨"
                            done -> "완료"
                            running -> "이동 중…"
                            else -> "탭하여 출발"
                        },
                        color = when {
                            reveal && isWinner -> MaterialTheme.colorScheme.secondary
                            canClick -> ladderTraceColor(index)
                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        },
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}
