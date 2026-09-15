package com.dept.unsujoeunnal.ui.screens.stats

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.model.GameSessionSummary
import com.dept.unsujoeunnal.data.model.MemberWinStatRow
import com.dept.unsujoeunnal.data.repository.DepartmentStatsRepository
import com.dept.unsujoeunnal.data.repository.MemberRepository
import com.dept.unsujoeunnal.data.repository.PrizePresetRepository
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.components.PastelListCard
import com.dept.unsujoeunnal.ui.screens.comment.SessionCommentsSection
import com.dept.unsujoeunnal.ui.theme.PastelBlue
import com.dept.unsujoeunnal.ui.theme.PastelLavender
import com.dept.unsujoeunnal.ui.theme.PastelMint
import com.dept.unsujoeunnal.ui.theme.PastelSky
import com.dept.unsujoeunnal.utils.AppZoneId
import com.dept.unsujoeunnal.utils.Period
import com.dept.unsujoeunnal.utils.buildGameResultShareText
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeFormatter

private enum class StatsSortColumn {
    WIN_COUNT,
    AMOUNT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartmentStatsScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val repository = remember { DepartmentStatsRepository() }
    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)
    var period by remember { mutableStateOf(Period.WEEK) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("부서 통계") },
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
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("랭킹") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("일별기록") }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Period.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = {
                            Text(
                                when (p) {
                                    Period.WEEK -> "주간"
                                    Period.MONTH -> "월간"
                                    Period.YEAR -> "년간"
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

            when (selectedTab) {
                0 -> RankingTabContent(
                    groupCode = groupCode,
                    period = period,
                    repository = repository,
                    modifier = Modifier.weight(1f)
                )
                else -> ResultsTabContent(
                    groupCode = groupCode,
                    period = period,
                    repository = repository,
                    snackbarHostState = snackbarHostState,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RankingTabContent(
    groupCode: String?,
    period: Period,
    repository: DepartmentStatsRepository,
    modifier: Modifier = Modifier
) {
    var sortColumn by remember { mutableStateOf(StatsSortColumn.WIN_COUNT) }
    var sortDescending by remember { mutableStateOf(true) }

    val rowsFlow = remember(groupCode, period) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList())
        else repository.observeMemberWinRows(code, period)
    }
    val rows by rowsFlow.collectAsState(initial = emptyList())

    val sortedRows = remember(rows, sortColumn, sortDescending) {
        val comparator = when (sortColumn) {
            StatsSortColumn.WIN_COUNT -> compareBy<MemberWinStatRow> { it.winCount }
                .thenBy { it.memberName }
            StatsSortColumn.AMOUNT -> compareBy<MemberWinStatRow> { it.totalWonAmount }
                .thenByDescending { it.winCount }
                .thenBy { it.memberName }
        }
        if (sortDescending) rows.sortedWith(comparator.reversed()) else rows.sortedWith(comparator)
    }

    fun onSortHeaderClick(column: StatsSortColumn) {
        if (sortColumn == column) {
            sortDescending = !sortDescending
        } else {
            sortColumn = column
            sortDescending = true
        }
    }

    if (sortedRows.isEmpty()) {
        Text(
            text = "기간 내 당첨 기록이 없습니다",
            modifier = modifier
                .fillMaxWidth()
                .padding(32.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            RankingSortHeader(
                sortColumn = sortColumn,
                sortDescending = sortDescending,
                onSortClick = ::onSortHeaderClick
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                itemsIndexed(
                    items = sortedRows,
                    key = { _, row -> row.memberName }
                ) { index, row ->
                    StatsMemberCard(index = index + 1, row = row)
                }
            }
        }
    }
}

@Composable
private fun RankingSortHeader(
    sortColumn: StatsSortColumn,
    sortDescending: Boolean,
    onSortClick: (StatsSortColumn) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "순번 · 이름 · 날짜",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = sortHeaderLabel("횟수", sortColumn == StatsSortColumn.WIN_COUNT, sortDescending),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { onSortClick(StatsSortColumn.WIN_COUNT) }
        )
        Text(
            text = sortHeaderLabel("금액", sortColumn == StatsSortColumn.AMOUNT, sortDescending),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { onSortClick(StatsSortColumn.AMOUNT) }
        )
    }
}

@Composable
private fun StatsMemberCard(index: Int, row: MemberWinStatRow) {
    val amountText = if (row.totalWonAmount > 0) {
        PrizePresetRepository.formatLabel(row.totalWonAmount)
    } else {
        "당첨 ${row.winCount}회"
    }
    PastelListCard(accentColor = PastelBlue) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$index",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 12.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.memberName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                if (row.winDatesLabel.isNotBlank()) {
                    Text(
                        text = row.winDatesLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${row.winCount}회",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ResultsTabContent(
    groupCode: String?,
    period: Period,
    repository: DepartmentStatsRepository,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    var expandedSessionId by remember { mutableStateOf<String?>(null) }
    val memberRepository = remember { MemberRepository() }
    val scope = rememberCoroutineScope()

    val sessionsFlow = remember(groupCode, period) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList())
        else repository.observeSessionsDescending(code, period)
    }
    val sessions by sessionsFlow.collectAsState(initial = emptyList())

    val membersFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList())
        else memberRepository.observeMembers(code)
    }
    val allMembers by membersFlow.collectAsState(initial = emptyList())

    val dateFmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val zone = remember { AppZoneId }

    if (sessions.isEmpty()) {
        Text(
            text = "기간 내 게임 결과가 없습니다",
            modifier = modifier
                .fillMaxWidth()
                .padding(32.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            itemsIndexed(sessions, key = { _, s -> s.id }) { index, session ->
                val dateLabel = Instant.ofEpochMilli(session.playedAtMillis)
                    .atZone(zone)
                    .toLocalDate()
                    .format(dateFmt)
                val expanded = expandedSessionId == session.id

                Column(modifier = Modifier.fillMaxWidth()) {
                    PastelListCard(
                        accentColor = PastelMint,
                        onClick = {
                            expandedSessionId = if (expanded) null else session.id
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.gameName.ifBlank { "(이름 없음)" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (expanded) "접기" else "펼치기",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    if (expanded) {
                        Spacer(modifier = Modifier.height(8.dp))
                        PastelListCard(accentColor = PastelSky) {
                            SessionParticipantsDetail(
                                session = session,
                                groupCode = groupCode,
                                allMembers = allMembers,
                                onMessage = { message ->
                                    scope.launch { snackbarHostState.showSnackbar(message) }
                                }
                            )
                        }
                        if (!groupCode.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            PastelListCard(accentColor = PastelLavender) {
                                SessionCommentsSection(
                                    groupCode = groupCode,
                                    sessionId = session.id
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionParticipantsDetail(
    session: GameSessionSummary,
    groupCode: String?,
    allMembers: List<String>,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shareText = remember(
        session.id,
        session.gameName,
        session.participantIds,
        session.winnerIds,
        session.amountByMember,
        session.characterMap
    ) {
        buildGameResultShareText(
            gameName = session.gameName,
            participants = session.participantIds,
            winners = session.winnerIds,
            characters = session.characterMap,
            amountByMember = session.amountByMember
        )
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "참가 부서원",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "결과 공유"))
                }
            ) {
                Text("공유")
            }
        }
        if (!groupCode.isNullOrBlank()) {
            SessionRecordActions(
                groupCode = groupCode,
                session = session,
                allMembers = allMembers,
                onMessage = { message -> onMessage(message) }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        session.participantIds.forEach { name ->
            val isWinner = name in session.winnerIds
            val emoji = session.characterMap[name].orEmpty()
            val amount = session.amountByMember[name]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        if (emoji.isNotBlank()) append("$emoji ")
                        append(name)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        isWinner && amount != null && amount > 0 ->
                            "당첨 · ${PrizePresetRepository.formatLabel(amount)}"
                        isWinner -> "당첨 · 금액 미정"
                        else -> "미당첨"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isWinner) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

private fun sortHeaderLabel(title: String, active: Boolean, descending: Boolean): String {
    if (!active) return "$title ↕"
    return if (descending) "$title ↓" else "$title ↑"
}
