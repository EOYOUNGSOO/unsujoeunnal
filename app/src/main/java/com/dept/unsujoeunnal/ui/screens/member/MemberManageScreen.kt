package com.dept.unsujoeunnal.ui.screens.member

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.dept.unsujoeunnal.ui.components.AppScaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.repository.DuplicateMemberException
import com.dept.unsujoeunnal.data.repository.InvalidMemberNameException
import com.dept.unsujoeunnal.data.repository.MemberLimitExceededException
import com.dept.unsujoeunnal.data.repository.MemberRepository
import com.dept.unsujoeunnal.ui.components.PastelListCard
import com.dept.unsujoeunnal.ui.components.rememberIsAdmin
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.ui.theme.PastelPeach
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberManageScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val memberRepository = remember { MemberRepository() }
    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)
    val isAdmin by rememberIsAdmin(groupCode.orEmpty())

    var uiState by remember { mutableStateOf(MemberManageUiState()) }

    // #011: AdminGuard 적용 — 비관리자면 홈으로 복귀
    LaunchedEffect(isAdmin) {
        if (isAdmin == false) {
            snackbarHostState.showSnackbar("관리자만 접근 가능합니다")
            navController.navigate(Routes.HOME) {
                popUpTo(Routes.MEMBER_MANAGE) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // #009: Firestore members 컬렉션 실시간 조회
    LaunchedEffect(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) {
            uiState = uiState.copy(members = emptyList())
            return@LaunchedEffect
        }
        memberRepository.observeMembers(code).collect { names ->
            uiState = uiState.copy(members = names)
        }
    }

    if (uiState.isDialogOpen) {
        MemberEditDialog(
            isEditMode = uiState.editingTarget != null,
            nameInput = uiState.nameInput,
            errorMessage = uiState.dialogError,
            isSaving = uiState.isSaving,
            onNameChange = { value ->
                uiState = uiState.copy(nameInput = value, dialogError = null)
            },
            onSave = {
                val code = groupCode ?: return@MemberEditDialog
                scope.launch {
                    uiState = uiState.copy(isSaving = true, dialogError = null)
                    val result = if (uiState.editingTarget == null) {
                        // #009/#010: 추가 + 서버 인원 재확인
                        memberRepository.addMember(code, uiState.nameInput)
                    } else {
                        memberRepository.renameMember(
                            groupCode = code,
                            oldName = uiState.editingTarget!!,
                            newName = uiState.nameInput
                        )
                    }
                    uiState = uiState.copy(isSaving = false)
                    result.fold(
                        onSuccess = {
                            uiState = uiState.copy(
                                isDialogOpen = false,
                                editingTarget = null,
                                nameInput = "",
                                dialogError = null
                            )
                        },
                        onFailure = { error ->
                            when (error) {
                                is DuplicateMemberException,
                                is InvalidMemberNameException -> {
                                    uiState = uiState.copy(dialogError = error.message)
                                }
                                is MemberLimitExceededException -> {
                                    uiState = uiState.copy(
                                        isDialogOpen = false,
                                        showLimitDialog = true,
                                        nameInput = "",
                                        editingTarget = null
                                    )
                                }
                                else -> {
                                    snackbarHostState.showSnackbar(
                                        error.message ?: "저장에 실패했습니다"
                                    )
                                }
                            }
                        }
                    )
                }
            },
            onDismiss = {
                uiState = uiState.copy(
                    isDialogOpen = false,
                    editingTarget = null,
                    nameInput = "",
                    dialogError = null
                )
            }
        )
    }

    uiState.deleteTarget?.let { target ->
        MemberDeleteConfirmDialog(
            memberName = target,
            onConfirm = {
                val code = groupCode
                uiState = uiState.copy(deleteTarget = null)
                if (code != null) {
                    scope.launch {
                        // #009: Firestore 삭제
                        val result = memberRepository.deleteMember(code, target)
                        result.exceptionOrNull()?.let {
                            snackbarHostState.showSnackbar(it.message ?: "삭제에 실패했습니다")
                        }
                    }
                }
            },
            onDismiss = { uiState = uiState.copy(deleteTarget = null) }
        )
    }

    if (uiState.showLimitDialog) {
        MemberLimitDialog(
            onDismiss = { uiState = uiState.copy(showLimitDialog = false) }
        )
    }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    val countColor = if (uiState.isAtLimit) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                    Text(
                        text = "부서원 관리 (${uiState.memberCount}/${MemberRepository.MAX_MEMBERS})",
                        color = countColor
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        when {
            isAdmin == null || groupCode == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            isAdmin == true -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.members, key = { it }) { name ->
                            MemberRow(
                                name = name,
                                onEdit = {
                                    uiState = uiState.copy(
                                        isDialogOpen = true,
                                        editingTarget = name,
                                        nameInput = name,
                                        dialogError = null
                                    )
                                },
                                onDelete = {
                                    uiState = uiState.copy(deleteTarget = name)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            uiState = uiState.copy(
                                isDialogOpen = true,
                                editingTarget = null,
                                nameInput = "",
                                dialogError = null
                            )
                        },
                        enabled = uiState.canAddMember,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            disabledContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                            disabledContentColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.7f)
                        )
                    ) {
                        Text("+ 부서원 추가 (${uiState.memberCount}/${MemberRepository.MAX_MEMBERS})")
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberRow(
    name: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    PastelListCard(accentColor = PastelPeach) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "수정",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "삭제",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
