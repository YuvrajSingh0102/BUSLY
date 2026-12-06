package com.busly.app

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Replies to EVERY WhatsApp message while busy mode is active (uses the notification's Reply button). */
class WhatsAppListener : NotificationListenerService() {
    private val seen = LinkedHashSet<String>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.whatsapp" || Store.get(this, "whatsapp") != "1") return
        val session = Store.active(this) ?: return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val e = n.extras
        if (e.getBoolean("android.isGroupConversation")) return
        val who = e.getCharSequence("android.title")?.toString() ?: return
        if (who == "WhatsApp") return
        val text = e.getCharSequence("android.text")?.toString() ?: ""
        val msg = session.getString("msg")

        if (n.category == Notification.CATEGORY_CALL) {
            if (session.optString("mode", "after") == "reject") {
                n.actions?.firstOrNull { it.title.toString().contains("decline", true) || it.title.toString().contains("reject", true) }
                    ?.actionIntent?.send()
            }
            Store.addContact(this, who, "WhatsApp call", 30_000)
            return
        }

        if (text.contains(msg)) return                                   // our own reply showing up again
        val action = n.actions?.firstOrNull { it.remoteInputs?.isNotEmpty() == true } ?: return
        val key = "$who|$text|${n.`when`}"
        if (!seen.add(key)) return                                       // same message reported twice
        if (seen.size > 50) seen.remove(seen.first())
        if (Store.repliesTo(this, who) >= Store.MAX_REPLIES) return      // safety limit

        Store.addContact(this, who, "WhatsApp", 0)                       // count every message
        val ri = action.remoteInputs[0]
        val intent = Intent()
        val b = Bundle().apply { putCharSequence(ri.resultKey, msg) }
        RemoteInput.addResultsToIntent(action.remoteInputs, intent, b)
        try { action.actionIntent.send(this, 0, intent) } catch (e: Exception) {}
    }
}
