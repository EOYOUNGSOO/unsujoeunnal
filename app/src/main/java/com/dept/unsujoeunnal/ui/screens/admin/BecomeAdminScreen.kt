package com.dept.unsujoeunnal.ui.screens.admin

import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dept.unsujoeunnal.ui.components.AppScaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.repository.GroupRepository
import com.dept.unsujoeunnal.data.repository.InvalidTransferCodeException
import com.dept.unsujoeunnal.data.repository.TransferExpiredException
import com.dept.unsujoeunnal.ui.navigation.Routes
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BecomeAdminScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val groupRepository = remember { GroupRepository(userPreferences) }
    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)

    var codeInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("관리자 되기") },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = "관리자에게 받은 6자리 이관코드를 입력하세요.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = codeInput,
                onValueChange = { value ->
                    codeInput = value.filter { it.isDigit() }.take(6)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("이관코드") },
                singleLine = true,
                enabled = !isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    val code = groupCode
                    if (code.isNullOrBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar("그룹에 먼저 참여해주세요")
                        }
                        return@Button
                    }
                    scope.launch {
                        isLoading = true
                        val result = groupRepository.claimAdmin(code, codeInput)
                        isLoading = false
                        result.fold(
                            onSuccess = {
                                snackbarHostState.showSnackbar("관리자가 되었습니다")
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.BECOME_ADMIN) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onFailure = { error ->
                                val message = when (error) {
                                    is InvalidTransferCodeException,
                                    is TransferExpiredException -> error.message
                                    else -> error.message ?: "승계에 실패했습니다"
                                }
                                snackbarHostState.showSnackbar(message.orEmpty())
                            }
                        )
                    }
                },
                enabled = codeInput.length == 6 && !isLoading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    disabledContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                } else {
                    Text("관리자 되기")
                }
            }
        }
    }
}
