package com.bato.loho.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LiveNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long
)

object NotificationRepository {
    private val initialNotifications: List<LiveNotification> = emptyList()
    private val _notifications = MutableStateFlow(initialNotifications)
    val notifications = _notifications.asStateFlow()

    private val initialBadges: Map<String, Int> = emptyMap()
    private val _badgeCounts = MutableStateFlow(initialBadges)
    val badgeCounts = _badgeCounts.asStateFlow()

    fun update(sbns: Array<StatusBarNotification>?) {
        val list = sbns?.mapNotNull { sbn ->
            val extras = sbn.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return@mapNotNull null
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
            LiveNotification(
                key = sbn.key,
                packageName = sbn.packageName,
                title = title,
                text = text,
                postTime = sbn.postTime
            )
        }?.sortedByDescending { it.postTime } ?: emptyList()

        _notifications.value = list
        _badgeCounts.value = list.groupingBy { it.packageName }.eachCount()
    }
}

class LohoNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationRepository.update(activeNotifications)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        NotificationRepository.update(activeNotifications)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        NotificationRepository.update(activeNotifications)
    }
}
