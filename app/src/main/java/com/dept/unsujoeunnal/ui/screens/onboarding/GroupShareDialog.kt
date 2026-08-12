package com.dept.unsujoeunnal.ui.screens.onboarding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dept.unsujoeunnal.utils.QrCodeGenerator

/**
 * 그룹 코드 QR을 언제든 다시 볼 수 있는 팝업.
 * 생성 직후 공유 다이얼로그([GroupShareDialog])와 홈의 "QR 보기"에서 공통 사용합니다.
 */
@Composable
fun GroupQrDialog(
    groupCode: String,
    onDismiss: () -> Unit,
    title: String = "그룹 QR 코드",
    message: String = "부서원에게 코드 또는 QR을 공유하세요",
    onCopied: () -> Unit = {},
    confirmLabel: String = "닫기"
) {
    val context = LocalContext.current
    val qrBitmap = remember(groupCode) {
        QrCodeGenerator.generate(groupCode)
    }
    val scheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = scheme.surface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurface
                )
                Text(
                    text = groupCode,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "그룹 코드 QR",
                        modifier = Modifier.size(220.dp)
                    )
                }
                OutlinedButton(
                    onClick = {
                        val clipboard =
                            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("groupCode", groupCode))
                        onCopied()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = scheme.onSurface
                    )
                ) {
                    Text("코드 복사")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.secondary,
                    contentColor = scheme.onSecondary
                )
            ) {
                Text(confirmLabel)
            }
        }
    )
}

@Composable
fun GroupShareDialog(
    groupCode: String,
    onConfirm: () -> Unit,
    onCopied: () -> Unit = {}
) {
    GroupQrDialog(
        groupCode = groupCode,
        onDismiss = onConfirm,
        title = "그룹이 생성되었습니다",
        message = "아래 코드를 부서원에게 공유하세요",
        onCopied = onCopied,
        confirmLabel = "확인"
    )
}
