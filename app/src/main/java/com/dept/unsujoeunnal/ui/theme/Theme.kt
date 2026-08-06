package com.dept.unsujoeunnal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = PrimaryNavy,
    onPrimary = Color.White,
    primaryContainer = PrimaryLight,
    onPrimaryContainer = Color.White,
    secondary = AccentAmber,
    onSecondary = Color.White,
    secondaryContainer = AccentDark,
    onSecondaryContainer = Color.White,
    background = BackgroundLightGray,
    onBackground = TextDark,
    surface = Color.White,
    onSurface = TextDark
)

// 다크모드는 후속 버전 검토 항목 — 오늘은 라이트와 동일 값으로 임시 대체
private val DarkColorScheme = LightColorScheme.let {
    darkColorScheme(
        primary = it.primary,
        onPrimary = it.onPrimary,
        primaryContainer = it.primaryContainer,
        onPrimaryContainer = it.onPrimaryContainer,
        secondary = it.secondary,
        onSecondary = it.onSecondary,
        secondaryContainer = it.secondaryContainer,
        onSecondaryContainer = it.onSecondaryContainer,
        background = it.background,
        onBackground = it.onBackground,
        surface = it.surface,
        onSurface = it.onSurface
    )
}

@Composable
fun UnsujoeunnalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
