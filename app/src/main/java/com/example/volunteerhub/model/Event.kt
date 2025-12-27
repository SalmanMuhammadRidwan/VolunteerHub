package com.example.volunteerhub.model

import com.google.firebase.Timestamp

data class Event(
    val id: String = "",

    val title: String = "",
    val description: String = "",

    val capacity: Int = 0,
    val registered_count: Int = 0,

    val status: String = "published",
    val organizerId: String = "",

    val location: Location? = null,

    val date_start: Timestamp? = null,
    val created_at: Timestamp? = null,

    // 🔥 FIELD UI (TIDAK DISIMPAN KE FIRESTORE)
    @Transient
    var isJoined: Boolean = false,

    @Transient
    var participantStatus: String? = null,

    val posterUrl: String = "",
    val documentUrl: String = ""
)

