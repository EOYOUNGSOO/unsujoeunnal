package com.dept.unsujoeunnal.ui.screens.onboarding

enum class OnboardingMode {
    SELECT,
    CREATE,
    JOIN
}

data class OnboardingUiState(
    val mode: OnboardingMode = OnboardingMode.SELECT,
    val groupNameInput: String = "",
    val groupCodeInput: String = ""
) {
    val isCreateEnabled: Boolean
        get() = groupNameInput.trim().isNotEmpty()

    val isJoinEnabled: Boolean
        get() = groupCodeInput.matches(GROUP_CODE_PATTERN)

    companion object {
        private val GROUP_CODE_PATTERN = Regex("^[A-Za-z0-9]{6}$")
    }
}
