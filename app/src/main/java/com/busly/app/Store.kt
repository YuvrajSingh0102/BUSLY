package com.busly.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager
import org.json.JSONArray
import org.json.JSONObject

/** Saves sessions (used by Analytics), the running session and pending call replies. */
object Store {
    private fun p(c: Context) = c.getSharedPreferences("busly", 0)
    fun get(c: Context, k: String, d: String = "") = p(c).getString(k, d) ?: d
    fun put(c: Context, k: String, v: String) = p(c).edit().putString(k, v).apply()

    fun sessions(c: Context) = JSONArray(get(c, "sessions", "[]"))
    private fun save(c: Context, s: JSONArray) = put(c, "sessions", s.toString())
    fun sessionList(c: Context): List<JSONObject> {
        val s = sessions(c); return (0 until s.length()).map { s.getJSONObject(it) }.reversed()
    }

    /** Running now OR scheduled for later. */
    fun current(c: Context): JSONObject? {
        val s = sessions(c)
        if (s.length() == 0) return null
        val last = s.getJSONObject(s.length() - 1)
        return if (last.getLong("end") > System.currentTimeMillis()) last else null
    }

    /** Only once the session time has really started. */
    fun active(c: Context): JSONObject? =
        current(c)?.takeIf { it.getLong("start") <= System.currentTimeMillis() }

    private fun pi(c: Context, code: Int, cls: Class<*>) = PendingIntent.getBroadcast(c, code,
        Intent(c, cls), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Never crashes: exact alarm if allowed, otherwise a normal alarm. */
    private fun setAlarm(c: Context, whenMs: Long, pi: PendingIntent) {
        val am = c.getSystemService(AlarmManager::class.java)
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        } catch (e: Exception) {
            try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi) } catch (e2: Exception) {}
        }
    }

    fun schedule(c: Context, start: Long, end: Long) {
        if (start > System.currentTimeMillis()) setAlarm(c, start, pi(c, 2, SessionStartReceiver::class.java))
        setAlarm(c, end, pi(c, 1, SessionEndReceiver::class.java))
    }

    /** mode = "after" (let it ring, reply after the call) or "reject" */
    fun start(c: Context, reason: String, msg: String, startMs: Long, minutes: Int,
              alarm: Boolean, mode: String, whatsapp: Boolean) {
        stop(c)
        val end = startMs + minutes * 60_000L
        val s = sessions(c)
        s.put(JSONObject().put("reason", reason).put("msg", msg).put("start", startMs).put("end", end)
            .put("alarm", alarm).put("mode", mode).put("whatsapp", whatsapp).put("calls", JSONArray()))
        save(c, s)
        schedule(c, startMs, end)
        Notifs.update(c)
    }

    fun stop(c: Context) {
        val s = sessions(c)
        if (s.length() > 0) {
            val last = s.getJSONObject(s.length() - 1)
            val now = System.currentTimeMillis()
            if (last.getLong("end") > now) {
                if (last.getLong("start") > now) s.remove(s.length() - 1) else last.put("end", now)
                save(c, s)
            }
        }
        try {
            val am = c.getSystemService(AlarmManager::class.java)
            am.cancel(pi(c, 1, SessionEndReceiver::class.java)); am.cancel(pi(c, 2, SessionStartReceiver::class.java))
        } catch (e: Exception) {}
        Notifs.update(c)
    }

    fun reschedule(c: Context) {
        val cur = current(c) ?: return
        schedule(c, cur.getLong("start"), cur.getLong("end")); Notifs.update(c)
    }

    /**
     * Logs one contact attempt (call / SMS / WhatsApp message).
     * Returns true when it is a NEW attempt (so BUSLY should reply), false only when it is the
     * same attempt repeated within windowMs (Android sometimes sends duplicate events).
     * windowMs = 0 means: always count it.
     */
    fun addContact(c: Context, who: String, via: String, windowMs: Long = 8_000): Boolean {
        val s = sessions(c)
        if (s.length() == 0) return false
        val calls = s.getJSONObject(s.length() - 1).getJSONArray("calls")
        val now = System.currentTimeMillis()
        if (windowMs > 0) for (i in 0 until calls.length()) {
            val o = calls.getJSONObject(i)
            if (o.getString("who") == who && now - o.getLong("time") < windowMs) return false
        }
        calls.put(JSONObject().put("who", who).put("via", via).put("time", now))
        save(c, s)
        Notifs.update(c)
        return true
    }

    /** Safety limit so two auto-reply bots can never chat with each other forever. */
    const val MAX_REPLIES = 25
    fun repliesTo(c: Context, who: String): Int {
        val s = sessions(c)
        if (s.length() == 0) return 0
        val calls = s.getJSONObject(s.length() - 1).getJSONArray("calls")
        var n = 0
        for (i in 0 until calls.length()) if (calls.getJSONObject(i).getString("who") == who) n++
        return n
    }

    // ---- calls waiting for "reply after the call ends" ----
    fun addPending(c: Context, n: String, msg: String) {
        val a = JSONArray(get(c, "pending", "[]"))
        for (i in 0 until a.length()) if (a.getJSONObject(i).getString("n") == n) return
        a.put(JSONObject().put("n", n).put("msg", msg)); put(c, "pending", a.toString())
    }
    fun takePending(c: Context): List<Pair<String, String>> {
        val a = JSONArray(get(c, "pending", "[]")); put(c, "pending", "[]")
        return (0 until a.length()).map { val o = a.getJSONObject(it); o.getString("n") to o.getString("msg") }
    }

    // ---- quick stats for Home ----
    fun stats(c: Context): Triple<Int, Long, Int> {
        val now = System.currentTimeMillis()
        var n = 0; var m = 0L; var calls = 0
        for (s in sessionList(c)) {
            if (s.getLong("start") > now) continue
            n++; m += (minOf(s.getLong("end"), now) - s.getLong("start")) / 60000
            calls += s.getJSONArray("calls").length()
        }
        return Triple(n, m, calls)
    }
}

object Replier {
    fun sms(c: Context, number: String, text: String): Boolean = try {
        val sm = if (Build.VERSION.SDK_INT >= 31) c.getSystemService(SmsManager::class.java)
                 else @Suppress("DEPRECATION") SmsManager.getDefault()
        sm.sendMultipartTextMessage(number, null, sm.divideMessage(text), null, null); true
    } catch (e: Exception) { false }
}
