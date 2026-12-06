<p align="center">
  <img src="docs/logo.png" width="120" alt="BUSLY logo"/>
</p>

<h1 align="center">BUSLY</h1>
<p align="center"><b>Stay focused. We'll handle the calls.</b></p>
<p align="center">An Android app that automatically replies to callers and messages while you are studying, in a meeting or busy at work.</p>

---

## 💡 The idea

When you are studying or in a meeting, every call and message breaks your focus, and ignoring people feels rude.
**BUSLY** lets you switch on "busy mode" for a chosen time. While it is on, anyone who calls or texts you automatically gets your message, for example *"I am studying right now. Please call me later."*, so you can stay focused and nobody is left waiting.

Built for **students** and **busy professionals**.

## ✨ Features

- 🎯 **Purpose-based setup**: Studying, In a meeting, Working, or Other, with suggested messages for each
- ✍️ **Auto text mode**: pick a ready-made message or write your own, with a live preview
- ⏳ **Flexible timer**: 30 min to 6 hours, or any custom duration in 15-minute steps
- 🕒 **Start now or schedule**: begin right away or at a custom start time
- 📞 **Two call modes**
  - *Let it ring, reply after*: when the call ends unanswered, the caller gets your message
  - *Reject right away*: the call is declined instantly and your message is sent
- 💬 **SMS auto-reply**: every text message gets your reply
- 🟢 **WhatsApp auto-reply** (optional): replies to every WhatsApp message while you are busy
- 🔔 **Live notification**: shows "BUSLY is running" with a countdown and a Stop button (or "starting in 30 min" for scheduled sessions)
- ⏱️ **Timer screen**: reopen the app mid-session to see the remaining time, your message, who tried to reach you, and a Stop button
- ⏰ **Optional alarm** when your session ends (off by default)
- 📊 **Analytics**: times used, total focus time, average and longest session, last 7 days chart, time by purpose, how people reached you, top callers, and full session history
- 🎨 **Modern UI** built with Jetpack Compose and a custom logo

## 📸 Screenshots

| Setup | Timer | Analytics |
|:---:|:---:|:---:|
| ![Setup](docs/screenshots/setup.jpeg) | ![Timer](docs/screenshots/timer.jpeg) | ![Analytics](docs/screenshots/analytics.jpeg) |

## 🧰 Tech stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Android APIs:** TelecomManager, BroadcastReceiver (phone state, SMS), NotificationListenerService, AlarmManager, SmsManager
- **Storage:** SharedPreferences + JSON (session history)
- **Min SDK:** 29 (Android 10)

## 🔐 Permissions and why they are needed

| Permission | Why |
|---|---|
| Phone / Call logs | Detect incoming calls and the caller's number, and hang up in reject mode |
| SMS (send and receive) | Send your auto-reply and answer incoming texts |
| Notifications | Show the running countdown and the session summary |
| Notification access (optional) | Read WhatsApp notifications so BUSLY can use WhatsApp's Reply button |
| Exact alarms (optional) | End-of-session alert at the exact time |

BUSLY stores everything **on your phone only**. Nothing is uploaded anywhere.

## 🚀 Getting started

1. Clone the repo
   ```bash
   git clone https://github.com/YuvrajSingh0102/BUSLY.git
   ```
2. Open the folder in **Android Studio** (Ladybug or newer) and let Gradle sync.
3. Connect an Android phone (USB or Wireless debugging) and press **Run ▶**.
4. Allow the permissions when asked. Test on a **real phone**, because emulators cannot receive real calls.

## 🏗️ Project structure

```
app/src/main/java/com/busly/app/
├── MainActivity.kt          # navigation and timer-aware home router
├── Screens.kt               # onboarding, setup wizard, home, timer screen, analytics
├── Theme.kt                 # colors, shared UI components
├── Store.kt                 # sessions, history, scheduling
├── Notifs.kt                # running notification and alarm receivers
├── PhoneStateReceiver.kt    # call detection, reject and reply-after-call
├── SmsReceiver.kt           # SMS auto-reply
├── WhatsAppListener.kt      # WhatsApp auto-reply
└── BuslyScreeningService.kt # optional call screening
```

## ⚠️ Limitations

- **Android only.** iOS does not allow apps to reject calls or send SMS in the background.
- **Phone calls get an SMS reply.** Android cannot send a WhatsApp message to a caller automatically.
- **WhatsApp support is best effort.** It relies on WhatsApp's notification Reply button and may break after WhatsApp updates. Group chats are ignored.
- **SMS replies use your SIM's SMS balance.**
- **Google Play** requires a special declaration for SMS and Call log permissions. Direct APK installs work without it.
- Some phones (iQOO, Xiaomi, etc.) need **Autostart** and **unrestricted battery** enabled for BUSLY.

## 🛣️ Roadmap

- [ ] Contact whitelist (family can always get through)
- [ ] Repeat schedules (e.g. every weekday 6 to 8 PM)
- [ ] Multiple saved messages and templates
- [ ] Dark mode
- [ ] Export analytics

## 🤝 Contributing

Ideas and pull requests are welcome. Open an issue to discuss what you would like to change.

## 📄 License

MIT License. See [LICENSE](LICENSE).

## 👤 Author

Made by **Yuvraj Singh Nathawat**. Student project built with Kotlin and Jetpack Compose.
