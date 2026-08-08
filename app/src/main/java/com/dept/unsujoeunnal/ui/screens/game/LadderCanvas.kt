package com.dept.unsujoeunnal.ui.screens.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.dept.unsujoeunnal.game.LadderResult
import kotlin.math.hypot

/** 사다리 캔버스 레이아웃(클릭 히트와 그리기 공유) */
private data class LadderLayout(
    val padX: Float,
    val padTop: Float,
    val padBottom: Float,
    val railGap: Float,
    val markerRadius: Float,
    val emojiSize: Float,
    val labelSize: Float,
    val railStroke: Float,
    val rungStroke: Float,
    val traceStroke: Float
) {
    fun xOf(i: Int) = padX + i * railGap
    fun yOf(rowFrac: Float, usableH: Float) = padTop + usableH * rowFrac
}

private fun computeLadderLayout(
    width: Float,
    height: Float,
    n: Int,
    density: Density
): LadderLayout = with(density) {
    val padX = 20.dp.toPx()
    val usableW = (width - padX * 2).coerceAtLeast(1f)
    val railGap = usableW / (n - 1).coerceAtLeast(1)

    // 좌우 레일 간격에 맞춰 캐릭터를 크게 (기존 상한 28px → 레일 비율)
    val markerRadius = (railGap * 0.38f).coerceIn(26f, 80f)
    val emojiSize = (markerRadius * 1.7f).coerceIn(36f, 110f)
    // 이름은 작게
    val labelSize = 9.dp.toPx().coerceIn(8.dp.toPx(), 11.dp.toPx())

    // 이름(위) + 캐릭터 여백
    val padTop = labelSize + markerRadius + 14.dp.toPx()
    val padBottom = markerRadius + 12.dp.toPx()

    val minDim = minOf(width, height)
    val screenScale = (minDim / 360f).coerceIn(0.9f, 2.4f)
    val participantScale = (1f + (n - 2) * 0.05f).coerceIn(1f, 1.6f)
    val railStroke = (railGap * 0.10f * screenScale * participantScale)
        .coerceIn(6f, 28f)
    val rungStroke = (railGap * 0.12f * screenScale * participantScale)
        .coerceIn(7f, 32f)
    val traceStroke = (railStroke * 0.9f).coerceIn(5f, 24f)

    LadderLayout(
        padX = padX,
        padTop = padTop,
        padBottom = padBottom,
        railGap = railGap,
        markerRadius = markerRadius,
        emojiSize = emojiSize,
        labelSize = labelSize,
        railStroke = railStroke,
        rungStroke = rungStroke,
        traceStroke = traceStroke
    )
}

@Composable
fun LadderCanvas(
    participants: List<String>,
    characters: Map<String, String>,
    result: LadderResult,
    /** 참가자 시작 인덱스 → 0f..1f 진행도 */
    progressByIndex: Map<Int, Float>,
    /** 아직 출발하지 않은 캐릭터 클릭 */
    onCharacterClick: (startIndex: Int) -> Unit,
    clickEnabled: Boolean = true,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current

    val canvasModifier = if (isLandscape) {
        modifier
            .fillMaxWidth()
            .aspectRatio(1.75f)
    } else {
        modifier.fillMaxSize()
    }

    Canvas(
        modifier = canvasModifier.pointerInput(participants, clickEnabled, progressByIndex) {
            if (!clickEnabled) return@pointerInput
            detectTapGestures { tap ->
                val n = participants.size
                if (n < 2) return@detectTapGestures
                val layout = computeLadderLayout(size.width.toFloat(), size.height.toFloat(), n, density)
                var bestIndex = -1
                var bestDist = Float.MAX_VALUE
                for (i in 0 until n) {
                    val progress = progressByIndex[i] ?: 0f
                    if (progress > 0f) continue
                    val cx = layout.xOf(i)
                    val cy = layout.padTop
                    val dist = hypot(tap.x - cx, tap.y - cy)
                    if (dist < bestDist) {
                        bestDist = dist
                        bestIndex = i
                    }
                }
                val hitRadius = (layout.markerRadius * 1.6f).coerceIn(48f, 120f)
                if (bestIndex >= 0 && bestDist <= hitRadius) {
                    onCharacterClick(bestIndex)
                }
            }
        }
    ) {
        val n = participants.size
        if (n < 2) return@Canvas
        val layout = computeLadderLayout(size.width, size.height, n, density)
        val usableH = (size.height - layout.padTop - layout.padBottom).coerceAtLeast(1f)
        fun xOf(i: Int) = layout.xOf(i)
        fun yOf(rowFrac: Float) = layout.yOf(rowFrac, usableH)

        for (i in 0 until n) {
            drawLine(
                color = primary.copy(alpha = 0.55f),
                start = Offset(xOf(i), layout.padTop),
                end = Offset(xOf(i), layout.padTop + usableH),
                strokeWidth = layout.railStroke,
                cap = StrokeCap.Round
            )
        }

        val rows = result.rowCount.coerceAtLeast(
            (result.rungs.maxOfOrNull { it.row } ?: 0) + 1
        )
        result.rungs.forEach { rung ->
            val y = yOf((rung.row + 0.5f) / rows)
            drawLine(
                color = primary,
                start = Offset(xOf(rung.leftRailIndex), y),
                end = Offset(xOf(rung.leftRailIndex + 1), y),
                strokeWidth = layout.rungStroke,
                cap = StrokeCap.Round
            )
        }

        participants.forEachIndexed { index, _ ->
            val progress = (progressByIndex[index] ?: 0f).coerceIn(0f, 1f)
            if (progress <= 0f) return@forEachIndexed
            val waypoints = buildOrthogonalOffsets(index, result, rows, ::xOf, ::yOf)
            val color = ladderTraceColor(index)
            val traced = sampleOrthogonalPath(waypoints, progress)
            if (traced.size < 2) return@forEachIndexed
            for (i in 0 until traced.lastIndex) {
                drawLine(
                    color = color,
                    start = traced[i],
                    end = traced[i + 1],
                    strokeWidth = layout.traceStroke,
                    cap = StrokeCap.Square
                )
            }
        }

        // 캐릭터(크게) + 이름(작게, 마커 바로 위) — 동일 좌표로 함께 이동
        participants.forEachIndexed { index, name ->
            val progress = (progressByIndex[index] ?: 0f).coerceIn(0f, 1f)
            val waypoints = buildOrthogonalOffsets(index, result, rows, ::xOf, ::yOf)
            val center = sampleOrthogonalPosition(waypoints, progress)
            val color = ladderTraceColor(index)
            val waiting = progress <= 0f

            drawCircle(
                color = if (waiting) color.copy(alpha = 0.4f) else color,
                radius = layout.markerRadius,
                center = center
            )

            val emoji = characters[name] ?: "•"
            val emojiPaint = android.graphics.Paint().apply {
                textSize = layout.emojiSize
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
            }
            drawContext.canvas.nativeCanvas.drawText(
                emoji,
                center.x,
                center.y + layout.emojiSize * 0.35f,
                emojiPaint
            )

            val paintColor = android.graphics.Color.argb(
                (color.alpha * 255).toInt(),
                (color.red * 255).toInt(),
                (color.green * 255).toInt(),
                (color.blue * 255).toInt()
            )
            val label = name.take(4)
            val labelPaint = android.graphics.Paint().apply {
                this.color = paintColor
                textSize = layout.labelSize
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            drawContext.canvas.nativeCanvas.drawText(
                label,
                center.x,
                center.y - layout.markerRadius - 4f,
                labelPaint
            )
        }
    }
}

/**
 * 축 정렬 경로: (레일, rowFrac)만 변경 — 한 번에 세로 또는 가로만 이동.
 * 연속 동일 점은 제거해 경로가 끊기지 않고 이어지게 한다.
 */
internal fun buildOrthogonalRailPath(
    start: Int,
    result: LadderResult,
    rows: Int
): List<Pair<Int, Float>> {
    val points = mutableListOf<Pair<Int, Float>>()
    var pos = start
    fun add(rail: Int, frac: Float) {
        val last = points.lastOrNull()
        if (last == null || last.first != rail || last.second != frac) {
            points += rail to frac
        }
    }
    add(pos, 0f)
    for (row in 0 until rows) {
        val fracMid = (row + 0.5f) / rows
        val fracBot = (row + 1f) / rows
        add(pos, fracMid)
        val goRight = result.rungs.any { it.row == row && it.leftRailIndex == pos }
        val goLeft = result.rungs.any { it.row == row && it.leftRailIndex == pos - 1 }
        when {
            goRight -> {
                pos += 1
                add(pos, fracMid)
            }
            goLeft -> {
                pos -= 1
                add(pos, fracMid)
            }
        }
        add(pos, fracBot)
    }
    return points
}

internal fun buildOrthogonalOffsets(
    startIndex: Int,
    result: LadderResult,
    rows: Int,
    xOf: (Int) -> Float,
    yOf: (Float) -> Float
): List<Offset> {
    return buildOrthogonalRailPath(startIndex, result, rows).map { (rail, frac) ->
        Offset(xOf(rail), yOf(frac))
    }
}

internal fun sampleOrthogonalPath(waypoints: List<Offset>, progress: Float): List<Offset> {
    if (waypoints.isEmpty()) return emptyList()
    if (progress <= 0f) return listOf(waypoints.first())
    if (progress >= 1f) return waypoints
    if (waypoints.size == 1) return waypoints

    val lengths = FloatArray(waypoints.lastIndex)
    var total = 0f
    for (i in 0 until waypoints.lastIndex) {
        val d = hypot(
            waypoints[i + 1].x - waypoints[i].x,
            waypoints[i + 1].y - waypoints[i].y
        )
        lengths[i] = d
        total += d
    }
    if (total <= 0f) return listOf(waypoints.first())

    val target = total * progress
    var walked = 0f
    val out = mutableListOf(waypoints.first())
    for (i in 0 until waypoints.lastIndex) {
        val seg = lengths[i]
        if (walked + seg >= target) {
            val t = ((target - walked) / seg).coerceIn(0f, 1f)
            val a = waypoints[i]
            val b = waypoints[i + 1]
            out += Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
            return out
        }
        walked += seg
        out += waypoints[i + 1]
    }
    return waypoints
}

internal fun sampleOrthogonalPosition(waypoints: List<Offset>, progress: Float): Offset {
    val path = sampleOrthogonalPath(waypoints, progress)
    return path.lastOrNull() ?: Offset.Zero
}
