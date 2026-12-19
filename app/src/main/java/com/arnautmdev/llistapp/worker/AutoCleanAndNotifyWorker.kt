package com.arnautmdev.llistapp.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.arnautmdev.llistapp.data.local.UserPreferencesRepository
import com.arnautmdev.llistapp.data.model.ListItem
import com.arnautmdev.llistapp.data.repository.ListRepository
import com.arnautmdev.llistapp.util.NotificationHelper
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class AutoCleanAndNotifyWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val listRepository = ListRepository()
            val preferencesRepository = UserPreferencesRepository(applicationContext)

            // 1. Clean expired items (> 1 hour in cart)
            listRepository.cleanExpiredCartItems()

            // 2. Check notifications preference and max 1 notification per day limit
            val notificationsEnabled = preferencesRepository.notificationsEnabledFlow.first()
            if (notificationsEnabled) {
                val lastNotificationTime = preferencesRepository.lastNotificationTimeFlow.first()
                val now = System.currentTimeMillis()

                if (!isSameDay(lastNotificationTime, now)) {
                    // Check if any list has > 10 pending items
                    val firestore = FirebaseFirestore.getInstance()
                    val listsSnapshot = firestore.collection("lists").get().await()

                    for (listDoc in listsSnapshot.documents) {
                        val listId = listDoc.id
                        val listName = listDoc.getString("name") ?: ""

                        val itemsSnapshot = firestore.collection("lists").document(listId)
                            .collection("items")
                            .whereEqualTo("status", ListItem.STATUS_PENDING)
                            .get().await()

                        val pendingCount = itemsSnapshot.size()
                        if (pendingCount > 10) {
                            NotificationHelper.sendPendingItemsNotification(
                                applicationContext,
                                listName,
                                pendingCount
                            )
                            preferencesRepository.updateLastNotificationTime(now)
                            break // Only send 1 notification per day
                        }
                    }
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun isSameDay(time1: Long, time2: Long): Boolean {
        if (time1 <= 0L) return false
        val cal1 = Calendar.getInstance().apply { timeInMillis = time1 }
        val cal2 = Calendar.getInstance().apply { timeInMillis = time2 }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }
}
