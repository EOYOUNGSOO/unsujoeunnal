package com.dept.unsujoeunnal.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.ui.screens.admin.AdminTransferScreen
import com.dept.unsujoeunnal.ui.screens.admin.BecomeAdminScreen
import com.dept.unsujoeunnal.ui.screens.game.CharacterSelectScreen
import com.dept.unsujoeunnal.ui.screens.game.GameSessionViewModel
import com.dept.unsujoeunnal.ui.screens.game.LadderGameScreen
import com.dept.unsujoeunnal.ui.screens.game.ParticipantSelectScreen
import com.dept.unsujoeunnal.ui.screens.game.PrizePresetManageScreen
import com.dept.unsujoeunnal.ui.screens.game.ResultScreen
import com.dept.unsujoeunnal.ui.screens.game.WinnerConfigScreen
import com.dept.unsujoeunnal.ui.screens.home.HomeScreen
import com.dept.unsujoeunnal.ui.screens.legal.OssLicensesScreen
import com.dept.unsujoeunnal.ui.screens.legal.PrivacyPolicyScreen
import com.dept.unsujoeunnal.ui.screens.legal.TermsOfServiceScreen
import com.dept.unsujoeunnal.ui.screens.legal.UserManualScreen
import com.dept.unsujoeunnal.ui.screens.member.MemberManageScreen
import com.dept.unsujoeunnal.ui.screens.onboarding.GroupSelectScreen
import com.dept.unsujoeunnal.ui.screens.onboarding.OnboardingScreen
import com.dept.unsujoeunnal.ui.screens.ranking.RankingScreen
import com.dept.unsujoeunnal.ui.screens.record.DailyRecordScreen
import com.dept.unsujoeunnal.ui.screens.record.ManualResultScreen
import com.dept.unsujoeunnal.ui.screens.settings.SettingsScreen
import com.dept.unsujoeunnal.ui.screens.stats.DepartmentStatsScreen
import kotlinx.coroutines.flow.first

@Composable
fun UnsujoeunnalNavGraph(
    navController: NavHostController,
    pendingNavigationTarget: String? = null,
    onNavigationConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    var startDestination by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val groups = userPreferences.savedGroups.first()
        val activeCode = userPreferences.myGroupCode.first()
        startDestination = when {
            groups.isEmpty() -> Routes.ONBOARDING
            groups.size == 1 -> {
                val only = groups.first()
                if (!activeCode.equals(only.groupCode, ignoreCase = true)) {
                    userPreferences.switchToGroup(only.groupCode)
                }
                Routes.HOME
            }
            else -> Routes.GROUP_SELECT
        }
    }

    LaunchedEffect(pendingNavigationTarget, startDestination) {
        if (startDestination == null) return@LaunchedEffect
        val target = pendingNavigationTarget ?: return@LaunchedEffect
        onNavigationConsumed()

        if (target != "participant_select") return@LaunchedEffect

        val groupCode = userPreferences.myGroupCode.first()
        if (groupCode.isNullOrBlank()) {
            navController.navigate(Routes.ONBOARDING) {
                launchSingleTop = true
            }
        } else {
            navController.navigate(Routes.GAME) {
                popUpTo(Routes.ONBOARDING) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val resolvedStart = startDestination
    if (resolvedStart == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    NavHost(
        navController = navController,
        startDestination = resolvedStart
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(navController = navController)
        }
        composable(Routes.GROUP_SELECT) {
            GroupSelectScreen(navController = navController)
        }
        composable(Routes.HOME) {
            HomeScreen(navController = navController)
        }

        navigation(
            startDestination = Routes.PARTICIPANT_SELECT,
            route = Routes.GAME
        ) {
            composable(Routes.PARTICIPANT_SELECT) { entry ->
                val parent = remember(entry) { navController.getBackStackEntry(Routes.GAME) }
                val vm: GameSessionViewModel = viewModel(parent)
                ParticipantSelectScreen(navController = navController, viewModel = vm)
            }
            composable(Routes.CHARACTER_SELECT) { entry ->
                val parent = remember(entry) { navController.getBackStackEntry(Routes.GAME) }
                val vm: GameSessionViewModel = viewModel(parent)
                CharacterSelectScreen(navController = navController, viewModel = vm)
            }
            composable(Routes.WINNER_CONFIG) { entry ->
                val parent = remember(entry) { navController.getBackStackEntry(Routes.GAME) }
                val vm: GameSessionViewModel = viewModel(parent)
                WinnerConfigScreen(navController = navController, viewModel = vm)
            }
            composable(Routes.LADDER_GAME) { entry ->
                val parent = remember(entry) { navController.getBackStackEntry(Routes.GAME) }
                val vm: GameSessionViewModel = viewModel(parent)
                LadderGameScreen(navController = navController, viewModel = vm)
            }
            composable(Routes.RESULT) { entry ->
                val parent = remember(entry) { navController.getBackStackEntry(Routes.GAME) }
                val vm: GameSessionViewModel = viewModel(parent)
                ResultScreen(navController = navController, viewModel = vm)
            }
        }

        composable(Routes.DAILY_RECORD) {
            DailyRecordScreen(navController = navController)
        }
        composable(Routes.MANUAL_RESULT) {
            ManualResultScreen(navController = navController)
        }
        composable(Routes.RANKING) {
            RankingScreen(navController = navController)
        }
        composable(Routes.DEPARTMENT_STATS) {
            DepartmentStatsScreen(navController = navController)
        }

        composable(Routes.MEMBER_MANAGE) {
            MemberManageScreen(navController = navController)
        }
        composable(Routes.PRIZE_PRESET_MANAGE) {
            PrizePresetManageScreen(navController = navController)
        }
        composable(Routes.ADMIN_TRANSFER) {
            AdminTransferScreen(navController = navController)
        }
        composable(Routes.BECOME_ADMIN) {
            BecomeAdminScreen(navController = navController)
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(navController = navController)
        }

        composable(Routes.PRIVACY_POLICY) {
            PrivacyPolicyScreen(navController = navController)
        }
        composable(Routes.TERMS_OF_SERVICE) {
            TermsOfServiceScreen(navController = navController)
        }
        composable(Routes.USER_MANUAL) {
            UserManualScreen(navController = navController)
        }
        composable(Routes.OSS_LICENSES) {
            OssLicensesScreen(navController = navController)
        }
    }
}
