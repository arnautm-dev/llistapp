package com.arnautmdev.llistapp.data.model

import com.google.firebase.Timestamp

enum class AnnouncementType(val value: String) {
    INFORMATIVE("informative"),
    UPDATE("update"),
    IMPORTANT("important");

    companion object {
        fun fromString(raw: String?): AnnouncementType {
            return entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: INFORMATIVE
        }
    }
}

data class Announcement(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: AnnouncementType = AnnouncementType.INFORMATIVE,
    val createdAt: Timestamp? = null,
    val published: Boolean = false
)
