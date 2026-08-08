package com.dept.unsujoeunnal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 참고 이미지의 크림 배경 */
val BackgroundCream = Color(0xFFF7F1E8)
val SurfaceCreamCard = Color(0xFFFFFDF9)

val PastelBlue = Color(0xFFAEE0F0)
val PastelPink = Color(0xFFF7C6D9)
val PastelYellow = Color(0xFFF6E28C)
val PastelCoral = Color(0xFFF3A896)
val PastelMint = Color(0xFFBFE3C8)
val PastelLavender = Color(0xFFD6C6EE)
val PastelPeach = Color(0xFFF6C89A)
val PastelSky = Color(0xFFC6D9F2)

/** 다크모드용 채도·명도 조정 액센트(테두리·칩) */
val PastelBlueDark = Color(0xFF6BA3B8)
val PastelPinkDark = Color(0xFFC489A0)
val PastelYellowDark = Color(0xFFC4B05A)
val PastelCoralDark = Color(0xFFC48472)
val PastelMintDark = Color(0xFF7FAF90)
val PastelLavenderDark = Color(0xFF9A88B8)
val PastelPeachDark = Color(0xFFC4926A)
val PastelSkyDark = Color(0xFF7A93B5)

/** 손그림 라인 느낌의 진한 잉크색(검정 대신) */
val InkBrown = Color(0xFF5A4B3B)
val TextMuted = Color(0xFF8A7A68)

/** 홈 메뉴 카드 순환 액센트 */
val CARD_ACCENT_PALETTE = listOf(
    PastelBlue, PastelPink, PastelYellow, PastelCoral,
    PastelMint, PastelLavender, PastelPeach, PastelSky
)

private val CARD_ACCENT_PALETTE_DARK = listOf(
    PastelBlueDark, PastelPinkDark, PastelYellowDark, PastelCoralDark,
    PastelMintDark, PastelLavenderDark, PastelPeachDark, PastelSkyDark
)

/** 다크모드 유지용 */
val BackgroundDark = Color(0xFF12151C)
val SurfaceDark = Color(0xFF1C2230)
val SurfaceVariantDark = Color(0xFF2A3142)
val TextLight = Color(0xFFE8EAED)
val TextMutedLight = Color(0xFFB0B8C4)
val PrimaryOnDark = Color(0xFF8FB0E8)
val AccentAmber = Color(0xFFE8A33D)
val AccentDark = Color(0xFFC97F1B)
val PrimaryNavy = Color(0xFF1F3864)

/** 현재 테마에 맞는 파스텔 액센트 */
@Composable
fun themedPastel(light: Color): Color {
    if (!isSystemInDarkTheme()) return light
    return when (light) {
        PastelBlue -> PastelBlueDark
        PastelPink -> PastelPinkDark
        PastelYellow -> PastelYellowDark
        PastelCoral -> PastelCoralDark
        PastelMint -> PastelMintDark
        PastelLavender -> PastelLavenderDark
        PastelPeach -> PastelPeachDark
        PastelSky -> PastelSkyDark
        else -> light
    }
}

@Composable
fun themedCardAccentPalette(): List<Color> =
    if (isSystemInDarkTheme()) CARD_ACCENT_PALETTE_DARK else CARD_ACCENT_PALETTE
