package com.dept.unsujoeunnal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * 파스텔 두들 라이트 테마.
 * primary는 잉크브라운으로 텍스트·아웃라인 대비(WCAG AA)를 확보하고,
 * 카드/면 강조는 Pastel* / primaryContainer 로 표현합니다.
 */
private val LightColorScheme = lightColorScheme(
    primary = InkBrown,
    onPrimary = SurfaceCreamCard,
    primaryContainer = PastelBlue,
    onPrimaryContainer = InkBrown,
    secondary = PastelCoral,
    onSecondary = InkBrown,
    secondaryContainer = PastelPeach,
    onSecondaryContainer = InkBrown,
    tertiary = PastelMint,
    onTertiary = InkBrown,
    background = BackgroundCream,
    onBackground = InkBrown,
    surface = SurfaceCreamCard,
    onSurface = InkBrown,
    onSurfaceVariant = TextMuted,
    surfaceVariant = Color(0xFFF0E6D8),
    outline = InkBrown.copy(alpha = 0.28f),
    error = Color(0xFFB3261E),
    onError = Color.White
)

/**
 * 다크모드: 배경·서피스는 어둡게, on* 는 밝은 글자로 대비 확보.
 * 카드는 surface를 쓰고 PastelListCard 등에서 contentColor=onSurface를 명시합니다.
 */
private val DarkColorScheme = darkColorScheme(
    primary = PrimaryOnDark,
    onPrimary = Color(0xFF0D1B2A),
    primaryContainer = PrimaryNavy,
    onPrimaryContainer = TextLight,
    secondary = AccentAmber,
    onSecondary = Color(0xFF1A1205),
    secondaryContainer = AccentDark,
    onSecondaryContainer = TextLight,
    tertiary = PastelMintDark,
    onTertiary = TextLight,
    background = BackgroundDark,
    onBackground = TextLight,
    surface = SurfaceDark,
    onSurface = TextLight,
    onSurfaceVariant = TextMutedLight,
    surfaceVariant = SurfaceVariantDark,
    outline = Color(0xFF5A6478),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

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
