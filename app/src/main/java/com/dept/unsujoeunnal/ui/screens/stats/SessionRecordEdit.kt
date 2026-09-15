package com.dept.unsujoeunnal.ui.screens.stats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dept.unsujoeunnal.data.model.GameSessionSummary
import com.dept.unsujoeunnal.data.model.PrizeMode
import com.dept.unsujoeunnal.data.repository.GameSessionRepository
import com.dept.unsujoeunnal.ui.screens.game.characterForName
import kotlinx.coroutines.launch

private enum class SessionEditAction {
    PARTICIPANTS,
    WINNERS,
    AMOUNTS,
    DELETE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionRecordActions(
    groupCode: String,
    session: GameSessionSummary,
    allMembers: List<String>,
    onMessage: suspend (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val repository = remember { GameSessionRepository() }
    var action by remember(session.id) { mutableStateOf<SessionEditAction?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        TextButton(
            onClick = { action = SessionEditAction.PARTICIPANTS },
            enabled = !isSaving
        ) { Text("참가자 수정") }
        TextButton(
            onClick = { action = SessionEditAction.WINNERS },
            enabled = !isSaving
        ) { Text("당첨자 수정") }
        TextButton(
            onClick = { action = SessionEditAction.AMOUNTS },
            enabled = !isSaving
        ) { Text("금액 수정") }
        TextButton(
            onClick = { action = SessionEditAction.DELETE },
            enabled = !isSaving
        ) {
            Text("삭제", color = MaterialTheme.colorScheme.error)
        }
    }

    when (action) {
        SessionEditAction.PARTICIPANTS -> {
            EditParticipantsDialog(
                session = session,
                allMembers = allMembers,
                isSaving = isSaving,
                onDismiss = { if (!isSaving) action = null },
                onConfirm = { selected ->
                    scope.launch {
                        isSaving = true
                        val result = saveParticipants(repository, groupCode, session, selected)
                        isSaving = false
                        result.fold(
                            onSuccess = {
                                action = null
                                onMessage("참가자를 수정했습니다")
                            },
                            onFailure = { onMessage(it.message ?: "참가자 수정에 실패했습니다") }
                        )
                    }
                }
            )
        }
        SessionEditAction.WINNERS -> {
            EditWinnersDialog(
                session = session,
                isSaving = isSaving,
                onDismiss = { if (!isSaving) action = null },
                onConfirm = { winners ->
                    scope.launch {
                        isSaving = true
                        val result = saveWinners(repository, groupCode, session, winners)
                        isSaving = false
                        result.fold(
                            onSuccess = {
                                action = null
                                onMessage("당첨자를 수정했습니다")
                            },
                            onFailure = { onMessage(it.message ?: "당첨자 수정에 실패했습니다") }
                        )
                    }
                }
            )
        }
        SessionEditAction.AMOUNTS -> {
            EditAmountsDialog(
                session = session,
                isSaving = isSaving,
                onDismiss = { if (!isSaving) action = null },
                onConfirm = { amounts ->
                    scope.launch {
                        isSaving = true
                        val result = repository.updateGameSessionRecord(
                            groupCode = groupCode,
                            sessionId = session.id,
                            participantIds = session.participantIds,
                            characterMap = session.characterMap,
                            winnerIds = session.winnerIds,
                            winnerCount = session.winnerIds.size,
                            amounts = amounts,
                            prizeMode = PrizeMode.INDIVIDUAL
                        )
                        isSaving = false
                        result.fold(
                            onSuccess = {
                                action = null
                                onMessage("금액을 수정했습니다")
                            },
                            onFailure = { onMessage(it.message ?: "금액 수정에 실패했습니다") }
                        )
                    }
                }
            )
        }
        SessionEditAction.DELETE -> {
            AlertDialog(
                onDismissRequest = { if (!isSaving) action = null },
                title = { Text("기록 삭제") },
                text = {
                    Text("「${session.gameName.ifBlank { "이름 없음" }}」 기록을 삭제할까요?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                isSaving = true
                                val result = repository.deleteGameSession(groupCode, session.id)
                                isSaving = false
                                result.fold(
                                    onSuccess = {
                                        action = null
                                        onMessage("기록을 삭제했습니다")
                                    },
                                    onFailure = { onMessage(it.message ?: "삭제에 실패했습니다") }
                                )
                            }
                        },
                        enabled = !isSaving
                    ) {
                        Text("삭제", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { action = null },
                        enabled = !isSaving
                    ) { Text("취소") }
                }
            )
        }
        null -> Unit
    }
}

@Composable
private fun EditParticipantsDialog(
    session: GameSessionSummary,
    allMembers: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val options = remember(session.id, allMembers) {
        (allMembers + session.participantIds).distinct().sorted()
    }
    var selected by remember(session.id) {
        mutableStateOf(session.participantIds.toSet())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("참가자 수정") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "참가할 부서원을 선택하세요 (2명 이상)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                options.forEach { name ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = if (name in selected) selected - name else selected + name
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = name in selected,
                            onCheckedChange = { checked ->
                                selected = if (checked) selected + name else selected - name
                            }
                        )
                        Text(text = name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected.toList().sorted()) },
                enabled = !isSaving && selected.size >= 2
            ) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("취소") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditWinnersDialog(
    session: GameSessionSummary,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    var selected by remember(session.id) {
        mutableStateOf(session.winnerIds.toSet())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("당첨자 수정") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "참가자 중 당첨자를 선택하세요 (1명 이상)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    session.participantIds.forEach { name ->
                        val checked = name in selected
                        FilterChip(
                            selected = checked,
                            onClick = {
                                selected = if (checked) selected - name else selected + name
                            },
                            label = { Text(name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected.toList()) },
                enabled = !isSaving && selected.isNotEmpty()
            ) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("취소") }
        }
    )
}

@Composable
private fun EditAmountsDialog(
    session: GameSessionSummary,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<Pair<String, Int>>) -> Unit
) {
    val winners = session.winnerIds
    var inputs by remember(session.id) {
        mutableStateOf(
            winners.associateWith { name ->
                session.amountByMember[name]?.takeIf { it > 0 }?.toString().orEmpty()
            }
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("금액 수정") },
        text = {
            if (winners.isEmpty()) {
                Text("당첨자가 없습니다. 먼저 당첨자를 지정하세요.")
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    winners.forEach { name ->
                        OutlinedTextField(
                            value = inputs[name].orEmpty(),
                            onValueChange = { value ->
                                if (value.all { it.isDigit() } && value.length <= 9) {
                                    inputs = inputs + (name to value)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(name) },
                            suffix = { Text("원") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amounts = winners.mapNotNull { name ->
                        val amount = inputs[name]?.toIntOrNull() ?: return@mapNotNull null
                        if (amount <= 0) return@mapNotNull null
                        name to amount
                    }
                    onConfirm(amounts)
                },
                enabled = !isSaving && winners.isNotEmpty() &&
                    winners.all { (inputs[it]?.toIntOrNull() ?: 0) > 0 }
            ) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("취소") }
        }
    )
}

private suspend fun saveParticipants(
    repository: GameSessionRepository,
    groupCode: String,
    session: GameSessionSummary,
    selected: List<String>
): Result<Unit> {
    if (selected.size < 2) {
        return Result.failure(IllegalArgumentException("참가자는 2명 이상이어야 합니다."))
    }
    var winners = session.winnerIds.filter { it in selected }
    if (winners.isEmpty()) {
        winners = listOf(selected.first())
    }
    val characterMap = selected.associateWith { name ->
        session.characterMap[name] ?: characterForName(name)
    }
    val amounts = session.amountByMember
        .filterKeys { it in winners }
        .map { it.key to it.value }
    return repository.updateGameSessionRecord(
        groupCode = groupCode,
        sessionId = session.id,
        participantIds = selected,
        characterMap = characterMap,
        winnerIds = winners,
        winnerCount = winners.size,
        amounts = amounts,
        prizeMode = session.prizeMode
    )
}

private suspend fun saveWinners(
    repository: GameSessionRepository,
    groupCode: String,
    session: GameSessionSummary,
    winners: List<String>
): Result<Unit> {
    if (winners.isEmpty()) {
        return Result.failure(IllegalArgumentException("당첨자를 1명 이상 선택해주세요."))
    }
    if (!session.participantIds.containsAll(winners)) {
        return Result.failure(IllegalArgumentException("당첨자는 참가자 중에서만 선택할 수 있습니다."))
    }
    val amounts = session.amountByMember
        .filterKeys { it in winners }
        .map { it.key to it.value }
    return repository.updateGameSessionRecord(
        groupCode = groupCode,
        sessionId = session.id,
        participantIds = session.participantIds,
        characterMap = session.characterMap,
        winnerIds = winners,
        winnerCount = winners.size,
        amounts = amounts,
        prizeMode = session.prizeMode
    )
}
