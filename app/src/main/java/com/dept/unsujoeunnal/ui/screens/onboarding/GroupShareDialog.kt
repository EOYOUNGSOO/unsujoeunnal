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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dept.unsujoeunnal.ui.theme.InkBrown
import com.dept.unsujoeunnal.ui.theme.SurfaceCreamCard
import com.dept.unsujoeunnal.utils.QrCodeGenerator

@Composable
fun GroupShareDialog(
    groupCode: String,
    onConfirm: () -> Unit,
    onCopied: () -> Unit = {}
) {
    val context = LocalContext.current
    val qrBitmap = remember(groupCode) {
        QrCodeGenerator.generate(groupCode)
    }

    AlertDialog(
        onDismissRequest = onConfirm,
        containerColor = SurfaceCreamCard,
        title = {
            Text(
                text = "그룹이 생성되었습니다",
                style = MaterialTheme.typography.titleLarge,
                color = InkBrown
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "아래 코드를 부서원에게 공유하세요",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkBrown
                )
                Text(
                    text = groupCode,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkBrown
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceCreamCard)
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
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("groupCode", groupCode))
                        onCopied()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = InkBrown
                    )
                ) {
                    Text("코드 복사")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text("확인")
            }
        }
    )
}
