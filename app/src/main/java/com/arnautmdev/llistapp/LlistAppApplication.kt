package com.arnautmdev.llistapp

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.arnautmdev.llistapp.worker.AutoCleanAndNotifyWorker
import java.util.concurrent.TimeUnit

class LlistAppApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        scheduleBackgroundWorker()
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
}
