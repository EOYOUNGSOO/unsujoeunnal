package com.dept.unsujoeunnal.ui.screens.game

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.utils.SoundEffect
import com.dept.unsujoeunnal.utils.SoundPlayer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 기존 전체 동시 실행 2200ms 대비 50% 속도 → 2배 시간 */
private const val SINGLE_RUN_DURATION_MS = 4400
private const val BATCH_RUN_DURATION_MS = 4400

@Composable
fun LadderGameScreen(
    navController: NavController,
    viewModel: GameSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val soundEnabled by userPreferences.soundEnabled.collectAsState(initial = true)
    val soundPlayer = remember { SoundPlayer() }
    DisposableEffect(Unit) {
        onDispose { soundPlayer.release() }
    }

    val order by viewModel.participantOrder.collectAsState()
    val selected by viewModel.selectedParticipants.collectAsState()
    val characters by viewModel.characterMap.collectAsState()
    val result by viewModel.ladderResult.collectAsState()

    val participants = order.ifEmpty { selected.toList() }
    val ladder = result
    val isLandscape =
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val scope = rememberCoroutineScope()
    val runMutex = remember { Mutex() }

    var phase by remember { mutableStateOf("select") }
    var progressByIndex by remember { mutableStateOf<Map<Int, Float>>(emptyMap()) }
    var runningIndex by remember { mutableStateOf<Int?>(null) }
    var reveal by remember { mutableStateOf(false) }
    var batchTriggered by remember { mutableStateOf(false) }
    var finishedOrder by remember { mutableStateOf<List<Int>>(emptyList()) }

    val animatables = remember(participants) {
        List(participants.size) { Animatable(0f) }
    }

    fun syncProgressFromAnimatables() {
        progressByIndex = animatables.mapIndexed { i, a -> i to a.value }.toMap()
    }

    fun markFinished(index: Int) {
        if (index !in finishedOrder) {
            finishedOrder = finishedOrder + index
        }
    }

    LaunchedEffect(Unit) {
        // 진입 직후 한 프레임 ladder 미설정으로 즉시 pop 되는 것 방지
        delay(400)
        if (viewModel.ladderResult.value == null) {
            navController.popBackStack()
        }
    }

    suspend fun finishAndNavigate() {
        phase = "reveal"
        reveal = true
        soundPlayer.playEffect(SoundEffect.REVEAL, soundEnabled)
        delay(900)
        navController.navigate(Routes.RESULT) {
            popUpTo(Routes.LADDER_GAME) { inclusive = true }
        }
    }

    suspend fun runRemainingBatch() {
        if (ladder == null || batchTriggered) return
        batchTriggered = true
        phase = "batch"
        runningIndex = null
        soundPlayer.playEffect(SoundEffect.START, soundEnabled)
        coroutineScope {
            animatables.mapIndexed { index, anim ->
                async {
                    if (anim.value < 1f) {
                        anim.animateTo(
                            1f,
                            animationSpec = tween(BATCH_RUN_DURATION_MS, easing = LinearEasing)
                        )
                    }
                }
            }.awaitAll()
        }
        syncProgressFromAnimatables()
        animatables.indices.forEach { index ->
            if (animatables[index].value >= 1f) markFinished(index)
        }
        finishAndNavigate()
    }

    suspend fun runSingle(startIndex: Int) {
        val currentLadder = ladder ?: return
        if (startIndex !in participants.indices) return
        if (animatables[startIndex].value > 0f) return

        phase = "run"
        runningIndex = startIndex
        soundPlayer.playEffect(SoundEffect.START, soundEnabled)

        animatables[startIndex].snapTo(0f)
        animatables[startIndex].animateTo(
            1f,
            animationSpec = tween(SINGLE_RUN_DURATION_MS, easing = LinearEasing)
        )
        syncProgressFromAnimatables()
        runningIndex = null
        val updatedFinished = if (startIndex in finishedOrder) {
            finishedOrder
        } else {
            finishedOrder + startIndex
        }
        finishedOrder = updatedFinished

        val confirmedWinnerNames = updatedFinished
            .mapNotNull { participants.getOrNull(it) }
            .filter { it in currentLadder.winnerParticipants }
            .toSet()
        val allWinnersConfirmed =
            currentLadder.winnerParticipants.isNotEmpty() &&
                confirmedWinnerNames.containsAll(currentLadder.winnerParticipants)
        val remaining = animatables.count { it.value < 1f }

        when {
            allWinnersConfirmed && remaining > 0 -> runRemainingBatch()
            remaining == 0 -> finishAndNavigate()
            else -> phase = "select"
        }
    }

    fun onCharacterClick(startIndex: Int) {
        if (phase != "select" || batchTriggered) return
        if (animatables.getOrNull(startIndex)?.value ?: 1f > 0f) return
        scope.launch {
            runMutex.withLock {
                if (phase != "select" || batchTriggered) return@withLock
                if (animatables[startIndex].value > 0f) return@withLock
                runSingle(startIndex)
            }
        }
    }

    // 진행 중 프레임 동기화 (단일/일괄)
    LaunchedEffect(phase, runningIndex) {
        if (phase != "run" && phase != "batch") return@LaunchedEffect
        while (phase == "run" || phase == "batch") {
            syncProgressFromAnimatables()
            delay(16)
        }
    }

    LadderGameTwoPaneHost(
        participants = participants,
        characters = characters,
        ladder = ladder,
        phase = phase,
        progressByIndex = progressByIndex,
        finishedOrder = finishedOrder,
        reveal = reveal,
        clickEnabled = phase == "select" && !batchTriggered,
        isLandscape = isLandscape,
        onCharacterClick = ::onCharacterClick,
        modifier = modifier.fillMaxSize()
    )
}
