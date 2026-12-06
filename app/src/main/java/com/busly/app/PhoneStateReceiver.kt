package com.busly.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telecom.TelecomManager
import android.telephony.TelephonyManager

/**
 * Watches phone calls.
 *  "reject" mode : call starts ringing -> BUSLY hangs up immediately -> sends your message.
 *  "after"  mode : ringing -> remember number, you answer or not, call ends -> send your message.
 */
class PhoneStateReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(c: Context, i: Intent) {
        when (i.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                val s = Store.active(c) ?: return
                val n = i.getStringExtra("incoming_number")
                if (s.optString("mode", "after") == "reject") {
                    CallFlow.reject(c)
                    if (n != null && Store.addContact(c, n, "Call (rejected)")) Replier.sms(c, n, s.getString("msg"))
                } else {
                    Store.put(c, "answered", "0")
                    if (n != null) Store.addPending(c, n, s.getString("msg"))
                }
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> Store.put(c, "answered", "1")
            TelephonyManager.EXTRA_STATE_IDLE -> CallFlow.finish(c)
        }
    }
}

object CallFlow {
    /** Hangs up the ringing call. Needs the "Phone" permission (ANSWER_PHONE_CALLS). Works for saved contacts too. */
    @Suppress("DEPRECATION", "MissingPermission")
    fun reject(c: Context) {
        try {
            if (c.checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED)
                c.getSystemService(TelecomManager::class.java).endCall()
        } catch (e: Exception) { }
    }

    fun finish(c: Context) {
        val pending = Store.takePending(c)
        if (pending.isEmpty()) return
        val answered = Store.get(c, "answered") == "1"
        for ((n, msg) in pending) {
            val logged = Store.addContact(c, n, if (answered) "Call (answered)" else "Missed call")
            if (logged && !answered) Replier.sms(c, n, msg)   // every unanswered call gets a reply
        }
    }
}
