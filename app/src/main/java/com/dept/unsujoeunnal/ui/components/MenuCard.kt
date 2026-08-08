package com.dept.unsujoeunnal.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dept.unsujoeunnal.ui.theme.themedCardAccentPalette
import com.dept.unsujoeunnal.ui.theme.themedPastel

data class MenuCardSpec(
    val label: String,
    val icon: @Composable () -> Unit,
    val accentColor: Color,
    val onClick: () -> Unit
)

@Composable
fun MenuCardGrid(
    items: List<MenuCardSpec>,
    columns: Int = 3,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items) { spec ->
            val accent = themedPastel(spec.accentColor)
            Card(
                onClick = spec.onClick,
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = accent.copy(alpha = 0.22f),
                    contentColor = MaterialTheme.colorScheme.onBackground
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier.aspectRatio(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    spec.icon()
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = spec.label,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

/** 팔레트 순환 액센트를 붙인 메뉴 스펙 목록 */
@Composable
fun List<MenuCardSpec>.withCyclingAccents(): List<MenuCardSpec> {
    val palette = themedCardAccentPalette()
    return mapIndexed { i, spec ->
        spec.copy(accentColor = palette[i % palette.size])
    }
}

@Composable
fun MenuCardEmojiIcon(emoji: String) {
    Text(text = emoji, fontSize = 28.sp, textAlign = TextAlign.Center)
}
