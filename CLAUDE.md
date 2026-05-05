# NLS - Notification Log & Reply

Two-module Android project: phone companion (`app/`) and Wear OS watch app (`watch/`).
Both share `applicationId = "dev.nls.app"` (required for Wearable Data Layer message routing).

## Build

```bash
# Phone app
./gradlew :app:assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1024m"
# Output: app/build/outputs/apk/debug/app-debug.apk

# Watch app
./gradlew :watch:assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1024m"
# Output: watch/build/outputs/apk/debug/watch-debug.apk

# Both at once
./gradlew :app:assembleDebug :watch:assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1024m"
```

## Install

Phone (POCO X7 Pro / HyperOS): `adb install` may fail with INSTALL_FAILED_USER_RESTRICTED. Workaround: `adb push` to `/sdcard/Download/` and install via Files app.

Watch (Pixel Watch 3): `adb -s <watch-ip>:5555 install watch/build/outputs/apk/debug/watch-debug.apk`

## Architecture

- Phone `NLService` captures repliable notifications, extracts app icons, relays JSON payloads to watch via Wearable Data Layer `MessageClient`
- Watch `NotificationMessageService` (manifest-declared `WearableListenerService`) receives messages and stores in Room DB
- Watch UI: Wear Compose with `SwipeDismissableNavHost` (Log → Detail → Reply, Preferences)
- Reply path: watch sends `ReplyRequest` → phone `RelayForegroundService` → `ReplyDispatcher` fires `RemoteInput` via `PendingIntent`
- Notification dedup: uses `sbn.key` as stable ID; upsert preserves `replied`/`replyExpired` state unless content changed
