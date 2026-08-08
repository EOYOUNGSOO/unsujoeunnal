package com.dept.unsujoeunnal.ui.screens.game

import androidx.lifecycle.ViewModel
import com.dept.unsujoeunnal.data.model.AmountAssignTiming
import com.dept.unsujoeunnal.data.model.PrizeMode
import com.dept.unsujoeunnal.game.LadderResult
import com.dept.unsujoeunnal.utils.buildGameName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 게임 진행 전체 플로우 공유 ViewModel.
 */
class GameSessionViewModel : ViewModel() {
    private val _selectedParticipants = MutableStateFlow<Set<String>>(emptySet())
    val selectedParticipants: StateFlow<Set<String>> = _selectedParticipants.asStateFlow()

    private val _participantOrder = MutableStateFlow<List<String>>(emptyList())
    val participantOrder: StateFlow<List<String>> = _participantOrder.asStateFlow()

    private val _characterMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val characterMap: StateFlow<Map<String, String>> = _characterMap.asStateFlow()

    private val _winnerCount = MutableStateFlow(1)
    val winnerCount: StateFlow<Int> = _winnerCount.asStateFlow()

    private val _selectedPresetAmount = MutableStateFlow<Int?>(null)
    val selectedPresetAmount: StateFlow<Int?> = _selectedPresetAmount.asStateFlow()

    private val _prizeMode = MutableStateFlow(PrizeMode.TOTAL_SPLIT)
    val prizeMode: StateFlow<PrizeMode> = _prizeMode.asStateFlow()

    private val _amountAssignTiming = MutableStateFlow(AmountAssignTiming.BEFORE_WINNERS)
    val amountAssignTiming: StateFlow<AmountAssignTiming> = _amountAssignTiming.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val _selectedTagId = MutableStateFlow<String?>(null)
    val selectedTagId: StateFlow<String?> = _selectedTagId.asStateFlow()

    private val _gameName = MutableStateFlow("")
    val gameName: StateFlow<String> = _gameName.asStateFlow()

    private val _isGameNameManuallyEdited = MutableStateFlow(false)
    val isGameNameManuallyEdited: StateFlow<Boolean> = _isGameNameManuallyEdited.asStateFlow()

    private val _groupName = MutableStateFlow("")
    val groupName: StateFlow<String> = _groupName.asStateFlow()

    private val _ladderResult = MutableStateFlow<LadderResult?>(null)
    val ladderResult: StateFlow<LadderResult?> = _ladderResult.asStateFlow()

    fun toggleParticipant(name: String) {
        _selectedParticipants.update { current ->
            if (name in current) current - name else current + name
        }
        syncOrderAndCharacters()
        clampWinnerCount()
    }

    fun setCharacter(name: String, emoji: String) {
        _characterMap.update { it + (name to emoji) }
    }

    fun ensureCharactersAssigned() {
        val order = _participantOrder.value.ifEmpty { _selectedParticipants.value.toList() }
        if (_participantOrder.value.isEmpty()) {
            _participantOrder.value = order
        }
        val current = _characterMap.value.toMutableMap()
        order.forEachIndexed { index, name ->
            if (name !in current) {
                current[name] = CHARACTER_PRESETS[index % CHARACTER_PRESETS.size]
            }
        }
        current.keys.filter { it !in order }.forEach { current.remove(it) }
        _characterMap.value = current
    }

    fun moveParticipant(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        val list = _participantOrder.value.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        _participantOrder.value = list
    }

    fun setParticipantOrder(order: List<String>) {
        val selected = _selectedParticipants.value
        val normalized = order.filter { it in selected }.distinct()
        val missing = selected.filter { it !in normalized }
        _participantOrder.value = normalized + missing
    }

    fun setWinnerCount(count: Int) {
        _winnerCount.value = clampCount(count)
    }

    fun setSelectedPresetAmount(amount: Int?) {
        _selectedPresetAmount.value = amount
    }

    fun setPrizeMode(mode: PrizeMode) {
        _prizeMode.value = mode
    }

    fun setAmountAssignTiming(timing: AmountAssignTiming) {
        _amountAssignTiming.value = timing
        if (timing == AmountAssignTiming.AFTER_WINNERS) {
            _selectedPresetAmount.value = null
        }
    }

    fun setGroupName(name: String) {
        _groupName.value = name
        if (!_isGameNameManuallyEdited.value) {
            _gameName.value = buildGameName(name, _selectedTag.value)
        }
    }

    fun onTagChanged(tagId: String?, tagLabel: String) {
        _selectedTagId.value = tagId
        _selectedTag.value = tagLabel
        if (!_isGameNameManuallyEdited.value) {
            _gameName.value = buildGameName(_groupName.value, tagLabel)
        }
    }

    fun onGameNameManuallyChanged(value: String) {
        _gameName.value = value
        _isGameNameManuallyEdited.value = true
    }

    fun setLadderResult(result: LadderResult) {
        _ladderResult.value = result
    }

    fun canStartLadder(): Boolean {
        val participants = _selectedParticipants.value.size
        val winners = _winnerCount.value
        val amount = _selectedPresetAmount.value
        val amountOk = when (_amountAssignTiming.value) {
            AmountAssignTiming.BEFORE_WINNERS -> amount != null && amount > 0
            AmountAssignTiming.AFTER_WINNERS -> true
        }
        return amountOk &&
            _gameName.value.trim().isNotEmpty() &&
            winners in 1 until participants
    }

    private fun syncOrderAndCharacters() {
        val selected = _selectedParticipants.value
        val previous = _participantOrder.value
        val kept = previous.filter { it in selected }
        val added = selected.filter { it !in kept }
        val order = kept + added
        _participantOrder.value = order
        ensureCharactersAssigned()
    }

    private fun clampWinnerCount() {
        _winnerCount.value = clampCount(_winnerCount.value)
    }

    private fun clampCount(count: Int): Int {
        val max = (_selectedParticipants.value.size - 1).coerceAtLeast(1)
        return count.coerceIn(1, max)
    }
}
