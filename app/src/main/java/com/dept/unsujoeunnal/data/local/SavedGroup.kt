package com.dept.unsujoeunnal.data.local

/**
 * 이 기기에 참여/생성해 둔 부서방 한 건.
 * [adminToken]이 있으면 해당 부서방의 관리자 세션을 이 기기가 보유한다.
 */
data class SavedGroup(
    val groupCode: String,
    val groupName: String,
    val adminToken: String? = null
) {
    val isAdmin: Boolean get() = !adminToken.isNullOrBlank()
}
