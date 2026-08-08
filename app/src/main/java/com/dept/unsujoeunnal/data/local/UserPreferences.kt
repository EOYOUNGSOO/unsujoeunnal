package com.dept.unsujoeunnal.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.userDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences"
)

class UserPreferences(private val context: Context) {

    val myGroupCode: Flow<String?> = context.userDataStore.data.map { prefs ->
        prefs[KEY_GROUP_CODE]
    }

    val myGroupName: Flow<String?> = context.userDataStore.data.map { prefs ->
        prefs[KEY_GROUP_NAME]
    }

    val myAdminToken: Flow<String?> = context.userDataStore.data.map { prefs ->
        prefs[KEY_ADMIN_TOKEN]
    }

    val myIsAdmin: Flow<Boolean> = context.userDataStore.data.map { prefs ->
        prefs[KEY_IS_ADMIN] ?: false
    }

    val soundEnabled: Flow<Boolean> = context.userDataStore.data.map { prefs ->
        prefs[KEY_SOUND_ENABLED] ?: true
    }

    /** 이 기기에 저장된 부서방 목록 (생성·참여 이력). 레거시 단일 세션도 포함해 방출. */
    val savedGroups: Flow<List<SavedGroup>> = context.userDataStore.data.map { prefs ->
        parseSavedGroups(prefs).ifEmpty {
            legacySingleGroup(prefs)?.let { listOf(it) }.orEmpty()
        }
    }

    /** 관리자 그룹 생성 후 세션 저장 — 목록에 upsert 후 활성으로 지정 */
    suspend fun saveAdminSession(groupCode: String, adminToken: String, groupName: String) {
        context.userDataStore.edit { prefs ->
            val list = mutableSavedGroups(prefs)
            upsertSavedGroup(
                list = list,
                groupCode = groupCode,
                groupName = groupName,
                adminToken = adminToken
            )
            writeSavedGroups(prefs, list)
            applyActiveSession(
                prefs = prefs,
                groupCode = groupCode,
                groupName = groupName,
                adminToken = adminToken
            )
        }
    }

    /**
     * 일반 부서원 참여.
     * 같은 코드가 이미 관리자로 저장돼 있으면 adminToken은 유지한다.
     */
    suspend fun saveMemberSession(groupCode: String, groupName: String = "") {
        context.userDataStore.edit { prefs ->
            val list = mutableSavedGroups(prefs)
            val existing = list.find { it.groupCode.equals(groupCode, ignoreCase = true) }
            val name = groupName.ifBlank { existing?.groupName.orEmpty() }
            val preservedToken = existing?.adminToken
            upsertSavedGroup(
                list = list,
                groupCode = groupCode,
                groupName = name,
                adminToken = preservedToken
            )
            writeSavedGroups(prefs, list)
            applyActiveSession(
                prefs = prefs,
                groupCode = groupCode,
                groupName = name,
                adminToken = preservedToken
            )
        }
    }

    /** 저장된 부서방 중 하나를 활성 세션으로 전환 */
    suspend fun switchToGroup(groupCode: String): Boolean {
        var switched = false
        context.userDataStore.edit { prefs ->
            val list = mutableSavedGroups(prefs).ifEmpty {
                legacySingleGroup(prefs)?.let { mutableListOf(it) } ?: mutableListOf()
            }
            val target = list.find { it.groupCode.equals(groupCode, ignoreCase = true) }
                ?: return@edit
            writeSavedGroups(prefs, list)
            applyActiveSession(
                prefs = prefs,
                groupCode = target.groupCode,
                groupName = target.groupName,
                adminToken = target.adminToken
            )
            switched = true
        }
        return switched
    }

    suspend fun setGroupName(groupName: String) {
        context.userDataStore.edit { prefs ->
            prefs[KEY_GROUP_NAME] = groupName
            val code = prefs[KEY_GROUP_CODE] ?: return@edit
            val list = mutableSavedGroups(prefs)
            val idx = list.indexOfFirst { it.groupCode.equals(code, ignoreCase = true) }
            if (idx >= 0) {
                list[idx] = list[idx].copy(groupName = groupName)
                writeSavedGroups(prefs, list)
            }
        }
    }

    /** 관리자 토큰 불일치 시 로컬 권한 해제 (활성 그룹 + 목록 항목) */
    suspend fun clearAdminToken() {
        context.userDataStore.edit { prefs ->
            prefs.remove(KEY_ADMIN_TOKEN)
            prefs[KEY_IS_ADMIN] = false
            val code = prefs[KEY_GROUP_CODE] ?: return@edit
            val list = mutableSavedGroups(prefs)
            val idx = list.indexOfFirst { it.groupCode.equals(code, ignoreCase = true) }
            if (idx >= 0) {
                list[idx] = list[idx].copy(adminToken = null)
                writeSavedGroups(prefs, list)
            }
        }
    }

    /** 이관 승계로 관리자 권한 획득 */
    suspend fun promoteToAdmin(adminToken: String) {
        context.userDataStore.edit { prefs ->
            prefs[KEY_ADMIN_TOKEN] = adminToken
            prefs[KEY_IS_ADMIN] = true
            val code = prefs[KEY_GROUP_CODE] ?: return@edit
            val name = prefs[KEY_GROUP_NAME].orEmpty()
            val list = mutableSavedGroups(prefs)
            upsertSavedGroup(
                list = list,
                groupCode = code,
                groupName = name,
                adminToken = adminToken
            )
            writeSavedGroups(prefs, list)
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.userDataStore.edit { prefs ->
            prefs[KEY_SOUND_ENABLED] = enabled
        }
    }

    private fun mutableSavedGroups(prefs: Preferences): MutableList<SavedGroup> {
        val parsed = parseSavedGroups(prefs)
        if (parsed.isNotEmpty()) return parsed.toMutableList()
        return legacySingleGroup(prefs)?.let { mutableListOf(it) } ?: mutableListOf()
    }

    private fun parseSavedGroups(prefs: Preferences): List<SavedGroup> {
        val raw = prefs[KEY_SAVED_GROUPS].orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val code = obj.optString("groupCode").trim()
                    if (code.isBlank()) continue
                    add(
                        SavedGroup(
                            groupCode = code.uppercase(),
                            groupName = obj.optString("groupName"),
                            adminToken = obj.optString("adminToken").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun legacySingleGroup(prefs: Preferences): SavedGroup? {
        val code = prefs[KEY_GROUP_CODE]?.trim()?.uppercase().orEmpty()
        if (code.isBlank()) return null
        return SavedGroup(
            groupCode = code,
            groupName = prefs[KEY_GROUP_NAME].orEmpty(),
            adminToken = prefs[KEY_ADMIN_TOKEN]
        )
    }

    private fun writeSavedGroups(prefs: MutablePreferences, list: List<SavedGroup>) {
        val array = JSONArray()
        list.forEach { group ->
            array.put(
                JSONObject().apply {
                    put("groupCode", group.groupCode.uppercase())
                    put("groupName", group.groupName)
                    if (!group.adminToken.isNullOrBlank()) {
                        put("adminToken", group.adminToken)
                    }
                }
            )
        }
        prefs[KEY_SAVED_GROUPS] = array.toString()
    }

    private fun upsertSavedGroup(
        list: MutableList<SavedGroup>,
        groupCode: String,
        groupName: String,
        adminToken: String?
    ) {
        val normalized = groupCode.trim().uppercase()
        val entry = SavedGroup(
            groupCode = normalized,
            groupName = groupName,
            adminToken = adminToken?.takeIf { it.isNotBlank() }
        )
        val idx = list.indexOfFirst { it.groupCode.equals(normalized, ignoreCase = true) }
        if (idx >= 0) {
            list[idx] = entry
        } else {
            list.add(entry)
        }
    }

    private fun applyActiveSession(
        prefs: MutablePreferences,
        groupCode: String,
        groupName: String,
        adminToken: String?
    ) {
        prefs[KEY_GROUP_CODE] = groupCode.trim().uppercase()
        if (groupName.isNotBlank()) {
            prefs[KEY_GROUP_NAME] = groupName
        }
        val token = adminToken?.takeIf { it.isNotBlank() }
        if (token != null) {
            prefs[KEY_ADMIN_TOKEN] = token
            prefs[KEY_IS_ADMIN] = true
        } else {
            prefs.remove(KEY_ADMIN_TOKEN)
            prefs[KEY_IS_ADMIN] = false
        }
    }

    companion object {
        private val KEY_GROUP_CODE = stringPreferencesKey("myGroupCode")
        private val KEY_GROUP_NAME = stringPreferencesKey("myGroupName")
        private val KEY_ADMIN_TOKEN = stringPreferencesKey("myAdminToken")
        private val KEY_IS_ADMIN = booleanPreferencesKey("myIsAdmin")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("soundEnabled")
        private val KEY_SAVED_GROUPS = stringPreferencesKey("savedGroups")
    }
}
