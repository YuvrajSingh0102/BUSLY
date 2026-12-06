package com.busly.app

import android.Manifest
import android.app.TimePickerDialog
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

// ---------- helpers ----------
fun hm(t: Long): String = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(t))
fun dt(t: Long): String = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(t))
fun dur(m: Int): String = when {
    m < 60 -> "$m min"
    m % 60 == 0 -> "${m / 60} hour" + if (m / 60 > 1) "s" else ""
    else -> "${m / 60}h ${m % 60}m"
}
fun clock(ms: Long): String {
    val s = ms / 1000; val h = s / 3600; val m = (s % 3600) / 60; val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

val reasonList = listOf(
    Triple("📚", "Studying", "Deep focus, zero interruptions"),
    Triple("💼", "In a meeting", "Stay professional"),
    Triple("🔕", "Working", "Please don't disturb me"),
    Triple("✨", "Other", "Something else"))
fun reasonEmoji(r: String) = reasonList.firstOrNull { it.second == r }?.first ?: "✨"

fun presets(reason: String): List<String> = when {
    reason.contains("Study") -> listOf(
        "I am studying right now. Please call me later, I will call you back once I finish.",
        "Busy with study. I will get back to you soon, thank you!",
        "Focus time. I will reply as soon as my session ends.")
    reason.contains("meeting") -> listOf(
        "I am in a meeting right now. I will call you back as soon as I am free.",
        "In a meeting. Please text me if it is urgent.",
        "Cannot talk now, will call you back shortly.")
    else -> listOf(
        "I am busy at the moment. I will get back to you shortly.",
        "Working right now, please call me later.",
        "Not available right now. I will reply soon.")
}

fun smsOk(c: Context) = listOf(Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS,
    Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG,
    Manifest.permission.ANSWER_PHONE_CALLS)
    .all { c.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

fun roleOk(c: Context): Boolean {
    val rm = c.getSystemService(RoleManager::class.java)
    return rm != null && rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
}

// ---------- splash ----------
@Composable fun Splash() = Screen(scroll = false) {
    Spacer(Modifier.weight(1f))
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Logo(150.dp); Gap(20)
        Text("BUSLY", color = Blue, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 42.sp)
        Gap(6); P("Stay focused. We will handle the calls.")
    }
    Spacer(Modifier.weight(1f))
}

// ---------- onboarding ----------
@Composable fun ReasonScreen(onNext: () -> Unit) {
    val c = LocalContext.current
    Screen {
        Logo(64.dp); Gap(18)
        H1("Welcome to BUSLY 👋"); Gap(6)
        P("Why will you use BUSLY? We will suggest the best message for you."); Gap(22)
        reasonList.forEach { (e, t, s) ->
            OptionCard(e, t, s) { Store.put(c, "reason", t); onNext() }
            Gap(12)
        }
    }
}

@Composable fun PermCard(emoji: String, title: String, sub: String, done: Boolean, onClick: () -> Unit) {
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 30.sp); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(sub, color = Soft, fontSize = 13.sp)
            }
            if (done) Text("✅", fontSize = 26.sp)
            else Button(onClick, shape = RoundedCornerShape(20.dp)) { Text("Allow") }
        }
    }
}

@Composable fun PermScreen(onNext: () -> Unit) {
    val c = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    val perms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }
    val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { tick++ }
    val sms = remember(tick) { smsOk(c) }
    val rl = remember(tick) { roleOk(c) }

    Screen {
        Logo(64.dp); Gap(18)
        H1("Allow a few things 🔐"); Gap(6)
        P("BUSLY needs these to see who calls and send your message."); Gap(22)
        PermCard("💬", "Calls, messages & notifications", "Needed to reply, reject calls and show the timer", sms) {
            val l = buildList {
                add(Manifest.permission.SEND_SMS); add(Manifest.permission.RECEIVE_SMS)
                add(Manifest.permission.READ_PHONE_STATE); add(Manifest.permission.READ_CALL_LOG)
                add(Manifest.permission.ANSWER_PHONE_CALLS)
                if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
            }
            perms.launch(l.toTypedArray())
        }
        Gap(12)
        P("iQOO tips: if a popup does not appear, open Settings > Apps > BUSLY > Permissions and allow SMS, Phone and Call logs. Also allow Notifications.", size = 13)
        Gap(22)
        BigButton("Continue", onClick = onNext)
    }
}

@Composable fun WhatsAppScreen(onNext: () -> Unit) {
    val c = LocalContext.current
    Screen {
        Logo(64.dp); Gap(18)
        H1("Use BUSLY on WhatsApp too? 💬"); Gap(6)
        P("When you are busy, WhatsApp messages get your auto-reply (best effort)."); Gap(22)
        OptionCard("✅", "Yes, include WhatsApp", "You will turn on BUSLY in the next system screen") {
            Store.put(c, "whatsapp", "1")
            try { c.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } catch (e: Exception) {}
            onNext()
        }
        Gap(12)
        OptionCard("📱", "No, only calls & SMS", "Keep it simple") { Store.put(c, "whatsapp", "0"); onNext() }
    }
}

// ---------- setup wizard: message -> calls -> duration -> start time ----------
@Composable fun SetupScreen(onDone: () -> Unit) {
    val c = LocalContext.current
    val reason = Store.get(c, "reason", "Studying")
    val wa = Store.get(c, "whatsapp") == "1"
    var step by remember { mutableStateOf(0) }
    var msg by remember { mutableStateOf(presets(reason)[0]) }
    var mode by remember { mutableStateOf("after") }
    var minutes by remember { mutableStateOf(60) }
    var startNow by remember { mutableStateOf(true) }
    val cal = remember { Calendar.getInstance() }
    var ch by remember { mutableStateOf(cal.get(Calendar.HOUR_OF_DAY)) }
    var cm by remember { mutableStateOf(cal.get(Calendar.MINUTE)) }
    var alarm by remember { mutableStateOf(false) }
    BackHandler(enabled = step > 0) { step-- }

    fun startMs(): Long {
        if (startNow) return System.currentTimeMillis()
        val t = Calendar.getInstance()
        t.set(Calendar.HOUR_OF_DAY, ch); t.set(Calendar.MINUTE, cm); t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0)
        if (t.timeInMillis < System.currentTimeMillis()) t.add(Calendar.DAY_OF_YEAR, 1)
        return t.timeInMillis
    }

    Screen {
        Dots(step, 4); Gap(20)
        when (step) {
            0 -> {
                H1("Auto text mode ✍️"); Gap(6)
                P("This message is sent to people who call or text you."); Gap(18)
                presets(reason).forEach { p ->
                    OptionCard("💬", p, "Tap to use", selected = msg == p) { msg = p }
                    Gap(10)
                }
                OutlinedTextField(msg, { msg = it }, Modifier.fillMaxWidth(), label = { Text("Or write your own") },
                    minLines = 3, shape = RoundedCornerShape(20.dp))
                Gap(14); P("Preview", size = 13); Gap(6)
                Box(Modifier.clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 4.dp)).background(Blue).padding(14.dp)) {
                    Text(msg, color = Color.White, fontSize = 15.sp)
                }
            }
            1 -> {
                H1("When someone calls 📞"); Gap(6)
                P("Choose what BUSLY does with incoming calls."); Gap(18)
                OptionCard("⏳", "Let it ring, reply after", "BUSLY waits until the call ends. If you did not pick up, your message is texted.",
                    selected = mode == "after") { mode = "after" }
                Gap(12)
                OptionCard("🚫", "Reject right away", "The call is declined at once and your message is sent. Needs the Phone permission.",
                    selected = mode == "reject") { mode = "reject" }
                if (mode == "reject" && !smsOk(c)) { Gap(10); P("⚠️ Allow all permissions first (Home > Finish setup).", Warn, 13) }
                Gap(12)
                P(if (wa) "✅ WhatsApp messages will also get your reply." else "WhatsApp is off. Only calls and SMS get your reply.", size = 13)
            }
            2 -> {
                H1("How long? ⏳"); Gap(6)
                P("Choose how long BUSLY should stay on. You can edit it anytime."); Gap(18)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("30 min", minutes == 30, Modifier.weight(1f)) { minutes = 30 }
                    Pill("1 hour", minutes == 60, Modifier.weight(1f)) { minutes = 60 }
                    Pill("2 hours", minutes == 120, Modifier.weight(1f)) { minutes = 120 }
                }
                Gap(10)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("3 hours", minutes == 180, Modifier.weight(1f)) { minutes = 180 }
                    Pill("4 hours", minutes == 240, Modifier.weight(1f)) { minutes = 240 }
                    Pill("6 hours", minutes == 360, Modifier.weight(1f)) { minutes = 360 }
                }
                Gap(22)
                SoftCard {
                    P("Or set your own time (15 min steps)", size = 13); Gap(10)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).clip(CircleShape).background(Sky).clickable { if (minutes > 15) minutes -= 15 },
                            contentAlignment = Alignment.Center) { Text("−", fontSize = 28.sp, color = Blue, fontWeight = FontWeight.Bold) }
                        Text(dur(minutes), color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp)
                        Box(Modifier.size(52.dp).clip(CircleShape).background(Blue).clickable { if (minutes < 720) minutes += 15 },
                            contentAlignment = Alignment.Center) { Text("+", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            else -> {
                H1("When should it start? 🕒"); Gap(18)
                OptionCard("▶️", "Right now", "Current time: ${hm(System.currentTimeMillis())}", selected = startNow) { startNow = true }
                Gap(12)
                OptionCard("⏰", "Custom time", if (startNow) "Tap to pick a start time" else "Starts at ${hm(startMs())}", selected = !startNow) {
                    TimePickerDialog(c, { _, h, m -> ch = h; cm = m; startNow = false }, ch, cm, false).show()
                }
                Gap(12)
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("🔔 Alarm when time is over", color = Ink, fontWeight = FontWeight.Bold, fontFamily = Bubbly)
                            Text("Optional. Off by default.", color = Soft, fontSize = 13.sp)
                        }
                        Switch(alarm, { alarm = it })
                    }
                }
                Gap(12)
                SoftCard {
                    P("Summary", size = 13)
                    Text("${hm(startMs())}  →  ${hm(startMs() + minutes * 60_000L)}", color = Blue, fontFamily = Bubbly,
                        fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                    P("${dur(minutes)} • $reason • " + if (mode == "after") "reply after call" else "reject calls", size = 13)
                }
            }
        }
        Gap(24)
        if (step < 3) BigButton("Next") { step++ }
        else BigButton("Start BUSLY 🚀") {
            Store.start(c, reason, msg, startMs(), minutes, alarm, mode, wa); onDone()
        }
        if (step > 0) TextButton({ step-- }, Modifier.fillMaxWidth()) { Text("Back") }
    }
}

// ---------- home (no session running) ----------
@Composable fun Stat(modifier: Modifier, emoji: String, value: String, label: String) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(Color.White).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 22.sp)
        Text(value, color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Text(label, color = Soft, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable fun HomeScreen(onNew: () -> Unit, onAnalytics: () -> Unit, onFix: () -> Unit) {
    val c = LocalContext.current
    val st = remember { Store.stats(c) }
    val ok = smsOk(c)
    var test by remember { mutableStateOf(false) }
    var num by remember { mutableStateOf("") }

    Screen {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(48.dp); Spacer(Modifier.width(12.dp))
            Column {
                Text("BUSLY", color = Blue, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
                P("Calm calls, calm mind", size = 13)
            }
        }
        Gap(20)
        if (!ok) {
            SoftCard {
                Text("⚠️ Setup not finished", color = Ink, fontWeight = FontWeight.Bold, fontFamily = Bubbly)
                P("BUSLY still needs permissions to reply to callers.", size = 13); Gap(8)
                Button(onFix, shape = RoundedCornerShape(20.dp)) { Text("Finish setup") }
            }
            Gap(16)
        }
        SoftCard {
            Text("You are available 😊", color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
            Gap(6); P("Start busy mode when you need quiet time. BUSLY will answer for you."); Gap(18)
            BigButton("Start busy mode", onClick = onNew)
        }
        Gap(18)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat(Modifier.weight(1f), "🎯", "${st.first}", "Sessions")
            Stat(Modifier.weight(1f), "⏱️", dur(st.second.toInt()), "Time focused")
            Stat(Modifier.weight(1f), "🚫", "${st.third}", "People reached")
        }
        Gap(18)
        OptionCard("📊", "Analytics", "Your full usage history and statistics", onClick = onAnalytics)
        Gap(12)
        OptionCard("📨", "Send a test SMS", "Check that auto-replies work on your phone") { test = true }
    }

    if (test) AlertDialog(
        onDismissRequest = { test = false },
        title = { Text("Send a test SMS") },
        text = { OutlinedTextField(num, { num = it }, label = { Text("Phone number") }, singleLine = true) },
        confirmButton = {
            TextButton({
                val sent = num.isNotBlank() && Replier.sms(c, num.trim(), presets(Store.get(c, "reason", "Studying"))[0])
                Toast.makeText(c, if (sent) "Test SMS sent ✅" else "Could not send. Check SMS permission.", Toast.LENGTH_LONG).show()
                test = false
            }) { Text("Send") }
        },
        dismissButton = { TextButton({ test = false }) { Text("Cancel") } })
}

// ---------- running / scheduled: timer interface ----------
@Composable fun Row2(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Soft, fontSize = 14.sp)
        Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(start = 12.dp))
    }
}

@Composable fun RunningScreen(cur: JSONObject, now: Long, onAnalytics: () -> Unit, onChanged: () -> Unit) {
    val c = LocalContext.current
    val start = cur.getLong("start"); val end = cur.getLong("end")
    val running = start <= now
    val left = ((if (running) end else start) - now).coerceAtLeast(0)
    val frac = if (running) ((now - start).toFloat() / (end - start)).coerceIn(0f, 1f) else 0f
    val calls = cur.getJSONArray("calls")
    var confirm by remember { mutableStateOf(false) }

    Screen {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(44.dp); Spacer(Modifier.width(12.dp))
            Text("BUSLY", color = Blue, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
        }
        Gap(18)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Blue, DeepBlue))).padding(22.dp)) {
            val inf = rememberInfiniteTransition(label = "pulse")
            val a by inf.animateFloat(initialValue = 0.25f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White.copy(alpha = a)))
                Spacer(Modifier.width(8.dp))
                Text(if (running) "YOUR TIMER IS RUNNING" else "STARTING SOON", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Gap(10)
            Text(clock(left), color = Color.White, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 60.sp)
            Text(if (running) "remaining" else "until BUSLY starts", color = Color.White.copy(alpha = .85f), fontSize = 14.sp)
            if (running) {
                Gap(14)
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = .25f))) {
                    Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(Color.White))
                }
            }
        }
        Gap(16)
        SoftCard {
            Text("Details", color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Row2("Purpose", "${reasonEmoji(cur.getString("reason"))} ${cur.getString("reason")}")
            Row2("Time", "${hm(start)} → ${hm(end)}")
            Row2("Total", dur(((end - start) / 60_000).toInt()))
            Row2("Calls", if (cur.optString("mode", "after") == "after") "Ring, reply after call" else "Reject right away")
            Row2("WhatsApp", if (cur.optBoolean("whatsapp")) "On" else "Off")
            Row2("Alarm", if (cur.optBoolean("alarm")) "On" else "Off")
        }
        Gap(16)
        SoftCard {
            Text("Your message 💬", color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Gap(8)
            Box(Modifier.clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)).background(Blue).padding(14.dp)) {
                Text(cur.getString("msg"), color = Color.White, fontSize = 15.sp)
            }
        }
        Gap(16)
        SoftCard {
            Text("People who tried to reach you (${calls.length()})", color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Gap(6)
            if (calls.length() == 0) P("Nobody yet ✨", size = 14)
            for (i in calls.length() - 1 downTo 0) {
                val o = calls.getJSONObject(i)
                Text("• ${o.getString("who")}  (${o.getString("via")})  ${hm(o.getLong("time"))}", color = Ink, fontSize = 14.sp)
            }
        }
        Gap(20)
        Button({ confirm = true }, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))) {
            Text(if (running) "Stop now" else "Cancel schedule", fontWeight = FontWeight.ExtraBold, fontFamily = Bubbly, fontSize = 18.sp)
        }
        TextButton(onAnalytics, Modifier.fillMaxWidth()) { Text("📊 Analytics") }
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(if (running) "Stop busy mode?" else "Cancel this schedule?") },
        text = { Text("BUSLY will stop replying to callers.") },
        confirmButton = { TextButton({ Store.stop(c); confirm = false; onChanged() }) { Text("Yes, stop") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Keep going") } })
}

// ---------- analytics ----------
data class Summary(val sessions: Int, val totalMin: Long, val avgMin: Long, val longestMin: Long, val people: Int,
                   val week: List<Pair<String, Long>>, val byReason: List<Pair<String, Long>>,
                   val byVia: List<Pair<String, Int>>, val top: List<Pair<String, Int>>)

fun buildSummary(c: Context): Summary {
    val now = System.currentTimeMillis()
    val all = Store.sessionList(c).filter { it.getLong("start") <= now }
    fun mins(s: JSONObject): Long = (minOf(s.getLong("end"), now) - s.getLong("start")) / 60000
    val total = all.sumOf { mins(it) }
    val allCalls = all.flatMap { s -> val a = s.getJSONArray("calls"); (0 until a.length()).map { a.getJSONObject(it) } }

    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val week = (6 downTo 0).map { d ->
        val t = Calendar.getInstance(); t.timeInMillis = today; t.add(Calendar.DAY_OF_YEAR, -d)
        val s0 = t.timeInMillis; t.add(Calendar.DAY_OF_YEAR, 1); val e0 = t.timeInMillis
        SimpleDateFormat("EEE", Locale.getDefault()).format(Date(s0)) to
            all.filter { it.getLong("start") in s0 until e0 }.sumOf { mins(it) }
    }
    val byReason = all.groupBy { it.getString("reason") }.map { (k, v) -> k to v.sumOf { mins(it) } }.sortedByDescending { it.second }
    val via = allCalls.groupBy {
        val v = it.getString("via")
        if (v.contains("WhatsApp")) "WhatsApp" else if (v.contains("SMS")) "SMS" else "Calls"
    }.map { (k, v) -> k to v.size }.sortedByDescending { it.second }
    val top = allCalls.groupBy { it.getString("who") }.map { (k, v) -> k to v.size }.sortedByDescending { it.second }.take(5)
    return Summary(all.size, total, if (all.isEmpty()) 0 else total / all.size, all.maxOfOrNull { mins(it) } ?: 0,
        allCalls.size, week, byReason, via, top)
}

@Composable fun WeekBars(data: List<Pair<String, Long>>) {
    val mx = (data.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        data.forEach { (d, m) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$m", fontSize = 10.sp, color = Soft)
                Box(Modifier.width(26.dp).height((90f * m / mx).dp + 4.dp).clip(RoundedCornerShape(8.dp)).background(if (m > 0) Blue else Sky))
                Text(d, fontSize = 11.sp, color = Soft)
            }
        }
    }
}

@Composable fun HBar(label: String, value: Long, max: Long, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
        Text(label, Modifier.width(100.dp), color = Ink, fontSize = 13.sp)
        Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(Sky)) {
            Box(Modifier.fillMaxWidth((value.toFloat() / max.coerceAtLeast(1)).coerceIn(0f, 1f)).fillMaxHeight()
                .clip(RoundedCornerShape(6.dp)).background(Blue))
        }
        Text(text, Modifier.width(64.dp), color = Soft, fontSize = 12.sp, textAlign = TextAlign.End)
    }
}

@Composable fun AnalyticsScreen(onBack: () -> Unit) {
    val c = LocalContext.current
    val sm = remember { buildSummary(c) }
    val list = remember { Store.sessionList(c) }
    val since = Store.get(c, "first").toLongOrNull()

    Screen(scroll = false) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                TextButton(onBack) { Text("← Back") }
                H1("Analytics 📊")
                if (since != null) P("Using BUSLY since ${SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(since))}", size = 13)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat(Modifier.weight(1f), "🎯", "${sm.sessions}", "Times used")
                    Stat(Modifier.weight(1f), "⏱️", dur(sm.totalMin.toInt()), "Total focus")
                    Stat(Modifier.weight(1f), "🚫", "${sm.people}", "People reached")
                }
                Gap(10)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat(Modifier.weight(1f), "📏", dur(sm.avgMin.toInt()), "Average session")
                    Stat(Modifier.weight(1f), "🏆", dur(sm.longestMin.toInt()), "Longest session")
                    Stat(Modifier.weight(1f), "👥", "${sm.top.size}", "Top callers")
                }
            }
            item {
                SoftCard {
                    Text("Last 7 days (minutes)", color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Gap(10); WeekBars(sm.week)
                }
            }
            item {
                SoftCard {
                    Text("By purpose", color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Gap(6)
                    if (sm.byReason.isEmpty()) P("No data yet", size = 14)
                    val mx = sm.byReason.maxOfOrNull { it.second } ?: 1L
                    sm.byReason.forEach { (k, v) -> HBar("${reasonEmoji(k)} $k", v, mx, dur(v.toInt())) }
                }
            }
            item {
                SoftCard {
                    Text("How people reached you", color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Gap(6)
                    if (sm.byVia.isEmpty()) P("No one yet ✨", size = 14)
                    val mx = (sm.byVia.maxOfOrNull { it.second } ?: 1).toLong()
                    sm.byVia.forEach { (k, v) -> HBar(k, v.toLong(), mx, "$v") }
                }
            }
            item {
                SoftCard {
                    Text("Top callers", color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Gap(6)
                    if (sm.top.isEmpty()) P("No data yet", size = 14)
                    val mx = (sm.top.maxOfOrNull { it.second } ?: 1).toLong()
                    sm.top.forEach { (k, v) -> HBar(k, v.toLong(), mx, "$v×") }
                }
            }
            item { Text("Session history", color = Ink, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) }
            if (list.isEmpty()) item { P("No sessions yet. Start your first busy mode!") }
            items(list) { ss ->
                SoftCard {
                    Text("${reasonEmoji(ss.getString("reason"))} ${ss.getString("reason")}", color = Ink,
                        fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    P("${dt(ss.getLong("start"))} → ${hm(ss.getLong("end"))}", size = 13)
                    P("Duration ${dur(((ss.getLong("end") - ss.getLong("start")) / 60_000).toInt())}", size = 13)
                    val cl = ss.getJSONArray("calls")
                    Gap(6)
                    if (cl.length() == 0) P("No one tried to reach you ✨", size = 13)
                    for (i in 0 until cl.length()) {
                        val o = cl.getJSONObject(i)
                        Text("• ${o.getString("who")}  (${o.getString("via")})  ${hm(o.getLong("time"))}", color = Ink, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
