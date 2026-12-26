package com.teguh.cardash.mode_phone

import android.app.Notification
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.teguh.cardash.core.model.NavPacket
import com.teguh.cardash.core.model.WaNotifPacket

class DashNotifListener : NotificationListenerService() {

    private var lastWaSignature: String = ""

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        val extras = sbn.notification?.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        when (pkg) {
            "com.whatsapp", "com.whatsapp.w4b" -> {
                if (title.contains("WhatsApp Web", true)) return
                val extracted = extractMessagingStyleMessages(extras)
                if (extracted.isNotEmpty()) {
                    // Emit only the latest distinct message(s) so each chat shows as its own card
                    val latest = extracted.last()
                    val sig = "${latest.sender}|${latest.message}|${latest.timestamp}"
                    if (sig != lastWaSignature) {
                        lastWaSignature = sig
                        BridgeBus.emitWa(latest)
                    }
                } else if (title.isNotBlank() && text.isNotBlank()) {
                    // Ignore summary lines like "3 pesan baru"
                    if (text.contains("pesan baru", ignoreCase = true) ||
                        text.contains("new messages", ignoreCase = true)
                    ) {
                        return
                    }
                    val sig = "$title|$text|${sbn.postTime}"
                    if (sig != lastWaSignature) {
                        lastWaSignature = sig
                        BridgeBus.emitWa(
                            WaNotifPacket(
                                sender = title,
                                message = text,
                                timestamp = sbn.postTime
                            )
                        )
                    }
                }
            }
            "com.google.android.apps.maps" -> {
                if (title.isNotBlank() || text.isNotBlank()) {
                    BridgeBus.emitNav(NavNotifParser.parse(title, text, subText))
                }
            }
        }
    }

    private fun extractMessagingStyleMessages(extras: Bundle): List<WaNotifPacket> {
        val parcels = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES, Bundle::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        } ?: return emptyList()

        val fallbackSender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val list = mutableListOf<WaNotifPacket>()
        for (item in parcels) {
            val bundle = item as? Bundle ?: continue
            val msgText = bundle.getCharSequence("text")?.toString().orEmpty()
            val msgSender = bundle.getCharSequence("sender")?.toString()?.takeIf { it.isNotBlank() }
                ?: fallbackSender
            val time = bundle.getLong("time", System.currentTimeMillis())
            if (msgSender.isNotBlank() && msgText.isNotBlank()) {
                list.add(WaNotifPacket(sender = msgSender, message = msgText, timestamp = time))
            }
        }
        return list
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn?.packageName == "com.google.android.apps.maps") {
            BridgeBus.emitNav(NavPacket(active = false))
        }
    }
}
