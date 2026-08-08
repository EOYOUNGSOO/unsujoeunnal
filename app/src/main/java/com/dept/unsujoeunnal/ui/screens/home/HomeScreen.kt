package com.dept.unsujoeunnal.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.R
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.components.MenuCardEmojiIcon
import com.dept.unsujoeunnal.ui.components.MenuCardGrid
import com.dept.unsujoeunnal.ui.components.MenuCardSpec
import com.dept.unsujoeunnal.ui.components.rememberIsAdmin
import com.dept.unsujoeunnal.ui.components.withCyclingAccents
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.ui.theme.PastelBlue

@Composable
fun HomeScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)
    val groupName by userPreferences.myGroupName.collectAsState(initial = null)
    val savedGroups by userPreferences.savedGroups.collectAsState(initial = emptyList())
    val isAdmin by rememberIsAdmin(groupCode.orEmpty())

    val menuItems = remember(isAdmin, savedGroups.size) {
        buildList {
            add(
                MenuCardSpec(
                    label = "새 게임 시작",
                    icon = { MenuCardEmojiIcon("🎯") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.GAME) }
                )
            )
            add(
                MenuCardSpec(
                    label = "랭킹",
                    icon = { MenuCardEmojiIcon("🏆") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.RANKING) }
                )
            )
            add(
                MenuCardSpec(
                    label = "부서 통계",
                    icon = { MenuCardEmojiIcon("📊") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.DEPARTMENT_STATS) }
                )
            )
            add(
                MenuCardSpec(
                    label = "댓글",
                    icon = { MenuCardEmojiIcon("💬") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.COMMENT) }
                )
            )
            if (isAdmin == true) {
                add(
                    MenuCardSpec(
                        label = "부서원 관리",
                        icon = { MenuCardEmojiIcon("👥") },
                        accentColor = PastelBlue,
                        onClick = { navController.navigate(Routes.MEMBER_MANAGE) }
                    )
                )
            }
            add(
                MenuCardSpec(
                    label = "설정",
                    icon = { MenuCardEmojiIcon("⚙️") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.SETTINGS) }
                )
            )
            add(
                MenuCardSpec(
                    label = if (savedGroups.size > 1) "부서방 전환" else "부서방 추가",
                    icon = { MenuCardEmojiIcon("🔄") },
                    accentColor = PastelBlue,
                    onClick = { navController.navigate(Routes.GROUP_SELECT) }
                )
            )
        }.withCyclingAccents()
    }

    AppScaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = groupName?.takeIf { it.isNotBlank() } ?: "부서방",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = groupCode?.let { "그룹 코드: $it" } ?: "그룹 정보 없음",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )
            Spacer(modifier = Modifier.height(20.dp))

            when (isAdmin) {
                null -> {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(24.dp)
                    )
                }
                else -> {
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
    }
}
