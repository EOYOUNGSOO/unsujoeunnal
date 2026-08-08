package com.dept.unsujoeunnal.ui.screens.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.components.PastelListCard
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.model.AmountAssignTiming
import com.dept.unsujoeunnal.data.model.PrizeMode
import com.dept.unsujoeunnal.data.repository.PrizePresetRepository
import com.dept.unsujoeunnal.data.repository.TagRepository
import com.dept.unsujoeunnal.game.LadderPathGenerator
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.ui.theme.CARD_ACCENT_PALETTE
import com.dept.unsujoeunnal.utils.isValidGameName
import com.dept.unsujoeunnal.utils.previewPerWinnerAmount
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WinnerConfigScreen(
    navController: NavController,
    viewModel: GameSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val presetRepository = remember { PrizePresetRepository() }
    val tagRepository = remember { TagRepository() }

    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)
    val storedGroupName by userPreferences.myGroupName.collectAsState(initial = null)

    val selected by viewModel.selectedParticipants.collectAsState()
    val order by viewModel.participantOrder.collectAsState()
    val winnerCount by viewModel.winnerCount.collectAsState()
    val amount by viewModel.selectedPresetAmount.collectAsState()
    val prizeMode by viewModel.prizeMode.collectAsState()
    val amountAssignTiming by viewModel.amountAssignTiming.collectAsState()
    val selectedTag by viewModel.selectedTag.collectAsState()
    val gameName by viewModel.gameName.collectAsState()
    val isManual by viewModel.isGameNameManuallyEdited.collectAsState()

    var isEditingGameName by remember { mutableStateOf(false) }
    var showAddTag by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }
    var customAmountInput by remember { mutableStateOf("") }
    var isCustomAmount by remember { mutableStateOf(false) }

    LaunchedEffect(storedGroupName) {
        viewModel.setGroupName(storedGroupName.orEmpty())
    }

    val presetsFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList()) else presetRepository.observePresets(code)
    }
    val tagsFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList()) else tagRepository.observeTags(code)
    }
    val presets by presetsFlow.collectAsState(initial = emptyList())
    val tags by tagsFlow.collectAsState(initial = emptyList())

    val maxWinners = (selected.size - 1).coerceAtLeast(1)
    val minWinners = 1

    LaunchedEffect(selected.size) {
        viewModel.setWinnerCount(winnerCount)
    }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("당첨 설정") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PastelListCard(accentColor = CARD_ACCENT_PALETTE[0]) {
                Text("당첨 인원", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.setWinnerCount(winnerCount - 1) },
                        enabled = winnerCount > minWinners
                    ) { Text("−") }
                    Text("$winnerCount", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedButton(
                        onClick = { viewModel.setWinnerCount(winnerCount + 1) },
                        enabled = winnerCount < maxWinners
                    ) { Text("+") }
                }
            }

            PastelListCard(accentColor = CARD_ACCENT_PALETTE[1]) {
                Text(
                    "금액 할당 시점",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = amountAssignTiming == AmountAssignTiming.BEFORE_WINNERS,
                        onClick = {
                            viewModel.setAmountAssignTiming(AmountAssignTiming.BEFORE_WINNERS)
                            customAmountInput = ""
                            isCustomAmount = false
                        },
                        label = { Text("결정 전") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        )
                    )
                    FilterChip(
                        selected = amountAssignTiming == AmountAssignTiming.AFTER_WINNERS,
                        onClick = {
                            viewModel.setAmountAssignTiming(AmountAssignTiming.AFTER_WINNERS)
                            customAmountInput = ""
                            isCustomAmount = false
                        },
                        label = { Text("결정 후") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        )
                    )
                }
                Text(
                    text = when (amountAssignTiming) {
                        AmountAssignTiming.BEFORE_WINNERS ->
                            "사다리 시작 전에 금액을 정합니다."
                        AmountAssignTiming.AFTER_WINNERS ->
                            "당첨자 확정 후(예: 커피 구매 후) 결과 화면에서 금액을 할당합니다."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (amountAssignTiming == AmountAssignTiming.BEFORE_WINNERS) {
                PastelListCard(accentColor = CARD_ACCENT_PALETTE[2]) {
                    Text(
                        "분배모드",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prizeMode == PrizeMode.TOTAL_SPLIT,
                            onClick = { viewModel.setPrizeMode(PrizeMode.TOTAL_SPLIT) },
                            label = { Text("총액 분할") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            )
                        )
                        FilterChip(
                            selected = prizeMode == PrizeMode.INDIVIDUAL,
                            onClick = { viewModel.setPrizeMode(PrizeMode.INDIVIDUAL) },
                            label = { Text("개별금액") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            )
                        )
                    }
                    Text(
                        text = when (prizeMode) {
                            PrizeMode.TOTAL_SPLIT -> "선택한 총액을 당첨자끼리 나눠 가집니다."
                            PrizeMode.INDIVIDUAL -> "당첨자마다 선택한 금액을 각각 받습니다."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = when (prizeMode) {
                            PrizeMode.TOTAL_SPLIT -> "당첨금 총액"
                            PrizeMode.INDIVIDUAL -> "1인당 금액"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = !isCustomAmount && amount == preset.amount,
                                onClick = {
                                    isCustomAmount = false
                                    customAmountInput = ""
                                    viewModel.setSelectedPresetAmount(preset.amount)
                                },
                                label = {
                                    Text(
                                        preset.label.ifBlank {
                                            PrizePresetRepository.formatLabel(preset.amount)
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customAmountInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(9)
                            customAmountInput = digits
                            isCustomAmount = digits.isNotEmpty()
                            viewModel.setSelectedPresetAmount(
                                digits.toIntOrNull()?.takeIf { it > 0 }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = {
                            Text(
                                when (prizeMode) {
                                    PrizeMode.TOTAL_SPLIT -> "총액 직접입력"
                                    PrizeMode.INDIVIDUAL -> "1인당 금액 직접입력"
                                }
                            )
                        },
                        supportingText = {
                            Text("숫자만 입력 가능")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        suffix = { Text("원") }
                    )
                    val selectedAmount = amount
                    if (prizeMode == PrizeMode.TOTAL_SPLIT && selectedAmount != null && selectedAmount > 0) {
                        val per = previewPerWinnerAmount(selectedAmount, winnerCount)
                        val rem = selectedAmount % winnerCount.coerceAtLeast(1)
                        Text(
                            text = if (rem == 0) {
                                "총 ${PrizePresetRepository.formatLabel(selectedAmount)} → " +
                                    "당첨 ${winnerCount}명 × ${PrizePresetRepository.formatLabel(per)}"
                            } else {
                                "총 ${PrizePresetRepository.formatLabel(selectedAmount)} → " +
                                    "당첨 ${winnerCount}명 분할 " +
                                    "(1인 ${PrizePresetRepository.formatLabel(per)}~" +
                                    "${PrizePresetRepository.formatLabel(per + 1)}, 합계 일치)"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    if (prizeMode == PrizeMode.INDIVIDUAL && selectedAmount != null && selectedAmount > 0) {
                        Text(
                            text = "당첨 ${winnerCount}명 × ${PrizePresetRepository.formatLabel(selectedAmount)} = " +
                                "합계 ${PrizePresetRepository.formatLabel(selectedAmount * winnerCount)}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            PastelListCard(accentColor = CARD_ACCENT_PALETTE[3]) {
                Text("목적태그", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tags.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag.label,
                            onClick = { viewModel.onTagChanged(tag.id, tag.label) },
                            label = { Text(tag.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            )
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showAddTag = !showAddTag },
                        label = { Text("+ 태그추가") }
                    )
                }
                if (showAddTag) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newTagInput,
                            onValueChange = { newTagInput = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("새 태그") }
                        )
                        Button(
                            onClick = {
                                val code = groupCode ?: return@Button
                                scope.launch {
                                    val result = tagRepository.addTag(code, newTagInput)
                                    result.onSuccess { tag ->
                                        viewModel.onTagChanged(tag.id, tag.label)
                                        newTagInput = ""
                                        showAddTag = false
                                    }
                                }
                            },
                            enabled = newTagInput.trim().isNotEmpty()
                        ) { Text("추가") }
                    }
                }
            }

            PastelListCard(accentColor = CARD_ACCENT_PALETTE[4]) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "게임명",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { isEditingGameName = !isEditingGameName }) {
                        Icon(Icons.Filled.Edit, contentDescription = "게임명 수정", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = gameName,
                    onValueChange = { viewModel.onGameNameManuallyChanged(it) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = isEditingGameName || isManual,
                    singleLine = true,
                    supportingText = {
                        if (!isValidGameName(gameName)) {
                            Text("게임명을 입력해주세요", color = MaterialTheme.colorScheme.error)
                        } else if (isManual) {
                            Text("직접 수정됨 — 태그 변경 시 자동 갱신되지 않습니다")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    val participants = order.ifEmpty { selected.toList() }
                    val result = runCatching {
                        LadderPathGenerator.generate(
                            participants = participants,
                            winnerCount = winnerCount
                        )
                    }.getOrElse {
                        // 최후 재시도 — 그래도 실패하면 조용히 중단 (프로세스 크래시 방지)
                        runCatching {
                            LadderPathGenerator.generate(
                                participants = participants,
                                winnerCount = winnerCount,
                                rows = 11,
                                rungProbability = 0.35
                            )
                        }.getOrNull()
                    } ?: return@Button
                    viewModel.setLadderResult(result)
                    navController.navigate(Routes.LADDER_GAME)
                },
                enabled = viewModel.canStartLadder() && isValidGameName(gameName),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    disabledContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                )
            ) {
                Text("사다리 시작")
            }
        }
    }
}
