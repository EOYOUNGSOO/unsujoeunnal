package com.dept.unsujoeunnal.ui.screens.game

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.dept.unsujoeunnal.data.model.GameSessionData
import com.dept.unsujoeunnal.data.model.PrizeMode
import com.dept.unsujoeunnal.data.repository.GameSessionRepository
import com.dept.unsujoeunnal.data.repository.PrizePresetRepository
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.components.LoseFade
import com.dept.unsujoeunnal.ui.components.PastelListCard
import com.dept.unsujoeunnal.ui.components.WinnerCelebration
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.ui.theme.PastelBlue
import com.dept.unsujoeunnal.ui.theme.PastelYellow
import com.dept.unsujoeunnal.utils.SoundEffect
import com.dept.unsujoeunnal.utils.SoundPlayer
import com.dept.unsujoeunnal.utils.calculateAmounts
import com.dept.unsujoeunnal.utils.previewPerWinnerAmount
import com.dept.unsujoeunnal.widget.WidgetCache
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    navController: NavController,
    viewModel: GameSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val sessionRepository = remember { GameSessionRepository() }
    val presetRepository = remember { PrizePresetRepository() }
    val soundPlayer = remember { SoundPlayer() }
    DisposableEffect(Unit) { onDispose { soundPlayer.release() } }

    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)
    val soundEnabled by userPreferences.soundEnabled.collectAsState(initial = true)

    val order by viewModel.participantOrder.collectAsState()
    val selected by viewModel.selectedParticipants.collectAsState()
    val characters by viewModel.characterMap.collectAsState()
    val ladder by viewModel.ladderResult.collectAsState()
    val amount by viewModel.selectedPresetAmount.collectAsState()
    val prizeMode by viewModel.prizeMode.collectAsState()
    val amountAssignTiming by viewModel.amountAssignTiming.collectAsState()
    val gameName by viewModel.gameName.collectAsState()
    val winnerCount by viewModel.winnerCount.collectAsState()
    val tagId by viewModel.selectedTagId.collectAsState()

    val participants = order.ifEmpty { selected.toList() }
    val winners = ladder?.winnerParticipants?.toList().orEmpty()

    var customAmountInput by remember { mutableStateOf("") }
    var isCustomAmount by remember { mutableStateOf(false) }
    var amountConfirmed by remember {
        mutableStateOf(amountAssignTiming == AmountAssignTiming.BEFORE_WINNERS)
    }
    var isUploading by remember { mutableStateOf(false) }
    var sessionSaved by remember { mutableStateOf(false) }
    var uploadedSessionId by remember { mutableStateOf<String?>(null) }
    val persistMutex = remember { Mutex() }

    val presetsFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList()) else presetRepository.observePresets(code)
    }
    val presets by presetsFlow.collectAsState(initial = emptyList())

    val amounts = remember(winners, amount, prizeMode, amountConfirmed) {
        val selectedAmount = amount
        if (!amountConfirmed || selectedAmount == null || selectedAmount <= 0) emptyList()
        else calculateAmounts(winners, selectedAmount, prizeMode)
    }
    val amountMap = amounts.toMap()
    val canConfirmAmount = (amount ?: 0) > 0 && winners.isNotEmpty()

    suspend fun persistSession(includeAmounts: Boolean): Boolean {
        val code = groupCode
        val result = ladder
        if (code.isNullOrBlank() || result == null || winners.isEmpty()) return false
        if (sessionSaved && uploadedSessionId != null && !includeAmounts) return true

        val amountPairs = if (includeAmounts) {
            val selectedAmount = amount
            if (selectedAmount == null || selectedAmount <= 0) return false
            calculateAmounts(winners, selectedAmount, prizeMode)
        } else {
            emptyList()
        }

        return persistMutex.withLock {
            // 이미 금액까지 저장된 세션이 있으면 갱신 시도, 실패 시 새로 생성
            isUploading = true
            try {
                val existingId = uploadedSessionId
                if (existingId != null && includeAmounts) {
                    val update = withContext(Dispatchers.IO) {
                        sessionRepository.updateGameSessionAmounts(
                            groupCode = code,
                            sessionId = existingId,
                            amounts = amountPairs,
                            prizeMode = prizeMode
                        )
                    }
                    if (update.isSuccess) return@withLock true
                    // update 거부(구 규칙) → 금액 포함 신규 문서로 재생성
                }
                if (existingId != null && !includeAmounts) {
                    return@withLock true
                }

                val session = GameSessionData(
                    gameName = gameName,
                    participantIds = participants,
                    characterMap = characters,
                    winnerCount = winnerCount,
                    prizeMode = prizeMode,
                    amounts = amountPairs,
                    winnerIds = winners,
                    tagId = tagId,
                    createdByUid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                )
                val upload = withContext(Dispatchers.IO) {
                    sessionRepository.uploadGameSession(code, session)
                }
                val newId = upload.getOrNull() ?: return@withLock false
                uploadedSessionId = newId
                sessionSaved = true
                WidgetCache.recordGameResult(
                    context = context.applicationContext,
                    gameName = gameName,
                    winnerNames = winners
                )
                true
            } finally {
                isUploading = false
            }
        }
    }

    LaunchedEffect(ladder, groupCode, amountAssignTiming) {
        if (ladder == null || groupCode.isNullOrBlank()) return@LaunchedEffect
        soundPlayer.playEffect(SoundEffect.WIN, soundEnabled)
        // 결정 전: 금액 포함해 즉시 생성
        // 결정 후: 금액 확정(또는 홈 이동) 때 한 번만 생성 — update 권한 없이도 동작
        if (sessionSaved || uploadedSessionId != null) return@LaunchedEffect
        if (amountAssignTiming == AmountAssignTiming.BEFORE_WINNERS) {
            val selectedAmount = amount
            if (selectedAmount != null && selectedAmount > 0) {
                amountConfirmed = true
                persistSession(includeAmounts = true)
            }
        }
    }

    val shareText = buildString {
        appendLine(gameName.ifBlank { "운수좋은날 결과" })
        appendLine("당첨자:")
        winners.forEach { name ->
            val won = amountMap[name]
            if (won != null) {
                appendLine("- $name ${characters[name].orEmpty()} ${won}원")
            } else {
                appendLine("- $name ${characters[name].orEmpty()}")
            }
        }
    }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = gameName.ifBlank { "게임 결과" },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))

            winners.forEach { name ->
                PastelListCard(
                    accentColor = PastelYellow,
                    contentPadding = 8.dp
                ) {
                    WinnerCelebration(
                        name = name,
                        character = characters[name] ?: "🎉",
                        amount = if (amountConfirmed) amountMap[name] ?: 0 else 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            participants.filter { it !in winners }.forEach { name ->
                PastelListCard(
                    accentColor = PastelBlue,
                    contentPadding = 4.dp
                ) {
                    LoseFade(
                        name = name,
                        character = characters[name] ?: "🙂",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (amountAssignTiming == AmountAssignTiming.AFTER_WINNERS && !amountConfirmed) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "금액 할당",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "커피 등을 산 뒤 당첨자에게 금액을 할당하세요.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp)
                )

                Text(
                    "분배모드",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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

                Spacer(modifier = Modifier.height(12.dp))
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
                Spacer(modifier = Modifier.height(8.dp))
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
                    supportingText = { Text("숫자만 입력 가능") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    suffix = { Text("원") }
                )

                val selectedAmount = amount
                if (prizeMode == PrizeMode.TOTAL_SPLIT &&
                    selectedAmount != null &&
                    selectedAmount > 0 &&
                    winners.isNotEmpty()
                ) {
                    val per = previewPerWinnerAmount(selectedAmount, winners.size)
                    val rem = selectedAmount % winners.size.coerceAtLeast(1)
                    Text(
                        text = if (rem == 0) {
                            "총 ${PrizePresetRepository.formatLabel(selectedAmount)} → " +
                                "당첨 ${winners.size}명 × ${PrizePresetRepository.formatLabel(per)}"
                        } else {
                            "총 ${PrizePresetRepository.formatLabel(selectedAmount)} → " +
                                "당첨 ${winners.size}명 분할 (합계 일치)"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }
                if (prizeMode == PrizeMode.INDIVIDUAL &&
                    selectedAmount != null &&
                    selectedAmount > 0
                ) {
                    Text(
                        text = "당첨 ${winners.size}명 × " +
                            "${PrizePresetRepository.formatLabel(selectedAmount)} = 합계 " +
                            PrizePresetRepository.formatLabel(selectedAmount * winners.size),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        scope.launch {
                            val ok = persistSession(includeAmounts = true)
                            if (ok) {
                                amountConfirmed = true
                                snackbarHostState.showSnackbar("금액이 저장되었습니다")
                            } else {
                                amountConfirmed = false
                                snackbarHostState.showSnackbar(
                                    "금액 저장에 실패했습니다. 네트워크·권한을 확인해주세요"
                                )
                                Toast.makeText(
                                    context,
                                    "금액 저장 실패 — 다시 시도해주세요",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = canConfirmAmount && !isUploading,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text(if (isUploading) "저장 중…" else "금액 확정")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "결과 공유"))
                },
                enabled = amountConfirmed,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text("공유하기")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        // 결정 후 + 금액 미확정이면 당첨 결과만이라도 저장
                        if (!sessionSaved) {
                            persistSession(includeAmounts = amountConfirmed)
                        }
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.GAME) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("홈으로")
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
