package com.dept.unsujoeunnal.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun WinnerCelebration(
    name: String,
    character: String,
    amount: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            )
        )
    }

    val particles = remember {
        List(36) {
            Triple(
                Random.nextFloat(),
                Random.nextFloat(),
                listOf(
                    Color(0xFF6FB8D6),
                    Color(0xFFE895B3),
                    Color(0xFFD9BA55),
                    Color(0xFFE0846A),
                    Color(0xFF7FBF95),
                    Color(0xFFAD93D6)
                ).random()
            )
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            particles.forEachIndexed { index, (x, yBase, color) ->
                val y = ((yBase + progress.value + index * 0.02f) % 1.2f) * size.height
                drawCircle(
                    color = color,
                    radius = 6f + (index % 4),
                    center = Offset(x * size.width, y)
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = character, fontSize = 56.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "🎉 $name 당첨!",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "%,d원".format(amount),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun LoseFade(
    name: String,
    character: String,
    modifier: Modifier = Modifier
) {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(100)
        alpha.animateTo(1f, animationSpec = tween(700))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = character, fontSize = 40.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = alpha.value)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "아쉽지만 다음 기회에!",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f * alpha.value),
            textAlign = TextAlign.Center
        )
    }
}
