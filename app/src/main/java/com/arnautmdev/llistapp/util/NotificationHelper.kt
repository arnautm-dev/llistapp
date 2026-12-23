package com.arnautmdev.llistapp.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.arnautmdev.llistapp.MainActivity
import com.arnautmdev.llistapp.R

object NotificationHelper {

    private const val CHANNEL_ID = "llistapp_channel_id"
    const val ANNOUNCEMENTS_CHANNEL_ID = "llistapp_announcements_channel_id"
    const val EXTRA_ANNOUNCEMENT_ID = "announcementId"
    const val EXTRA_ANNOUNCEMENT_TYPE = "type"
    private const val NOTIFICATION_ID = 1001

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val itemsChannel = NotificationChannel(
                CHANNEL_ID,
                "LlistApp Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notificacions de llistes de la compra pendents"
            }
            notificationManager.createNotificationChannel(itemsChannel)

            val announcementsChannel = NotificationChannel(
                ANNOUNCEMENTS_CHANNEL_ID,
                "Comunicats de LlistApp",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos i comunicats oficials de LlistApp"
            }
            notificationManager.createNotificationChannel(announcementsChannel)
        }
    }

    fun sendPendingItemsNotification(context: Context, listName: String, pendingCount: Int) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = context.getString(R.string.app_name)
        val contentText = if (pendingCount == 1) {
            context.getString(R.string.pending_items_one) + " a «$listName»."
        } else {
            context.getString(R.string.pending_items_fmt, pendingCount) + " a «$listName»."
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        notifySafely(context, NOTIFICATION_ID, builder.build())
    }

    fun sendAnnouncementNotification(
        context: Context,
        announcementId: String,
        title: String,
        message: String,
        type: String
    ) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ANNOUNCEMENT_ID, announcementId)
            putExtra(EXTRA_ANNOUNCEMENT_TYPE, type)
        }

        val requestCode = if (announcementId.isNotBlank()) announcementId.hashCode() else 2001
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val priority = if (type.equals("important", ignoreCase = true)) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(context, ANNOUNCEMENTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val notificationId = if (announcementId.isNotBlank()) announcementId.hashCode() else 2001
        notifySafely(context, notificationId, builder.build())
    }

    private fun notifySafely(
        context: Context,
        notificationId: Int,
        notification: android.app.Notification
    ) {
        try {
            val notificationManager = NotificationManagerCompat.from(context)
            if (!notificationManager.areNotificationsEnabled()) return
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                notificationManager.notify(notificationId, notification)
            }
        } catch (_: Exception) {
        }
    }
}
