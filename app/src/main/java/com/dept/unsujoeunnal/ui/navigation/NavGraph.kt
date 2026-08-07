package com.dept.unsujoeunnal.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.dept.unsujoeunnal.ui.screens.admin.AdminTransferScreen
import com.dept.unsujoeunnal.ui.screens.admin.BecomeAdminScreen
import com.dept.unsujoeunnal.ui.screens.comment.CommentScreen
import com.dept.unsujoeunnal.ui.screens.game.LadderGameScreen
import com.dept.unsujoeunnal.ui.screens.game.ParticipantSelectScreen
import com.dept.unsujoeunnal.ui.screens.game.ResultScreen
import com.dept.unsujoeunnal.ui.screens.game.WinnerConfigScreen
import com.dept.unsujoeunnal.ui.screens.home.HomeScreen
import com.dept.unsujoeunnal.ui.screens.legal.OssLicensesScreen
import com.dept.unsujoeunnal.ui.screens.legal.PrivacyPolicyScreen
import com.dept.unsujoeunnal.ui.screens.legal.TermsOfServiceScreen
import com.dept.unsujoeunnal.ui.screens.legal.UserManualScreen
import com.dept.unsujoeunnal.ui.screens.member.MemberManageScreen
import com.dept.unsujoeunnal.ui.screens.onboarding.OnboardingScreen
import com.dept.unsujoeunnal.ui.screens.ranking.RankingScreen
import com.dept.unsujoeunnal.ui.screens.record.DailyRecordScreen
import com.dept.unsujoeunnal.ui.screens.settings.SettingsScreen
import com.dept.unsujoeunnal.ui.screens.stats.DepartmentStatsScreen

@Composable
fun UnsujoeunnalNavGraph(
    navController: NavHostController,
    startDestination: String = Routes.ONBOARDING
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(navController = navController)
        }
        composable(Routes.HOME) { HomeScreen() }

        composable(Routes.PARTICIPANT_SELECT) { ParticipantSelectScreen() }
        composable(Routes.WINNER_CONFIG) { WinnerConfigScreen() }
        composable(Routes.LADDER_GAME) { LadderGameScreen() }
        composable(Routes.RESULT) { ResultScreen() }

        composable(Routes.DAILY_RECORD) { DailyRecordScreen() }
        composable(Routes.RANKING) { RankingScreen() }
        composable(Routes.DEPARTMENT_STATS) { DepartmentStatsScreen() }

        composable(Routes.MEMBER_MANAGE) { MemberManageScreen() }
        composable(Routes.ADMIN_TRANSFER) { AdminTransferScreen() }
        composable(Routes.BECOME_ADMIN) { BecomeAdminScreen() }

        composable(Routes.COMMENT) { CommentScreen() }
        composable(Routes.SETTINGS) { SettingsScreen() }

        composable(Routes.PRIVACY_POLICY) { PrivacyPolicyScreen() }
        composable(Routes.TERMS_OF_SERVICE) { TermsOfServiceScreen() }
        composable(Routes.USER_MANUAL) { UserManualScreen() }
        composable(Routes.OSS_LICENSES) { OssLicensesScreen() }
    }
}
