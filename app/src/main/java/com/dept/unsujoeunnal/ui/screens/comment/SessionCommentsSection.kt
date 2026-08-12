package com.dept.unsujoeunnal.ui.screens.comment

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.dept.unsujoeunnal.data.model.Comment
import com.dept.unsujoeunnal.data.repository.AuthRepository
import com.dept.unsujoeunnal.data.repository.CommentRepository
import com.dept.unsujoeunnal.ui.components.PastelListCard
import com.dept.unsujoeunnal.ui.theme.PastelLavender
import com.dept.unsujoeunnal.utils.BannedWordFilter
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 일별기록 펼침 등에서 쓰는 세션 단위 익명 댓글 UI.
 * LazyColumn 중첩을 피하기 위해 Column + forEach로 목록을 그립니다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SessionCommentsSection(
    groupCode: String,
    sessionId: String,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val commentRepository = remember { CommentRepository() }
    val authRepository = remember { AuthRepository() }

    val commentsFlow = remember(groupCode, sessionId) {
        if (groupCode.isBlank() || sessionId.isBlank()) flowOf(emptyList())
        else commentRepository.observeComments(groupCode, sessionId)
    }
    val comments by commentsFlow.collectAsState(initial = emptyList())
    var myUid by remember { mutableStateOf(commentRepository.currentUid()) }

    LaunchedEffect(groupCode, sessionId) {
        authRepository.ensureAnonymousSignIn()
        myUid = commentRepository.currentUid()
    }

    var input by remember(sessionId) { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Comment?>(null) }
    var isSending by remember { mutableStateOf(false) }

    val canSubmit = input.isNotBlank() &&
        input.length <= CommentRepository.MAX_LENGTH &&
        !isSending &&
        groupCode.isNotBlank() &&
        sessionId.isNotBlank()

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "댓글",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (comments.isEmpty()) {
            Text(
                text = "아직 댓글이 없습니다. 첫 댓글을 남겨보세요.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                comments.forEach { comment ->
                    val isMine = myUid != null && comment.anonymousUid == myUid
                    CommentRow(
                        comment = comment,
                        isMine = isMine,
                        onLongPress = {
                            if (isMine) pendingDelete = comment
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { value ->
                    if (value.length <= CommentRepository.MAX_LENGTH) {
                        input = value
                    }
                },
                modifier = Modifier.weight(1f),
                placeholder = { Text("이 게임에 댓글…") },
                supportingText = {
                    Text("${input.length}/${CommentRepository.MAX_LENGTH}")
                },
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val content = input.trim()
                    if (content.isEmpty()) return@IconButton
                    if (BannedWordFilter.containsBannedWord(content)) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "부적절한 표현이 포함되어 있어 등록할 수 없습니다"
                            )
                        }
                        return@IconButton
                    }
                    scope.launch {
                        isSending = true
                        val result = commentRepository.addComment(groupCode, sessionId, content)
                        isSending = false
                        result.fold(
                            onSuccess = { input = "" },
                            onFailure = { error ->
                                snackbarHostState.showSnackbar(
                                    error.message ?: "등록에 실패했습니다"
                                )
                            }
                        )
                    }
                },
                enabled = canSubmit
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "등록",
                    tint = if (canSubmit) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    }
                )
            }
        }

        SnackbarHost(hostState = snackbarHostState)
    }

    pendingDelete?.let { comment ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("댓글 삭제") },
            text = { Text("이 댓글을 삭제할까요?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            val result = commentRepository.deleteComment(
                                groupCode,
                                sessionId,
                                comment.id
                            )
                            result.onFailure { error ->
                                snackbarHostState.showSnackbar(
                                    error.message ?: "삭제에 실패했습니다"
                                )
                            }
                        }
                    }
                ) {
                    Text("삭제")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("취소")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommentRow(
    comment: Comment,
    isMine: Boolean,
    onLongPress: () -> Unit
) {
    val timeLabel = if (comment.createdAtMillis > 0L) {
        Instant.ofEpochMilli(comment.createdAtMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MM/dd HH:mm"))
    } else {
        ""
    }
    PastelListCard(
        accentColor = PastelLavender,
        modifier = Modifier.combinedClickable(
            onClick = {},
            onLongClick = onLongPress
        ),
        shape = RoundedCornerShape(
            topStart = 6.dp,
            topEnd = 18.dp,
            bottomEnd = 18.dp,
            bottomStart = 18.dp
        ),
        contentPadding = 10.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (isMine) "익명 (나)" else "익명",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (timeLabel.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = comment.content,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
