package com.dept.unsujoeunnal.ui.screens.ranking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.dept.unsujoeunnal.ui.components.AppScaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.model.RankingEntry
import com.dept.unsujoeunnal.data.repository.GroupRepository
import com.dept.unsujoeunnal.data.repository.NationalRankingRepository
import com.dept.unsujoeunnal.data.repository.RankingRepository
import com.dept.unsujoeunnal.ui.components.PastelListCard
import com.dept.unsujoeunnal.ui.components.rememberIsAdmin
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.ui.screens.game.characterForName
import com.dept.unsujoeunnal.ui.theme.PastelBlue
import com.dept.unsujoeunnal.ui.theme.PastelYellow
import com.dept.unsujoeunnal.utils.Period
import com.dept.unsujoeunnal.utils.formatHitRate
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf

private val RankingRateGreen = Color(0xFF1B8A3E)
private val RankingRateGreenDark = Color(0xFF7DCEA0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankingScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val rankingRepository = remember { RankingRepository() }
    val nationalRepository = remember { NationalRankingRepository() }
    val groupRepository = remember { GroupRepository(userPreferences) }

    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)
    val isAdmin by rememberIsAdmin(groupCode.orEmpty())
    var tabIndex by remember { mutableIntStateOf(0) }
    var period by remember { mutableStateOf(Period.WEEK) }

    val optInFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(false)
        else groupRepository.observeNationalRankingOptIn(code)
    }
    val optIn by optInFlow.collectAsState(initial = false)

    val groupRankingFlow = remember(groupCode, period) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(emptyList())
        else rankingRepository.observeGroupRanking(code, period).catch { emit(emptyList()) }
    }
    val nationalRankingFlow = remember(period) {
        nationalRepository.observeNationalRanking(period).catch { emit(emptyList()) }
    }
    val groupRanking by groupRankingFlow.collectAsState(initial = emptyList())
    val nationalRanking by nationalRankingFlow.collectAsState(initial = emptyList())

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("랭킹") },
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
            TabRow(selectedTabIndex = tabIndex) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text("그룹랭킹") }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text("전국랭킹") }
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

            if (tabIndex == 1 && !optIn) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "우리 그룹은 비공개 상태입니다",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (isAdmin == true) {
                        TextButton(onClick = { navController.navigate(Routes.SETTINGS) }) {
                            Text("설정에서 전국 랭킹 참여 켜기")
                        }
                    }
                }
            }

            val entries = if (tabIndex == 0) groupRanking else nationalRanking
            if (entries.isEmpty()) {
                Text(
                    text = "기간 내 기록이 없습니다",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(32.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(entries) { index, entry ->
                        RankingRow(rank = index + 1, entry = entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingRow(rank: Int, entry: RankingEntry) {
    val displayName = entry.name.substringAfterLast('_', entry.name)
    val accent = if (rank in 1..3) PastelYellow else PastelBlue
    PastelListCard(accentColor = accent) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$rank",
                modifier = Modifier.padding(end = 12.dp),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = characterForName(displayName),
                fontSize = 24.sp,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(
                text = entry.name,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge
            )
            Column(
                modifier = Modifier.padding(start = 8.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "당첨율 ${formatHitRate(entry.winCount, entry.playCount)}",
                    maxLines = 1,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSystemInDarkTheme()) RankingRateGreenDark else RankingRateGreen
                )
                Text(
                    text = "${entry.winCount}회/${entry.playCount}게임",
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
