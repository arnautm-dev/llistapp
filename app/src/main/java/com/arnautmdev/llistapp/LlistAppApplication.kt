package com.arnautmdev.llistapp

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.arnautmdev.llistapp.util.NotificationHelper
import com.arnautmdev.llistapp.worker.AutoCleanAndNotifyWorker
import com.google.firebase.messaging.FirebaseMessaging
import java.util.concurrent.TimeUnit

class LlistAppApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
        subscribeToAnnouncementsTopic()
        scheduleBackgroundWorker()
    }

    private fun subscribeToAnnouncementsTopic() {
        FirebaseMessaging.getInstance()
            .subscribeToTopic(TOPIC_ALL_USERS)
            .addOnCompleteListener { /* Handled silently; FCM retries automatically */ }
    }

    private fun scheduleBackgroundWorker() {
        val workRequest = PeriodicWorkRequestBuilder<AutoCleanAndNotifyWorker>(
            1, TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "AutoCleanAndNotifyWork",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    companion object {
        const val TOPIC_ALL_USERS = "all_users"
    }
}
