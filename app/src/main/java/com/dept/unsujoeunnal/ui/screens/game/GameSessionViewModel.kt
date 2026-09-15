package com.dept.unsujoeunnal.ui.screens.game

import androidx.lifecycle.ViewModel
import com.dept.unsujoeunnal.data.model.AmountAssignTiming
import com.dept.unsujoeunnal.data.model.PrizeMode
import com.dept.unsujoeunnal.data.model.WinnerConfigPreset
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

    private val _activeConfigPresetId = MutableStateFlow<String?>(null)
    val activeConfigPresetId: StateFlow<String?> = _activeConfigPresetId.asStateFlow()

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

    /** 참가자 이름을 한국어 가나다순으로 정렬 */
    fun sortParticipantsByName() {
        val collator = java.text.Collator.getInstance(java.util.Locale.KOREAN)
        val sorted = _participantOrder.value.sortedWith(compareBy(collator) { it })
        setParticipantOrder(sorted)
    }

    /** 참가자 순서를 무작위로 섞음 */
    fun shuffleParticipants() {
        setParticipantOrder(_participantOrder.value.shuffled())
    }

    fun setWinnerCount(count: Int) {
        _winnerCount.value = clampCount(count)
        _activeConfigPresetId.value = null
    }

    fun setSelectedPresetAmount(amount: Int?) {
        _selectedPresetAmount.value = amount
    }

    fun setPrizeMode(mode: PrizeMode) {
        _prizeMode.value = mode
        _activeConfigPresetId.value = null
    }

    fun setAmountAssignTiming(timing: AmountAssignTiming) {
        _amountAssignTiming.value = timing
        if (timing == AmountAssignTiming.AFTER_WINNERS) {
            _selectedPresetAmount.value = null
        }
        _activeConfigPresetId.value = null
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
        _activeConfigPresetId.value = null
    }

    fun onGameNameManuallyChanged(value: String) {
        _gameName.value = value
        _isGameNameManuallyEdited.value = true
    }

    /** 저장된 당첨설정 프리셋을 현재 게임에 적용 (금액은 포함하지 않음) */
    fun applyWinnerConfigPreset(preset: WinnerConfigPreset) {
        _winnerCount.value = clampCount(preset.winnerCount)
        _amountAssignTiming.value = preset.amountAssignTiming
        if (preset.amountAssignTiming == AmountAssignTiming.AFTER_WINNERS) {
            _selectedPresetAmount.value = null
        }
        _prizeMode.value = preset.prizeMode
        val label = preset.tagLabel.orEmpty()
        _selectedTagId.value = preset.tagId
        _selectedTag.value = label.ifBlank { null }
        if (!_isGameNameManuallyEdited.value) {
            _gameName.value = buildGameName(_groupName.value, _selectedTag.value)
        }
        _activeConfigPresetId.value = preset.id
    }

    fun setLadderResult(result: LadderResult) {
        _ladderResult.value = result
    }

    fun canStartLadder(): Boolean = startBlockReason() == null

    /** null이면 시작 가능. 값이 있으면 비활성 사유(UI 안내). */
    fun startBlockReason(): String? {
        val participants = _selectedParticipants.value.size
        if (participants < 2) return "참여자는 2명 이상이어야 합니다"
        val winners = _winnerCount.value
        if (winners !in 1 until participants) {
            return "당첨 인원은 1명 이상, 참여자보다 적어야 합니다"
        }
        when (_amountAssignTiming.value) {
            AmountAssignTiming.BEFORE_WINNERS -> {
                val amount = _selectedPresetAmount.value
                if (amount == null || amount <= 0) {
                    return "결정 전 모드에서는 금액을 선택하거나 입력하세요"
                }
            }
            AmountAssignTiming.AFTER_WINNERS -> Unit
        }
        if (_gameName.value.trim().isEmpty()) {
            return "게임명을 입력해주세요"
        }
        return null
    }

    /** 참여자 수 변경 시 당첨 인원만 보정 (프리셋 선택 상태는 유지) */
    fun clampWinnerCountToParticipants() {
        _winnerCount.value = clampCount(_winnerCount.value)
    }

    /** 그룹명·태그가 비어 있어도 기본 게임명을 채운다 */
    fun ensureDefaultGameName() {
        if (_gameName.value.isBlank() && !_isGameNameManuallyEdited.value) {
            _gameName.value = buildGameName(_groupName.value, _selectedTag.value)
        }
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
