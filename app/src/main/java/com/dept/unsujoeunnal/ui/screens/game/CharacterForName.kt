package com.dept.unsujoeunnal.ui.screens.game

fun characterForName(name: String): String {
    val index = Math.floorMod(name.hashCode(), CHARACTER_PRESETS.size)
    return CHARACTER_PRESETS[index]
}
