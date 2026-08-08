package com.dept.unsujoeunnal.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.repository.GroupRepository

/**
 * 관리자 여부 판정.
 * - null: 판정 중(로딩)
 * - true/false: 판정 완료
 */
@Composable
fun rememberIsAdmin(groupCode: String): State<Boolean?> {
    val context = LocalContext.current
    val groupRepository = remember {
        GroupRepository(userPreferences = UserPreferences(context.applicationContext))
    }

    return produceState<Boolean?>(initialValue = null, groupCode) {
        if (groupCode.isBlank()) {
            value = false
            return@produceState
        }
        groupRepository.verifyAdmin(groupCode).collect { isAdmin ->
            value = isAdmin
        }
    }
}
