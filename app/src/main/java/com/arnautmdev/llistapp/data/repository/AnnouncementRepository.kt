package com.arnautmdev.llistapp.data.repository

import com.arnautmdev.llistapp.data.model.Announcement
import com.arnautmdev.llistapp.data.model.AnnouncementType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AnnouncementRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val announcementsCollection = firestore.collection(COLLECTION_ANNOUNCEMENTS)
    private val usersCollection = firestore.collection(COLLECTION_USERS)

    /**
     * Streams all published announcements sorted from newest to oldest.
     * Sorting is performed client-side to avoid requiring a manual composite index.
     */
    fun getPublishedAnnouncements(): Flow<Result<List<Announcement>>> = callbackFlow {
        val listener = announcementsCollection
            .whereEqualTo("published", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toAnnouncement() }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    ?: emptyList()
                trySend(Result.success(list))
            }

        awaitClose { listener.remove() }
    }

    /**
     * Streams the set of announcement IDs read by the given user.
     */
    fun getReadAnnouncementIds(uid: String): Flow<Set<String>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptySet())
            awaitClose { }
            return@callbackFlow
        }

        val listener = usersCollection
            .document(uid)
            .collection(SUBCOLLECTION_READ_ANNOUNCEMENTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptySet())
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.map { it.id }?.toSet() ?: emptySet()
                trySend(ids)
            }

        awaitClose { listener.remove() }
    }

    /**
     * Fetches a single published announcement directly from Firestore.
     */
    suspend fun getAnnouncementById(announcementId: String): Result<Announcement> {
        return try {
            val doc = announcementsCollection.document(announcementId).get().await()
            val announcement = doc.toAnnouncement()
            if (announcement != null && announcement.published) {
                Result.success(announcement)
            } else {
                Result.failure(NoSuchElementException("Comunicat no trobat"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Marks an announcement as read for the specified user only.
     */
    suspend fun markAsRead(uid: String, announcementId: String) {
        if (uid.isBlank() || announcementId.isBlank()) return
        try {
            val data = mapOf("readAt" to Timestamp.now())
            usersCollection
                .document(uid)
                .collection(SUBCOLLECTION_READ_ANNOUNCEMENTS)
                .document(announcementId)
                .set(data)
                .await()
        } catch (_: Exception) {
            // Silently ignore offline/network errors; Firestore will sync when possible.
        }
    }

    private fun DocumentSnapshot.toAnnouncement(): Announcement? {
        if (!exists()) return null
        val createdAtValue = when (val raw = get("createdAt")) {
            is Timestamp -> raw
            is Long -> Timestamp(java.util.Date(raw))
            is Double -> Timestamp(java.util.Date(raw.toLong()))
            else -> null
        }
        return Announcement(
            id = getString("id").takeUnless { it.isNullOrBlank() } ?: id,
            title = getString("title") ?: "",
            message = getString("message") ?: "",
            type = AnnouncementType.fromString(getString("type")),
            createdAt = createdAtValue,
            published = getBoolean("published") ?: false
        )
    }

    companion object {
        const val COLLECTION_ANNOUNCEMENTS = "announcements"
        const val COLLECTION_USERS = "users"
        const val SUBCOLLECTION_READ_ANNOUNCEMENTS = "readAnnouncements"
    }
}
