package com.arnautmdev.llistapp.data.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class ShoppingList(
    val id: String = "",
    val name: String = "",
    val color: String = "teal",
    val createdBy: String = "",
    @ServerTimestamp
    val createdAt: Date? = null,
    // Helper client fields (computed)
    val pendingCount: Int = 0,
    val inCartCount: Int = 0
)
