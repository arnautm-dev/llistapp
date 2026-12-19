package com.arnautmdev.llistapp.data.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class ListItem(
    val id: String = "",
    val listId: String = "",
    val name: String = "",
    val quantity: Int = 1,
    val status: String = STATUS_PENDING,
    val createdBy: String = "",
    @ServerTimestamp
    val createdAt: Date? = null,
    val addedToCartAt: Date? = null
) {
    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_IN_CART = "in_cart"
    }

    val isInCart: Boolean get() = status == STATUS_IN_CART
}
