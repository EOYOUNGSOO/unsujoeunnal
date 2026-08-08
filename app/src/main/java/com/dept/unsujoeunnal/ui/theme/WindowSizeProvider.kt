package com.dept.unsujoeunnal.ui.theme

import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.compositionLocalOf

val LocalWindowSizeClass = compositionLocalOf<WindowSizeClass> {
    error("WindowSizeClass가 제공되지 않았습니다")
}

enum class DeviceLayoutType {
    COMPACT,
    MEDIUM,
    EXPANDED
}

fun WindowSizeClass.toDeviceLayoutType(): DeviceLayoutType = when (widthSizeClass) {
    WindowWidthSizeClass.Compact -> DeviceLayoutType.COMPACT
    WindowWidthSizeClass.Medium -> DeviceLayoutType.MEDIUM
    else -> DeviceLayoutType.EXPANDED
}
