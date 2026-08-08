package com.dept.unsujoeunnal.ui.screens.member

import com.dept.unsujoeunnal.data.repository.MemberRepository

data class MemberManageUiState(
    val members: List<String> = emptyList(),
    val isDialogOpen: Boolean = false,
    val editingTarget: String? = null, // null=추가모드, 값 있으면 수정모드
    val nameInput: String = "",
    val dialogError: String? = null,
    val isSaving: Boolean = false,
    val deleteTarget: String? = null,
    val showLimitDialog: Boolean = false
) {
    val memberCount: Int get() = members.size
    val isAtLimit: Boolean get() = memberCount >= MemberRepository.MAX_MEMBERS
    val canAddMember: Boolean get() = memberCount < MemberRepository.MAX_MEMBERS
}
