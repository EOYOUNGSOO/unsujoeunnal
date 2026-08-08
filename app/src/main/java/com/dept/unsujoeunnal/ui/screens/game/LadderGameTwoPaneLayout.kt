package com.dept.unsujoeunnal.ui.screens.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dept.unsujoeunnal.game.LadderResult
import com.dept.unsujoeunnal.ui.theme.DeviceLayoutType
import com.dept.unsujoeunnal.ui.theme.LocalWindowSizeClass
import com.dept.unsujoeunnal.ui.theme.toDeviceLayoutType

/**
 * Expanded(폴더블 펼침 등)에서는 좌측 참여자 요약 + 우측 사다리 애니메이션 2단 분할.
 */
@Composable
fun LadderGameTwoPaneHost(
    participants: List<String>,
    characters: Map<String, String>,
    ladder: LadderResult?,
    phase: String,
    progressByIndex: Map<Int, Float>,
    finishedOrder: List<Int>,
    reveal: Boolean,
    clickEnabled: Boolean,
    isLandscape: Boolean,
    onCharacterClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutType = LocalWindowSizeClass.current.toDeviceLayoutType()
    if (layoutType == DeviceLayoutType.EXPANDED) {
        Row(modifier = modifier.fillMaxSize()) {
            ParticipantRecapPanel(
                participants = participants,
                characters = characters,
                progressByIndex = progressByIndex,
                clickEnabled = clickEnabled,
                onCharacterClick = onCharacterClick,
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight()
            )
            VerticalDivider()
            LadderAnimationPanel(
                participants = participants,
                characters = characters,
                ladder = ladder,
                phase = phase,
                progressByIndex = progressByIndex,
                finishedOrder = finishedOrder,
                reveal = reveal,
                clickEnabled = clickEnabled,
                isLandscape = isLandscape,
                onCharacterClick = onCharacterClick,
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight()
            )
        }
    } else {
        LadderAnimationPanel(
            participants = participants,
            characters = characters,
            ladder = ladder,
            phase = phase,
            progressByIndex = progressByIndex,
            finishedOrder = finishedOrder,
            reveal = reveal,
            clickEnabled = clickEnabled,
            isLandscape = isLandscape,
            onCharacterClick = onCharacterClick,
            modifier = modifier.fillMaxSize()
        )
    }
}

@Composable
fun ParticipantRecapPanel(
    participants: List<String>,
    characters: Map<String, String>,
    progressByIndex: Map<Int, Float> = emptyMap(),
    clickEnabled: Boolean = false,
    onCharacterClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(12.dp)
    ) {
        Text(
            text = "참여자 ${participants.size}명",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "캐릭터를 눌러 한 명씩 출발",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(participants.size, key = { participants[it] }) { index ->
                val name = participants[index]
                val done = (progressByIndex[index] ?: 0f) >= 1f
                val running = (progressByIndex[index] ?: 0f).let { it > 0f && it < 1f }
                val color = ladderTraceColor(index)
                TextButton(
                    onClick = { onCharacterClick(index) },
                    enabled = clickEnabled && !done && !running,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildString {
                            append(characters[name].orEmpty())
                            append(" ")
                            append(name)
                            when {
                                done -> append(" · 완료")
                                running -> append(" · 진행중")
                                else -> append(" · 탭하여 출발")
                            }
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (!done) color else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )
                }
            }
        }
    }
}

@Composable
fun LadderAnimationPanel(
    participants: List<String>,
    characters: Map<String, String>,
    ladder: LadderResult?,
    phase: String,
    progressByIndex: Map<Int, Float>,
    finishedOrder: List<Int>,
    reveal: Boolean,
    clickEnabled: Boolean,
    isLandscape: Boolean,
    onCharacterClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "사다리 게임",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = when (phase) {
                "select" -> "캐릭터를 눌러 한 명씩 실행하세요 (당첨자 전원 확인 후 나머지 일괄)"
                "run" -> "이동 중…"
                "batch" -> "당첨자 전원 확인! 나머지 일괄 실행 중…"
                "reveal" -> "결과 확인"
                else -> ""
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when {
                ladder == null -> {
                    Text("사다리 준비 중...")
                }

                participants.size <= 10 -> {
                    LadderCanvas(
                        participants = participants,
                        characters = characters,
                        result = ladder,
                        progressByIndex = progressByIndex,
                        onCharacterClick = onCharacterClick,
                        clickEnabled = clickEnabled,
                        isLandscape = isLandscape,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    LadderProgressCards(
                        participants = participants,
                        characters = characters,
                        result = ladder,
                        progressByIndex = progressByIndex,
                        reveal = reveal,
                        clickEnabled = clickEnabled,
                        onCharacterClick = onCharacterClick,
                        isLandscape = isLandscape,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        if (ladder != null && finishedOrder.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            LadderFinishedResultsBar(
                participants = participants,
                characters = characters,
                ladder = ladder,
                finishedOrder = finishedOrder,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
