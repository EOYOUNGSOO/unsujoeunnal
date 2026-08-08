package com.dept.unsujoeunnal.data.model

import com.google.firebase.Timestamp

data class Group(
    val groupName: String = "",
    val adminToken: String = "",
    val createdAt: Timestamp? = null
)
