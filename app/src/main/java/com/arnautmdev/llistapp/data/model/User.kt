package com.arnautmdev.llistapp.data.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class User(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null
)
