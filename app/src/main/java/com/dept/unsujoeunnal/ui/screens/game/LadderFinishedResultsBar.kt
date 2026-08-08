package com.dept.unsujoeunnal.ui.screens.game

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.dept.unsujoeunnal.game.LadderResult

/**
 * 한 명씩 완료된 결과를 화면 하단에 표시 (당첨/미당첨).
 */
@Composable
fun LadderFinishedResultsBar(
    participants: List<String>,
    characters: Map<String, String>,
    ladder: LadderResult,
    finishedOrder: List<Int>,
    modifier: Modifier = Modifier
) {
    if (finishedOrder.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "실행 결과",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            finishedOrder.forEach { index ->
                val name = participants.getOrNull(index) ?: return@forEach
                val isWinner = name in ladder.winnerParticipants
                val color = ladderTraceColor(index)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(color.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${characters[name].orEmpty()} $name",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isWinner) "당첨" else "미당첨",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isWinner) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
                        }
                    )
                }
            }
        }
    }
}
