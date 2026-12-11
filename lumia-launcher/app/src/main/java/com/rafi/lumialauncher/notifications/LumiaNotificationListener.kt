package com.rafi.lumialauncher.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Event-driven notification counter for Live Tile badges.
 * Skips ongoing notifications (e.g., media playback progress bars) to avoid unnecessary Binder IPC.
 */
class LumiaNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        refreshCounts()
    }

    override fun onListenerDisconnected() {
        _badgeCounts.value = emptyMap()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn?.isOngoing == true) return
        refreshCounts()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn?.isOngoing == true) return
        refreshCounts()
    }

    private fun refreshCounts() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val counts = HashMap<String, Int>()
        for (sbn in active) {
            if (!sbn.isOngoing) {
                counts[sbn.packageName] = (counts[sbn.packageName] ?: 0) + 1
            }
        }
        if (_badgeCounts.value != counts) {
            _badgeCounts.value = counts
        }
    }

    companion object {
        private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()
    }
}
