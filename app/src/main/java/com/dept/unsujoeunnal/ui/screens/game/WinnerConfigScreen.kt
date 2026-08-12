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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.components.PastelListCard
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
import com.dept.unsujoeunnal.data.model.WinnerConfigPreset
import com.dept.unsujoeunnal.data.repository.AuthRepository
import com.dept.unsujoeunnal.data.repository.PrizePresetRepository
import com.dept.unsujoeunnal.data.repository.TagRepository
import com.dept.unsujoeunnal.data.repository.WinnerConfigPresetRepository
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
    val snackbarHostState = remember { SnackbarHostState() }
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val presetRepository = remember { PrizePresetRepository() }
    val tagRepository = remember { TagRepository() }
    val configPresetRepository = remember { WinnerConfigPresetRepository() }
    val authRepository = remember { AuthRepository() }

    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)
    val storedGroupName by userPreferences.myGroupName.collectAsState(initial = null)

    val selected by viewModel.selectedParticipants.collectAsState()
    val order by viewModel.participantOrder.collectAsState()
    val winnerCount by viewModel.winnerCount.collectAsState()
    val amount by viewModel.selectedPresetAmount.collectAsState()
    val prizeMode by viewModel.prizeMode.collectAsState()
    val amountAssignTiming by viewModel.amountAssignTiming.collectAsState()
    val selectedTag by viewModel.selectedTag.collectAsState()
    val selectedTagId by viewModel.selectedTagId.collectAsState()
    val gameName by viewModel.gameName.collectAsState()
    val isManual by viewModel.isGameNameManuallyEdited.collectAsState()
    val activeConfigPresetId by viewModel.activeConfigPresetId.collectAsState()

    var isEditingGameName by remember { mutableStateOf(false) }
    var showAddTag by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }
    var customAmountInput by remember { mutableStateOf("") }
    var isCustomAmount by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var savePresetName by remember { mutableStateOf("") }
    var pendingDeletePreset by remember { mutableStateOf<WinnerConfigPreset?>(null) }
    var isSavingPreset by remember { mutableStateOf(false) }

    LaunchedEffect(storedGroupName) {
        viewModel.setGroupName(storedGroupName.orEmpty())
        viewModel.ensureDefaultGameName()
    }

    val presetsFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList()) else presetRepository.observePresets(code)
    }
    val tagsFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList()) else tagRepository.observeTags(code)
    }
    val configPresetsFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList())
        else configPresetRepository.observePresets(code)
    }
    val presets by presetsFlow.collectAsState(initial = emptyList())
    val tags by tagsFlow.collectAsState(initial = emptyList())
    val configPresets by configPresetsFlow.collectAsState(initial = emptyList())

    val maxWinners = (selected.size - 1).coerceAtLeast(1)
    val minWinners = 1

    LaunchedEffect(selected.size) {
        viewModel.clampWinnerCountToParticipants()
        viewModel.ensureDefaultGameName()
    }

    // Compose가 구독 중인 상태로 시작 가능 여부를 계산 (canStartLadder()만 호출하면 갱신이 누락될 수 있음)
    val selectedAmount = amount
    val startBlockReason = when {
        selected.size < 2 -> "참여자는 2명 이상이어야 합니다"
        winnerCount !in 1 until selected.size ->
            "당첨 인원은 1명 이상, 참여자보다 적어야 합니다"
        amountAssignTiming == AmountAssignTiming.BEFORE_WINNERS &&
            (selectedAmount == null || selectedAmount <= 0) ->
            "결정 전 모드에서는 금액을 선택하거나 입력하세요"
        !isValidGameName(gameName) -> "게임명을 입력해주세요"
        else -> null
    }
    val canStart = startBlockReason == null

    val draftConfigPreset = WinnerConfigPreset(
        winnerCount = winnerCount,
        amountAssignTiming = amountAssignTiming,
        prizeMode = prizeMode,
        tagId = selectedTagId,
        tagLabel = selectedTag
    )

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
            PastelListCard(accentColor = CARD_ACCENT_PALETTE[5]) {
                Text(
                    "설정 프리셋",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "당첨인원·할당시점·분배모드·목적태그를 최대 ${WinnerConfigPresetRepository.MAX_PRESETS}개까지 저장합니다.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
                if (configPresets.isEmpty()) {
                    Text(
                        text = "저장된 프리셋이 없습니다.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        configPresets.forEach { preset ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = activeConfigPresetId == preset.id,
                                    onClick = { viewModel.applyWinnerConfigPreset(preset) },
                                    label = {
                                        Text(
                                            preset.name.ifBlank {
                                                WinnerConfigPresetRepository.defaultName(preset)
                                            }
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                )
                                IconButton(
                                    onClick = { pendingDeletePreset = preset }
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "프리셋 삭제",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        savePresetName = WinnerConfigPresetRepository.defaultName(draftConfigPreset)
                        showSavePresetDialog = true
                    },
                    enabled = !groupCode.isNullOrBlank() &&
                        configPresets.size < WinnerConfigPresetRepository.MAX_PRESETS &&
                        !isSavingPreset,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (configPresets.size >= WinnerConfigPresetRepository.MAX_PRESETS) {
                            "프리셋 ${WinnerConfigPresetRepository.MAX_PRESETS}개 한도"
                        } else {
                            "현재 설정 저장 (${configPresets.size}/${WinnerConfigPresetRepository.MAX_PRESETS})"
                        }
                    )
                }
            }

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
                    if (presets.isEmpty()) {
                        Text(
                            text = "등록된 금액 프리셋이 없습니다. 아래에 직접 입력하거나, 설정 > 상품 프리셋에서 추가하세요.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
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
                    enabled = true,
                    singleLine = true,
                    supportingText = {
                        if (!isValidGameName(gameName)) {
                            Text("게임명을 입력해주세요", color = MaterialTheme.colorScheme.error)
                        } else if (isManual) {
                            Text("직접 수정됨 — 태그 변경 시 자동 갱신되지 않습니다")
                        } else {
                            Text("자동 생성됨 — 수정하면 수동 모드로 전환됩니다")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (startBlockReason != null) {
                Text(
                    text = startBlockReason,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Button(
                onClick = {
                    if (!canStart) return@Button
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
                enabled = canStart,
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

    if (showSavePresetDialog) {
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("설정 프리셋 저장") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "이름(선택). 비우면 자동 요약으로 저장됩니다.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    OutlinedTextField(
                        value = savePresetName,
                        onValueChange = { savePresetName = it.take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("프리셋 이름") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val code = groupCode ?: return@TextButton
                        showSavePresetDialog = false
                        scope.launch {
                            isSavingPreset = true
                            authRepository.ensureAnonymousSignIn()
                            val result = configPresetRepository.addPreset(
                                groupCode = code,
                                preset = draftConfigPreset.copy(name = savePresetName.trim())
                            )
                            isSavingPreset = false
                            result.fold(
                                onSuccess = {
                                    snackbarHostState.showSnackbar("설정 프리셋을 저장했습니다")
                                },
                                onFailure = { error ->
                                    snackbarHostState.showSnackbar(
                                        error.message ?: "저장에 실패했습니다"
                                    )
                                }
                            )
                        }
                    },
                    enabled = !isSavingPreset
                ) {
                    Text("저장")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("취소")
                }
            }
        )
    }

    pendingDeletePreset?.let { preset ->
        AlertDialog(
            onDismissRequest = { pendingDeletePreset = null },
            title = { Text("프리셋 삭제") },
            text = {
                Text(
                    "「${preset.name.ifBlank { WinnerConfigPresetRepository.defaultName(preset) }}」을(를) 삭제할까요?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val code = groupCode
                        val target = preset
                        pendingDeletePreset = null
                        if (code.isNullOrBlank()) return@TextButton
                        scope.launch {
                            authRepository.ensureAnonymousSignIn()
                            val result = configPresetRepository.deletePreset(code, target.id)
                            result.onFailure { error ->
                                snackbarHostState.showSnackbar(
                                    error.message ?: "삭제에 실패했습니다"
                                )
                            }
                        }
                    }
                ) {
                    Text("삭제")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePreset = null }) {
                    Text("취소")
                }
            }
        )
    }
}
