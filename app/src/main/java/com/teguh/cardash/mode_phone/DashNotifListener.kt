package com.teguh.cardash.mode_phone

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.teguh.cardash.core.model.NavPacket
import com.teguh.cardash.core.model.WaNotifPacket

class DashNotifListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        val extras = sbn.notification?.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        when (pkg) {
            "com.whatsapp", "com.whatsapp.w4b" -> {
                if (title.isNotBlank() && text.isNotBlank() && !title.contains("WhatsApp Web", true)) {
                    BridgeBus.emitWa(
                        WaNotifPacket(
                            sender = title,
                            message = text,
                            timestamp = sbn.postTime
                        )
                    )
                }
            }
            "com.google.android.apps.maps" -> {
                if (title.isNotBlank() || text.isNotBlank()) {
                    BridgeBus.emitNav(NavNotifParser.parse(title, text, subText))
                }
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn?.packageName == "com.google.android.apps.maps") {
            BridgeBus.emitNav(NavPacket(active = false))
        }
    }
}
