# NLS — Notification Log & Reply

A two-part Android project that mirrors repliable phone notifications to a Wear OS watch and lets you reply from your wrist.

- **`app/`** — phone companion. Captures repliable notifications and relays them to the watch.
- **`watch/`** — Wear OS app. Stores notifications, shows them in a list and a tile, sends replies back through the phone.

Both modules share `applicationId = "dev.nls.app"` (required for Wearable Data Layer message routing).

## Features

- Mirror notifications from the phone to the watch in near-realtime via the Wearable Data Layer.
- Reply directly from the watch using `RemoteInput`; the phone fires the original notification's reply `PendingIntent`.
- Persistent notification log on the watch with deduping and automatic purge of old/expired entries.
- Wear OS tile showing the most recent notifications with app icons.
- Per-app block list managed from the watch.
- Dim-mode safe; designed for low background battery use.

## Build

```bash
# Phone app
./gradlew :app:assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1024m"
# → app/build/outputs/apk/debug/app-debug.apk

# Watch app
./gradlew :watch:assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1024m"
# → watch/build/outputs/apk/debug/watch-debug.apk

# Both at once
./gradlew :app:assembleDebug :watch:assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1024m"
```

Toolchain: AGP 8.8.2, Kotlin 2.0.21, KSP 2.0.21-1.0.27, Compose Compiler plugin 2.0.21.

## Install

**Phone:** `adb install` may fail with `INSTALL_FAILED_USER_RESTRICTED` on some OEM Android skins. Workaround: `adb push` the APK to `/sdcard/Download/` and install via the Files app.

**Watch:**
```bash
adb -s <watch-ip>:5555 install watch/build/outputs/apk/debug/watch-debug.apk
```

## Setup

On first launch the phone app opens an onboarding screen. You need to grant:

1. **Notification access** — required so `NLService` can read incoming notifications.
2. **Battery optimisation exemption** — keeps the listener alive in the background.

On aggressive OEM ROMs you may also need to enable autostart and "lock app in memory" in the vendor's per-app settings; standard Android battery optimisation is not always enough.

If the notification listener loses its binding (commonly after force-stop or task swipe on aggressive ROMs), the onboarding screen automatically attempts recovery on resume:

1. `NotificationListenerService.requestRebind()`
2. After 3s, toggle the listener component via `PackageManager.setComponentEnabledSetting()`
3. After 6s with no recovery, prompt the user to re-toggle the permission in Settings.

## Architecture

- Phone `NLService` (NotificationListenerService) captures notifications that have a `RemoteInput`-backed reply action, extracts the app icon, and relays a JSON payload to the watch via `MessageClient`.
- Phone `RelayForegroundService` is a manifest-declared `WearableListenerService` that receives reply requests from the watch and forwards them to `ReplyDispatcher`, which fires the original `PendingIntent` with `RemoteInput` extras filled in.
- Watch `NotificationMessageService` (also a `WearableListenerService`) receives payloads and persists them to a Room database.
- Watch UI: Wear Compose with `SwipeDismissableNavHost` — Log → Detail → Reply, plus Preferences.
- Watch `NotificationTileService` renders the most recent entries with inline app-icon image resources via ProtoLayout.
- A `WorkManager` `PurgeWorker` runs hourly to drop expired/over-quota entries; the tile is refreshed only when something is actually deleted.
- Notification dedup: `sbn.key` is the stable ID. Upserts preserve `replied`/`replyExpired` state unless the content changed.

## Module layout

```
app/src/main/kotlin/dev/nls/app/
├── service/        # NLService, RelayForegroundService, ReplyDispatcher
├── shared/         # MessagePaths, NotificationPayload (shared serialization shape)
└── ui/             # OnboardingActivity

watch/src/main/kotlin/dev/nls/watch/
├── data/           # Room entities, DAO, PrefsManager
├── service/        # NotificationMessageService
├── shared/         # MessagePaths, payload types (mirror of app/shared)
├── tile/           # NotificationTileService (ProtoLayout)
├── ui/             # Wear Compose screens (log, detail, preferences)
├── work/           # PurgeWorker
└── WatchApp.kt
```
