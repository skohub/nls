package dev.nls.app.service

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import dev.nls.app.shared.MessagePaths

class RelayForegroundService : WearableListenerService() {

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == MessagePaths.NOTIFICATION_REPLY) {
            ReplyDispatcher.dispatch(this, event.sourceNodeId, event.data)
        }
    }
}
