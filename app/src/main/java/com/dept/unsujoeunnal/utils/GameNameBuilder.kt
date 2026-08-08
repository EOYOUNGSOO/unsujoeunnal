package com.dept.unsujoeunnal.utils

import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun buildGameName(
    groupName: String,
    tag: String?,
    date: LocalDate = LocalDate.now()
): String {
    val dateStr = date.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
    val tagPart = tag?.takeIf { it.isNotBlank() } ?: "게임"
    val dept = groupName.ifBlank { "그룹" }
    return "${dateStr}_${dept}_${tagPart}"
}

fun isValidGameName(gameName: String): Boolean = gameName.trim().isNotEmpty()
