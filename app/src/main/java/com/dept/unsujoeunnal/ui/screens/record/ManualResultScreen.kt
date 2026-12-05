package com.dept.unsujoeunnal.ui.screens.record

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.model.GameSessionData
import com.dept.unsujoeunnal.data.model.PrizeMode
import com.dept.unsujoeunnal.data.repository.GameSessionRepository
import com.dept.unsujoeunnal.data.repository.MemberRepository
import com.dept.unsujoeunnal.data.repository.PrizePresetRepository
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.screens.game.characterForName
import com.dept.unsujoeunnal.utils.AppZoneId
import com.dept.unsujoeunnal.utils.buildGameName
import com.dept.unsujoeunnal.utils.calculateAmounts
import com.dept.unsujoeunnal.widget.WidgetCache
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ManualResultScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val memberRepository = remember { MemberRepository() }
    val sessionRepository = remember { GameSessionRepository() }

    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)
    val groupName by userPreferences.myGroupName.collectAsState(initial = null)
    val membersFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList()) else memberRepository.observeMembers(code)
    }
    val allMembers by membersFlow.collectAsState(initial = emptyList())

    var selectedDate by remember { mutableStateOf(LocalDate.now(AppZoneId)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var memo by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var participants by remember { mutableStateOf(listOf<String>()) }
    var winners by remember { mutableStateOf(setOf<String>()) }
    var amountText by remember { mutableStateOf("") }
    var prizeMode by remember { mutableStateOf(PrizeMode.TOTAL_SPLIT) }
    var isSaving by remember { mutableStateOf(false) }

    val filteredMembers = remember(allMembers, searchQuery) {
        allMembers.filter { it.contains(searchQuery.trim(), ignoreCase = true) }
    }
    val amountValue = amountText.toIntOrNull() ?: 0
    val winnerList = participants.filter { it in winners }
    val canSave = !groupCode.isNullOrBlank() &&
        participants.size >= 2 &&
        winnerList.isNotEmpty() &&
        !isSaving

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("결과 수기 등록") },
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
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "앱 밖에서 한 게임의 참가자와 당첨자만 새 기록으로 남깁니다. 이미 있는 게임 기록은 바꾸지 않습니다.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("게임 날짜  ${selectedDate.format(dateFormatter)}")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it.take(20) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("메모 (선택)") },
                    placeholder = { Text("비우면 게임명에 수기로 들어갑니다") }
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "참가자 ${participants.size}명",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = {
                            participants = allMembers
                            winners = winners.intersect(allMembers.toSet())
                        },
                        enabled = allMembers.isNotEmpty()
                    ) { Text("전체 선택") }
                    TextButton(
                        onClick = {
                            participants = emptyList()
                            winners = emptySet()
                        },
                        enabled = participants.isNotEmpty()
                    ) { Text("해제") }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("이름 검색") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                when {
                    groupCode.isNullOrBlank() -> {
                        Text(
                            text = "그룹 정보가 없습니다. 부서방에 들어간 뒤 다시 시도해 주세요.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    allMembers.isEmpty() -> {
                        Text(
                            text = "등록된 부서원이 없습니다.\n관리자에게 등록을 요청하세요",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    filteredMembers.isEmpty() -> {
                        Text(
                            text = "검색 결과가 없습니다",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    else -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filteredMembers.forEach { name ->
                                val selected = name in participants
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected) {
                                            participants = participants - name
                                            winners = winners - name
                                        } else {
                                            participants = participants + name
                                        }
                                    },
                                    label = { Text(name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.outline,
                                        selectedBorderColor = MaterialTheme.colorScheme.secondary
                                    )
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "당첨자 ${winnerList.size}명",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (participants.isEmpty()) {
                    Text(
                        text = "참가자를 먼저 선택해 주세요",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        participants.forEach { name ->
                            val selected = name in winners
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    winners = if (selected) winners - name else winners + name
                                },
                                label = { Text(name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "당첨금 (선택)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter { it.isDigit() }.take(8)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("금액") },
                    placeholder = { Text("비우면 금액 미정") },
                    suffix = { Text("원") }
                )
                if (amountValue > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prizeMode == PrizeMode.TOTAL_SPLIT,
                            onClick = { prizeMode = PrizeMode.TOTAL_SPLIT },
                            label = { Text("총액 분할") }
                        )
                        FilterChip(
                            selected = prizeMode == PrizeMode.INDIVIDUAL,
                            onClick = { prizeMode = PrizeMode.INDIVIDUAL },
                            label = { Text("개별금액") }
                        )
                    }
                    if (winnerList.isNotEmpty()) {
                        val preview = calculateAmounts(winnerList, amountValue, prizeMode)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preview.joinToString("  ") { (name, amount) ->
                                "$name ${PrizePresetRepository.formatLabel(amount)}"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "참가자 2명 이상, 당첨자 1명 이상이 필요합니다.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            Button(
                onClick = {
                    val code = groupCode ?: return@Button
                    val participantIds = participants.toList()
                    val winnerIds = participantIds.filter { it in winners }
                    val memoLabel = memo.trim().ifBlank { "수기" }
                    val gameName = buildGameName(
                        groupName = groupName.orEmpty(),
                        tag = memoLabel,
                        date = selectedDate
                    )
                    val today = LocalDate.now(AppZoneId)
                    val playedAt = if (selectedDate == today) {
                        null
                    } else {
                        noonTimestamp(selectedDate)
                    }
                    val amounts = if (amountValue > 0) {
                        calculateAmounts(winnerIds, amountValue, prizeMode)
                    } else {
                        emptyList()
                    }
                    val session = GameSessionData(
                        gameName = gameName,
                        participantIds = participantIds,
                        characterMap = participantIds.associateWith { characterForName(it) },
                        winnerCount = winnerIds.size,
                        prizeMode = if (amountValue > 0) prizeMode else PrizeMode.TOTAL_SPLIT,
                        amounts = amounts,
                        winnerIds = winnerIds,
                        tagId = null,
                        createdByUid = ""
                    )
                    scope.launch {
                        isSaving = true
                        try {
                            val result = withContext(Dispatchers.IO) {
                                sessionRepository.uploadManualGameSession(
                                    groupCode = code,
                                    session = session,
                                    playedAt = playedAt
                                )
                            }
                            if (result.isSuccess) {
                                if (selectedDate == today) {
                                    runCatching {
                                        WidgetCache.recordGameResult(
                                            context = context.applicationContext,
                                            gameName = gameName,
                                            winnerNames = winnerIds
                                        )
                                    }
                                }
                                Toast.makeText(
                                    context,
                                    "결과가 등록되었습니다",
                                    Toast.LENGTH_SHORT
                                ).show()
                                navController.popBackStack()
                            } else {
                                snackbarHostState.showSnackbar(
                                    result.exceptionOrNull()?.message
                                        ?: "등록에 실패했습니다. 네트워크를 확인해 주세요."
                                )
                            }
                        } finally {
                            isSaving = false
                        }
                    }
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    disabledContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                    disabledContentColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.7f)
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                } else {
                    Text("결과 등록")
                }
            }
        }

        if (showDatePicker) {
            val today = LocalDate.now(AppZoneId)
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = selectedDate.toUtcStartMillis(),
                yearRange = 2000..today.year,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        val date = utcTimeMillis.toPickerDate()
                        return !date.isBefore(LocalDate.of(2000, 1, 1)) && !date.isAfter(today)
                    }

                    override fun isSelectableYear(year: Int): Boolean {
                        return year in 2000..today.year
                    }
                }
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val millis = pickerState.selectedDateMillis
                            if (millis != null) {
                                val date = millis.toPickerDate()
                                if (!date.isAfter(today)) {
                                    selectedDate = date
                                }
                            }
                            showDatePicker = false
                        }
                    ) { Text("확인") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("취소") }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
    }
}

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

private fun LocalDate.toUtcStartMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toPickerDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun noonTimestamp(date: LocalDate): Timestamp {
    val instant = date.atTime(12, 0).atZone(AppZoneId).toInstant()
    return Timestamp(Date.from(instant))
}
