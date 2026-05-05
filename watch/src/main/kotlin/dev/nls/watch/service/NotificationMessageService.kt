package dev.nls.watch.service

import androidx.wear.tiles.TileService
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import dev.nls.watch.data.AppDatabase
import dev.nls.watch.data.NotificationEntry
import dev.nls.watch.shared.MessagePaths
import dev.nls.watch.shared.NotificationPayload
import dev.nls.watch.shared.ReplyResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import dev.nls.watch.tile.NotificationTileService
import kotlinx.serialization.json.Json

class NotificationMessageService : WearableListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onMessageReceived(event: MessageEvent) {
        val dao = AppDatabase.getInstance(this).notificationDao()
        val json = event.data.decodeToString()

        when (event.path) {
            MessagePaths.NOTIFICATION_NEW -> {
                val payload = Json.decodeFromString<NotificationPayload>(json)
                val entry = NotificationEntry(
                    id = payload.id,
                    packageName = payload.packageName,
                    appLabel = payload.appLabel,
                    title = payload.title,
                    body = payload.body,
                    timestamp = payload.timestamp,
                    iconBytes = payload.iconBytes,
                )
                serviceScope.launch {
                    dao.upsertPreservingLocalState(entry)
                    val count = dao.count()
                    if (count > 500) {
                        dao.deleteOldest(count - 500)
                    }
                    TileService.getUpdater(this@NotificationMessageService)
                        .requestUpdate(NotificationTileService::class.java)
                }
            }
            MessagePaths.NOTIFICATION_REPLY_RESULT -> {
                val result = Json.decodeFromString<ReplyResult>(json)
                serviceScope.launch {
                    if (result.success) {
                        dao.markReplied(result.id)
                    } else {
                        dao.markReplyExpired(result.id)
                    }
                }
            }
        }
    }
}
