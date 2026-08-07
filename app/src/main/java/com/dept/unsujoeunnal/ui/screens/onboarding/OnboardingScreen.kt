package com.dept.unsujoeunnal.ui.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.R
import com.dept.unsujoeunnal.ui.navigation.Routes
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    var uiState by remember { mutableStateOf(OnboardingUiState()) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (uiState.mode) {
                OnboardingMode.SELECT -> SelectModeContent(
                    onCreateClick = {
                        uiState = uiState.copy(mode = OnboardingMode.CREATE)
                    },
                    onJoinClick = {
                        uiState = uiState.copy(mode = OnboardingMode.JOIN)
                    },
                    onQrClick = {
                        // TODO(#007): QR 스캔 로직 연결
                        scope.launch {
                            snackbarHostState.showSnackbar("QR 스캔 기능은 준비 중입니다")
                        }
                    }
                )

                OnboardingMode.CREATE -> CreateModeContent(
                    groupName = uiState.groupNameInput,
                    isCreateEnabled = uiState.isCreateEnabled,
                    onGroupNameChange = { value ->
                        uiState = uiState.copy(groupNameInput = value)
                    },
                    onCreateClick = {
                        // TODO(#005): Firestore 그룹 생성 로직 연결
                        navController.navigate(Routes.HOME)
                    },
                    onCancelClick = {
                        uiState = uiState.copy(
                            mode = OnboardingMode.SELECT,
                            groupNameInput = ""
                        )
                    }
                )

                OnboardingMode.JOIN -> JoinModeContent(
                    groupCode = uiState.groupCodeInput,
                    isJoinEnabled = uiState.isJoinEnabled,
                    onGroupCodeChange = { value ->
                        val filtered = value.filter { it.isLetterOrDigit() }.take(6)
                        uiState = uiState.copy(groupCodeInput = filtered)
                    },
                    onJoinClick = {
                        // TODO(#006): 그룹코드 검증 로직 연결
                        navController.navigate(Routes.HOME)
                    },
                    onCancelClick = {
                        uiState = uiState.copy(
                            mode = OnboardingMode.SELECT,
                            groupCodeInput = ""
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SelectModeContent(
    onCreateClick: () -> Unit,
    onJoinClick: () -> Unit,
    onQrClick: () -> Unit
) {
    Image(
        painter = painterResource(id = R.drawable.ic_launcher_foreground),
        contentDescription = stringResource(R.string.app_name),
        modifier = Modifier.size(96.dp)
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(40.dp))

    // 주 버튼: 앰버(secondary) 강조
    Button(
        onClick = onCreateClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary
        )
    ) {
        Text("새 그룹 만들기")
    }
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(
        onClick = onJoinClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Text("그룹 코드 입력")
    }
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(
        onClick = onQrClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Text("QR 스캔으로 참여")
    }
}

@Composable
private fun CreateModeContent(
    groupName: String,
    isCreateEnabled: Boolean,
    onGroupNameChange: (String) -> Unit,
    onCreateClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    Text(
        text = "새 그룹 만들기",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(24.dp))
    OutlinedTextField(
        value = groupName,
        onValueChange = onGroupNameChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("그룹명") },
        singleLine = true
    )
    Spacer(modifier = Modifier.height(24.dp))
    Button(
        onClick = onCreateClick,
        enabled = isCreateEnabled,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            disabledContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
            disabledContentColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.7f)
        )
    ) {
        Text("만들기")
    }
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(
        onClick = onCancelClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Text("취소")
    }
}

@Composable
private fun JoinModeContent(
    groupCode: String,
    isJoinEnabled: Boolean,
    onGroupCodeChange: (String) -> Unit,
    onJoinClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    Text(
        text = "그룹 코드 입력",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(24.dp))
    OutlinedTextField(
        value = groupCode,
        onValueChange = onGroupCodeChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("코드 6자리") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            keyboardType = KeyboardType.Ascii
        ),
        supportingText = { Text("영숫자 6자리") }
    )
    Spacer(modifier = Modifier.height(24.dp))
    Button(
        onClick = onJoinClick,
        enabled = isJoinEnabled,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            disabledContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
            disabledContentColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.7f)
        )
    ) {
        Text("참여하기")
    }
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(
        onClick = onCancelClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Text("취소")
    }
}
