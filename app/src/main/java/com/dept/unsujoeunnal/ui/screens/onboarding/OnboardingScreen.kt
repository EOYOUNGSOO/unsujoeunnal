package com.dept.unsujoeunnal.ui.screens.onboarding

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.components.WideActionCard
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.dept.unsujoeunnal.R
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.repository.AuthFailedException
import com.dept.unsujoeunnal.data.repository.AuthRepository
import com.dept.unsujoeunnal.data.repository.CodeCollisionException
import com.dept.unsujoeunnal.data.repository.GroupNotFoundException
import com.dept.unsujoeunnal.data.repository.GroupRepository
import com.dept.unsujoeunnal.data.repository.InvalidGroupCodeException
import com.dept.unsujoeunnal.data.repository.NetworkException
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.ui.theme.PastelBlue
import com.dept.unsujoeunnal.ui.theme.PastelCoral
import com.dept.unsujoeunnal.ui.theme.PastelMint
import com.google.zxing.integration.android.IntentIntegrator
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val groupRepository = remember {
        GroupRepository(
            userPreferences = UserPreferences(context.applicationContext),
            authRepository = AuthRepository()
        )
    }

    var uiState by remember { mutableStateOf(OnboardingUiState()) }
    var isLoading by remember { mutableStateOf(false) }
    var shareGroupCode by remember { mutableStateOf<String?>(null) }

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun navigateHome() {
        navController.navigate(Routes.HOME) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun joinWithCode(rawCode: String) {
        if (isLoading) return
        scope.launch {
            isLoading = true
            val result = groupRepository.joinGroup(rawCode)
            isLoading = false
            result.fold(
                onSuccess = { navigateHome() },
                onFailure = { error ->
                    val message = when (error) {
                        is GroupNotFoundException -> error.message
                        is AuthFailedException -> error.message
                        is InvalidGroupCodeException -> error.message
                        is NetworkException -> error.message
                        else -> error.message ?: "참여에 실패했습니다. 다시 시도해주세요"
                    }
                    showMessage(message.orEmpty())
                }
            )
        }
    }

    val qrScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val intentResult = IntentIntegrator.parseActivityResult(
            activityResult.resultCode,
            activityResult.data
        )
        val scanned = intentResult?.contents?.trim().orEmpty()
        if (scanned.isEmpty()) {
            showMessage("스캔이 취소되었습니다")
            return@rememberLauncherForActivityResult
        }
        val normalized = scanned.filter { it.isLetterOrDigit() }.uppercase()
        if (!normalized.matches(Regex("^[A-Z0-9]{6}$"))) {
            showMessage("올바른 그룹 코드가 아닙니다")
            return@rememberLauncherForActivityResult
        }
        uiState = uiState.copy(
            mode = OnboardingMode.JOIN,
            groupCodeInput = normalized
        )
        joinWithCode(normalized)
    }

    fun launchQrScanner() {
        val activity = context as? Activity ?: return
        val intent = IntentIntegrator(activity)
            .setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
            .setPrompt("그룹 QR 코드를 스캔하세요")
            .setBeepEnabled(false)
            .setOrientationLocked(true)
            .setBarcodeImageEnabled(false)
            .createScanIntent()
        qrScanLauncher.launch(intent)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchQrScanner()
        } else {
            showMessage("카메라 권한이 필요합니다")
        }
    }

    fun requestQrScan() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchQrScanner()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (shareGroupCode != null) {
        GroupShareDialog(
            groupCode = shareGroupCode!!,
            onConfirm = {
                shareGroupCode = null
                navigateHome()
            },
            onCopied = { showMessage("그룹 코드가 복사되었습니다") }
        )
    }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            when (uiState.mode) {
                OnboardingMode.SELECT -> SelectModeContent(
                    onCreateClick = {
                        uiState = uiState.copy(mode = OnboardingMode.CREATE)
                    },
                    onJoinClick = {
                        uiState = uiState.copy(mode = OnboardingMode.JOIN)
                    },
                    onQrClick = { requestQrScan() }
                )

                OnboardingMode.CREATE -> CreateModeContent(
                    groupName = uiState.groupNameInput,
                    isCreateEnabled = uiState.isCreateEnabled && !isLoading,
                    isLoading = isLoading,
                    onGroupNameChange = { value ->
                        uiState = uiState.copy(groupNameInput = value)
                    },
                    onCreateClick = {
                        // #005: Firestore 그룹 생성 로직
                        if (isLoading) return@CreateModeContent
                        scope.launch {
                            isLoading = true
                            val result = groupRepository.createGroup(uiState.groupNameInput)
                            isLoading = false
                            result.fold(
                                onSuccess = { code ->
                                    // #007: 생성 성공 후 QR 공유 다이얼로그
                                    shareGroupCode = code
                                },
                                onFailure = { error ->
                                    val message = when (error) {
                                        is NetworkException -> error.message
                                        is CodeCollisionException -> error.message
                                        else -> error.message ?: "그룹 생성에 실패했습니다"
                                    }
                                    showMessage(message.orEmpty())
                                }
                            )
                        }
                    },
                    onCancelClick = {
                        if (isLoading) return@CreateModeContent
                        uiState = uiState.copy(
                            mode = OnboardingMode.SELECT,
                            groupNameInput = ""
                        )
                    }
                )

                OnboardingMode.JOIN -> JoinModeContent(
                    groupCode = uiState.groupCodeInput,
                    isJoinEnabled = uiState.isJoinEnabled && !isLoading,
                    isLoading = isLoading,
                    onGroupCodeChange = { value ->
                        val filtered = value.filter { it.isLetterOrDigit() }
                            .uppercase()
                            .take(6)
                        uiState = uiState.copy(groupCodeInput = filtered)
                    },
                    onJoinClick = {
                        // #006: 그룹코드 검증 + 익명 인증
                        joinWithCode(uiState.groupCodeInput)
                    },
                    onCancelClick = {
                        if (isLoading) return@JoinModeContent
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

    WideActionCard(
        label = "새 그룹 만들기",
        emoji = "🏠",
        accentColor = PastelCoral,
        onClick = onCreateClick
    )
    Spacer(modifier = Modifier.height(12.dp))
    WideActionCard(
        label = "그룹 코드 입력",
        emoji = "⌨️",
        accentColor = PastelBlue,
        onClick = onJoinClick
    )
    Spacer(modifier = Modifier.height(12.dp))
    WideActionCard(
        label = "QR 스캔으로 참여",
        emoji = "📷",
        accentColor = PastelMint,
        onClick = onQrClick
    )
}

@Composable
private fun CreateModeContent(
    groupName: String,
    isCreateEnabled: Boolean,
    isLoading: Boolean,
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
        singleLine = true,
        enabled = !isLoading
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
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onSecondary
            )
        } else {
            Text("만들기")
        }
    }
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(
        onClick = onCancelClick,
        enabled = !isLoading,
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
    isLoading: Boolean,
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
        enabled = !isLoading,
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
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onSecondary
            )
        } else {
            Text("참여하기")
        }
    }
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(
        onClick = onCancelClick,
        enabled = !isLoading,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Text("취소")
    }
}
