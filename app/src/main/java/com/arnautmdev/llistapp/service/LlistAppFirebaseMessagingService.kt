package com.arnautmdev.llistapp.service

import com.arnautmdev.llistapp.R
import com.arnautmdev.llistapp.util.NotificationHelper
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class LlistAppFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        val announcementId = data["announcementId"] ?: ""
        val type = data["type"] ?: "informative"

        val title = remoteMessage.notification?.title
            ?: data["title"]
            ?: getString(R.string.app_name)
        val body = remoteMessage.notification?.body
            ?: data["message"]
            ?: data["body"]
            ?: getString(R.string.announcements_notification_fallback)

        NotificationHelper.sendAnnouncementNotification(
            context = this,
            announcementId = announcementId,
            title = title,
            message = body,
            type = type
        )
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Token rotation is handled automatically by Firebase Messaging topic subscription.
    }
}
