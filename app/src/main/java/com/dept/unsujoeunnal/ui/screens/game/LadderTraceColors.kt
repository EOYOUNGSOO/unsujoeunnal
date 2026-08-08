package com.dept.unsujoeunnal.ui.screens.game

import androidx.compose.ui.graphics.Color

/**
 * 사다리 트레이스·마커용 딥 파스텔 (크림 배경에서도 구분되도록 채도 상향).
 * 참가자 최대 50명 대비 12색 순환.
 */
val LadderTraceColors = listOf(
    Color(0xFF6FB8D6), // deep pastel blue
    Color(0xFFE895B3), // deep pastel pink
    Color(0xFFD9BA55), // deep pastel yellow
    Color(0xFFE0846A), // deep pastel coral
    Color(0xFF7FBF95), // deep pastel mint
    Color(0xFFAD93D6), // deep pastel lavender
    Color(0xFFE0A465), // deep pastel peach
    Color(0xFF8FADD9), // deep pastel sky
    Color(0xFF6FD6C4), // aqua
    Color(0xFFD66F9E), // rose
    Color(0xFFA8D66F), // lime
    Color(0xFFD69B6F)  // sand
)

fun ladderTraceColor(index: Int): Color =
    LadderTraceColors[index.mod(LadderTraceColors.size)]
