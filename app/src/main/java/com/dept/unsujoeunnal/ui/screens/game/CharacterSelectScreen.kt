package com.dept.unsujoeunnal.ui.screens.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.navigation.NavController
import com.dept.unsujoeunnal.ui.components.AppScaffold
import com.dept.unsujoeunnal.ui.navigation.Routes
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterSelectScreen(
    navController: NavController,
    viewModel: GameSessionViewModel,
    modifier: Modifier = Modifier
) {
    val order by viewModel.participantOrder.collectAsState()
    val characters by viewModel.characterMap.collectAsState()
    var editingName by remember { mutableStateOf<String?>(null) }

    // 드래그 중에는 로컬 순서로 연속 이동 (StateFlow 갱신으로 제스처가 끊기지 않게)
    var localOrder by remember { mutableStateOf(order) }
    var draggingName by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val density = LocalDensity.current
    val itemHeightPx = with(density) { 72.dp.toPx() }
    val latestOrder = rememberUpdatedState(order)

    LaunchedEffect(Unit) {
        viewModel.ensureCharactersAssigned()
    }

    LaunchedEffect(order, draggingName) {
        if (draggingName == null) {
            localOrder = order
        }
    }

    editingName?.let { name ->
        AlertDialog(
            onDismissRequest = { editingName = null },
            title = { Text("$name 캐릭터 선택") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.height(220.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CHARACTER_PRESETS) { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 32.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    viewModel.setCharacter(name, emoji)
                                    editingName = null
                                }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { editingName = null }) { Text("닫기") }
            }
        )
    }

    val displayOrder = if (draggingName != null) localOrder else order

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("캐릭터 선택") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                text = "가나다순·랜덤으로 맞추거나, 이름을 길게 눌러 드래그해 순서를 바꿀 수 있습니다. 캐릭터(이모지)를 누르면 변경합니다.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (draggingName != null) return@OutlinedButton
                        viewModel.sortParticipantsByName()
                    },
                    modifier = Modifier.weight(1f),
                    enabled = draggingName == null && order.size >= 2,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("가나다순")
                }
                OutlinedButton(
                    onClick = {
                        if (draggingName != null) return@OutlinedButton
                        viewModel.shuffleParticipants()
                    },
                    modifier = Modifier.weight(1f),
                    enabled = draggingName == null && order.size >= 2,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("랜덤")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                itemsIndexed(
                    items = displayOrder,
                    key = { _, name -> name }
                ) { index, name ->
                    val isDragging = draggingName == name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                if (isDragging) {
                                    translationY = dragOffsetY
                                    shadowElevation = 8.dp.toPx()
                                }
                            }
                            .shadow(
                                elevation = if (isDragging) 6.dp else 0.dp,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isDragging) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDragging) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = RoundedCornerShape(10.dp)
                            )
                            .pointerInput(name) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        val startIndex = latestOrder.value.indexOf(name)
                                        if (startIndex < 0) return@detectDragGesturesAfterLongPress
                                        draggingName = name
                                        dragStartIndex = startIndex
                                        localOrder = latestOrder.value
                                        totalDragY = 0f
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingName = null
                                        dragStartIndex = -1
                                        totalDragY = 0f
                                        dragOffsetY = 0f
                                        localOrder = latestOrder.value
                                    },
                                    onDragEnd = {
                                        draggingName = null
                                        dragStartIndex = -1
                                        totalDragY = 0f
                                        dragOffsetY = 0f
                                        viewModel.setParticipantOrder(localOrder)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (draggingName != name || dragStartIndex < 0) return@detectDragGesturesAfterLongPress
                                        totalDragY += dragAmount.y
                                        val list = localOrder.toMutableList()
                                        val target = (dragStartIndex +
                                            (totalDragY / itemHeightPx).roundToInt())
                                            .coerceIn(0, list.lastIndex)
                                        val current = list.indexOf(name)
                                        if (current >= 0 && target != current) {
                                            list.removeAt(current)
                                            list.add(target, name)
                                            localOrder = list
                                            viewModel.setParticipantOrder(list)
                                        }
                                        val visualIndex = localOrder.indexOf(name)
                                        dragOffsetY =
                                            totalDragY - (visualIndex - dragStartIndex) * itemHeightPx
                                    }
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "순서 변경",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = characters[name] ?: "❓",
                            fontSize = 28.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = draggingName == null) {
                                    editingName = name
                                }
                                .padding(4.dp)
                        )
                    }
                }
            }
            Button(
                onClick = { navController.navigate(Routes.WINNER_CONFIG) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text("다음")
            }
        }
    }
}
