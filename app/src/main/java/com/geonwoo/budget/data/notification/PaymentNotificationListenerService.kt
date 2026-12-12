package com.geonwoo.budget.data.notification

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationStoreEntryPoint {
    fun pendingNotificationStore(): PendingNotificationStore
}

class PaymentNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val body = bigText.ifBlank { text }

        val appLabel = runCatching {
            val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(sbn.packageName)

        val id = "${sbn.packageName}_${sbn.postTime}_${body.hashCode()}"
        val parsed = NotificationParser.parse(
            id = id,
            packageName = sbn.packageName,
            appLabel = appLabel,
            title = title,
            text = body,
            receivedAt = sbn.postTime
        ) ?: return

        val store = EntryPointAccessors.fromApplication(
            applicationContext,
            NotificationStoreEntryPoint::class.java
        ).pendingNotificationStore()
        store.add(parsed)
    }
}
