package com.busly.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/** Replies to EVERY normal text message while busy mode is active. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val s = Store.active(c) ?: return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(i) ?: return
        val from = parts.firstOrNull()?.originatingAddress ?: return
        // Skip bank/promo senders like "AX-HDFCBK": reply only to real phone numbers
        if (from.length < 10 || !from.trimStart('+').all { it.isDigit() }) return
        val body = parts.joinToString("") { it.messageBody ?: "" }
        val msg = s.getString("msg")
        if (body.contains(msg)) return                                  // another auto-reply: don't ping-pong
        if (Store.repliesTo(c, from) >= Store.MAX_REPLIES) return       // safety limit
        Store.addContact(c, from, "SMS", 0)                             // count every message
        Replier.sms(c, from, msg)
    }
}
