package com.dept.unsujoeunnal.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.repository.GroupRepository
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.components.MenuCardEmojiIcon
import com.dept.unsujoeunnal.ui.components.MenuCardGrid
import com.dept.unsujoeunnal.ui.components.MenuCardSpec
import com.dept.unsujoeunnal.ui.components.rememberIsAdmin
import com.dept.unsujoeunnal.ui.components.withCyclingAccents
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.ui.theme.PastelBlue
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val groupRepository = remember { GroupRepository(userPreferences) }
    val soundEnabled by userPreferences.soundEnabled.collectAsState(initial = true)
    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)
    val groupName by userPreferences.myGroupName.collectAsState(initial = null)
    val savedGroups by userPreferences.savedGroups.collectAsState(initial = emptyList())
    val isAdmin by rememberIsAdmin(groupCode.orEmpty())
    val optInFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) flowOf(false)
        else groupRepository.observeNationalRankingOptIn(code)
    }
    val nationalOptIn by optInFlow.collectAsState(initial = false)

    val menuItems = remember(isAdmin, savedGroups.size) {
        buildList {
            add(
                MenuCardSpec(
                    label = if (savedGroups.size > 1) "부서방 전환" else "부서방 추가",
                    icon = { MenuCardEmojiIcon("🔄") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.GROUP_SELECT) }
                )
            )
            if (isAdmin == true) {
                add(
                    MenuCardSpec(
                        label = "상품 프리셋",
                        icon = { MenuCardEmojiIcon("🎁") },
                        accentColor = PastelBlue,
                        onClick = { navController.navigate(Routes.PRIZE_PRESET_MANAGE) }
                    )
                )
                add(
                    MenuCardSpec(
                        label = "관리자 이관",
                        icon = { MenuCardEmojiIcon("🔑") },
                        accentColor = PastelBlue,
                        onClick = { navController.navigate(Routes.ADMIN_TRANSFER) }
                    )
                )
            }
            add(
                MenuCardSpec(
                    label = "관리자 되기",
                    icon = { MenuCardEmojiIcon("👑") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.BECOME_ADMIN) }
                )
            )
            add(
                MenuCardSpec(
                    label = "사용 매뉴얼",
                    icon = { MenuCardEmojiIcon("📖") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.USER_MANUAL) }
                )
            )
            add(
                MenuCardSpec(
                    label = "개인정보처리방침",
                    icon = { MenuCardEmojiIcon("🔒") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.PRIVACY_POLICY) }
                )
            )
            add(
                MenuCardSpec(
                    label = "이용약관",
                    icon = { MenuCardEmojiIcon("📄") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.TERMS_OF_SERVICE) }
                )
            )
            add(
                MenuCardSpec(
                    label = "오픈소스 라이선스",
                    icon = { MenuCardEmojiIcon("⚖️") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.OSS_LICENSES) }
                )
            )
        }.withCyclingAccents()
    }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("설정") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로"
                        )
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
        ) {
            Text(
                text = groupName?.takeIf { it.isNotBlank() } ?: "부서방",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = groupCode?.let { "그룹 코드: $it" } ?: "그룹 정보 없음",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "효과음",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = soundEnabled,
                    onCheckedChange = { enabled ->
                        scope.launch { userPreferences.setSoundEnabled(enabled) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }

            if (isAdmin == true) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "전국 랭킹 참여",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "전국 랭킹에 우리 그룹을 공개합니다.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                    }
                    Switch(
                        checked = nationalOptIn,
                        onCheckedChange = { enabled ->
                            val code = groupCode ?: return@Switch
                            scope.launch {
                                groupRepository.setNationalRankingOptIn(code, enabled)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            MenuCardGrid(
                items = menuItems,
                columns = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}
