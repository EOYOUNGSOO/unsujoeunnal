package com.dept.unsujoeunnal.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.SavedGroup
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.repository.GroupRepository
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.components.PastelListCard
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.ui.theme.CARD_ACCENT_PALETTE
import kotlinx.coroutines.launch

private val ActiveGroupCheckGreen = Color(0xFF1B8A3E)

@Composable
fun GroupSelectScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val groupRepository = remember { GroupRepository(userPreferences) }
    val savedGroups by userPreferences.savedGroups.collectAsState(initial = emptyList())
    val activeCode by userPreferences.myGroupCode.collectAsState(initial = null)

    fun navigateHome() {
        navController.navigate(Routes.HOME) {
            popUpTo(Routes.GROUP_SELECT) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun enterGroup(group: SavedGroup) {
        scope.launch {
            val result = groupRepository.switchGroup(group.groupCode)
            result.fold(
                onSuccess = { navigateHome() },
                onFailure = {
                    snackbarHostState.showSnackbar("부서방을 열 수 없습니다. 다시 시도해주세요")
                }
            )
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
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "부서방 선택",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (savedGroups.size > 1) {
                    "들어갈 부서방을 선택하세요"
                } else {
                    "저장된 부서방으로 들어가거나 새 부서방을 추가하세요"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(savedGroups, key = { _, g -> g.groupCode }) { index, group ->
                    GroupSelectRow(
                        group = group,
                        isActive = group.groupCode.equals(activeCode, ignoreCase = true),
                        accentIndex = index,
                        onClick = { enterGroup(group) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    navController.navigate(Routes.ONBOARDING) {
                        launchSingleTop = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text("새 그룹 만들기 / 참여")
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (!activeCode.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { navigateHome() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("현재 부서방 유지")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GroupSelectRow(
    group: SavedGroup,
    isActive: Boolean,
    accentIndex: Int,
    onClick: () -> Unit
) {
    val accent = CARD_ACCENT_PALETTE[accentIndex % CARD_ACCENT_PALETTE.size]
    PastelListCard(
        accentColor = accent,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = group.groupName.ifBlank { "이름 없는 부서방" },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Checkbox(
                            checked = true,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = ActiveGroupCheckGreen,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier
                                .scale(1.35f)
                                .semantics { contentDescription = "현재 선택된 부서방" }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("코드 ${group.groupCode}")
                        if (group.isAdmin) append(" · 관리자")
                        if (isActive) append(" · 현재")
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "입장",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
