package com.dept.unsujoeunnal.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * 공통 화면 골격.
 *
 * IME(키보드) 대응은 Scaffold 기본 [ScaffoldDefaults.contentWindowInsets](`safeDrawing`)에 맡긴다.
 * 여기에 `.imePadding()`을 또 붙이면 인셋이 이중 적용되어, 키보드 위 빈 공간이 생기고
 * bottomBar 저작권이 본문과 함께 위로 밀려 보인다. (폼팩터/가로비율과는 무관)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    showCopyright: Boolean = true,
    content: @Composable (PaddingValues) -> Unit
) {
    val imeVisible = WindowInsets.isImeVisible

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
        topBar = {
            Box(Modifier.statusBarsPadding()) { topBar() }
        },
        snackbarHost = snackbarHost,
        bottomBar = {
            // 키보드가 올라온 동안은 저작권을 숨겨 입력 영역과 겹치지 않게 한다.
            if (showCopyright && !imeVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    CopyrightFooter()
                }
            }
        },
        content = content
    )
}
