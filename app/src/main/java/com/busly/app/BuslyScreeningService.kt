package com.busly.app

import android.telecom.Call
import android.telecom.CallScreeningService

/** Only used in "Reject right away" mode. */
class BuslyScreeningService : CallScreeningService() {
    override fun onScreenCall(d: Call.Details) {
        val s = Store.active(this)
        if (s == null || d.callDirection != Call.Details.DIRECTION_INCOMING || s.optString("mode", "after") != "reject") {
            respondToCall(d, CallResponse.Builder().build()); return
        }
        respondToCall(d, CallResponse.Builder()
            .setDisallowCall(true).setRejectCall(true).setSkipNotification(true).build())
        val number = d.handle?.schemeSpecificPart ?: return
        if (Store.addContact(this, number, "Call (rejected)")) Replier.sms(this, number, s.getString("msg"))
    }
}
