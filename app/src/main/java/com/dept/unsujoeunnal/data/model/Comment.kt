package com.dept.unsujoeunnal.data.model

data class Comment(
    val id: String,
    val anonymousUid: String,
    val content: String,
    val createdAtMillis: Long
)
