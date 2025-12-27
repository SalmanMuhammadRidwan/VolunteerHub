package com.example.volunteerhub.model

import com.google.firebase.Timestamp

data class Participant(
    val eventId: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    var status: String = "pending",
    val joinedAt: Timestamp? = null
)
