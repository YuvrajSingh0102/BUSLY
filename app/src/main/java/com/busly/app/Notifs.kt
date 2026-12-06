package com.busly.app

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

/** The "BUSLY is running" notification with a live countdown. */
object Notifs {
    private const val CH = "busly_running"
    private const val ID = 11

    @Suppress("DEPRECATION")
    fun update(c: Context) {
        try {
            val nm = c.getSystemService(NotificationManager::class.java)
            val cur = Store.current(c)
            if (cur == null) { nm.cancel(ID); return }
            if (Build.VERSION.SDK_INT >= 33 &&
                c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            nm.createNotificationChannel(NotificationChannel(CH, "BUSLY status", NotificationManager.IMPORTANCE_LOW))

            val now = System.currentTimeMillis()
            val start = cur.getLong("start"); val end = cur.getLong("end")
            val running = start <= now
            val reached = cur.getJSONArray("calls").length()
            val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val stop = PendingIntent.getBroadcast(c, 3, Intent(c, StopReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

            val b = Notification.Builder(c, CH).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open)
                .setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
            if (running) {
                b.setContentTitle("BUSLY is running 🔕")
                    .setContentText("Ends at ${hm(end)} • $reached ${if (reached == 1) "person" else "people"} reached")
                    .setWhen(end).setTimeoutAfter(end - now)
            } else {
                val mins = ((start - now + 59_999) / 60_000).toInt()
                b.setContentTitle("BUSLY will start in ${dur(mins)} ⏳")
                    .setContentText("Starts at ${hm(start)} • ${dur(((end - start) / 60_000).toInt())} session")
                    .setWhen(start).setTimeoutAfter(start - now)
            }
            b.addAction(0, if (running) "Stop" else "Cancel", stop)
            nm.notify(ID, b.build())
        } catch (e: Exception) { /* never crash because of a notification */ }
    }
}

/** Scheduled start time reached: switch the notification to "running". */
class SessionStartReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { Notifs.update(c) }
}

/** The Stop / Cancel button inside the notification. */
class StopReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { Store.stop(c) }
}

/** After a phone restart, bring back the schedule + notification. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { Store.reschedule(c) }
}

/** Fires when the study/meeting time is over. */
class SessionEndReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Notifs.update(c)
        val s = Store.sessions(c)
        if (s.length() == 0) return
        val last = s.getJSONObject(s.length() - 1)
        val n = last.getJSONArray("calls").length()
        val alarmOn = last.getBoolean("alarm")
        val nm = c.getSystemService(NotificationManager::class.java)
        val id = if (alarmOn) "busly_alarm" else "busly_quiet"
        val ch = NotificationChannel(id, if (alarmOn) "BUSLY Alarm" else "BUSLY Summary",
            if (alarmOn) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT)
        if (alarmOn) ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        nm.createNotificationChannel(ch)
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(7, Notification.Builder(c, id).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Your ${last.getString("reason")} time is over ✅")
            .setContentText(if (n == 0) "Nobody tried to reach you." else "$n person(s) tried to reach you. Tap to see.")
            .setContentIntent(open).setAutoCancel(true).build())
    }
}
