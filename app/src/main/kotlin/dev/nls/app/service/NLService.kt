package dev.nls.app.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import dev.nls.app.shared.MessagePaths
import dev.nls.app.shared.NotificationPayload
import com.google.android.gms.wearable.Wearable
import kotlinx.serialization.json.Json

class NLService : NotificationListenerService() {

    companion object {
        private const val TAG = "NLService"
        @Volatile
        var isConnected: Boolean = false
            private set
    }

    private var watchNodeId: String? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
        Log.d(TAG, "Listener connected")
        resolveWatchNode()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isConnected = false
        Log.d(TAG, "Listener disconnected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return

        val notification = sbn.notification
        val extras = notification.extras

        val title = extras.getString(Notification.EXTRA_TITLE).orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val appLabel = resolveAppLabel(sbn.packageName)

        val replyAction = findReplyAction(notification) ?: return
        val id = sbn.key
        ReplyDispatcher.replyActions[id] = replyAction

        val payload = NotificationPayload(
            id = id,
            packageName = sbn.packageName,
            appLabel = appLabel,
            title = title,
            body = body,
            timestamp = sbn.postTime,
        )

        Log.d(TAG, "Captured: [$appLabel] $title / $body")

        val jsonBytes = Json.encodeToString(NotificationPayload.serializer(), payload).toByteArray()

        val nodeId = watchNodeId
        if (nodeId != null) {
            Wearable.getMessageClient(this)
                .sendMessage(nodeId, MessagePaths.NOTIFICATION_NEW, jsonBytes)
                .addOnSuccessListener { requestId ->
                    Log.d(TAG, "Message sent OK, requestId=$requestId nodeId=$nodeId")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Message send FAILED to nodeId=$nodeId", e)
                }
        } else {
            Log.d(TAG, "No watch connected, skipping relay")
        }
    }

    private fun resolveAppLabel(packageName: String): String {
        return try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            packageName
        }
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        return notification.actions?.firstOrNull { action ->
            action.remoteInputs?.isNotEmpty() == true
        }
    }

    private fun resolveWatchNode() {
        Wearable.getNodeClient(this).connectedNodes
            .addOnSuccessListener { nodes ->
                watchNodeId = nodes.firstOrNull()?.id
                Log.d(TAG, "Watch node: ${watchNodeId ?: "none"}")
            }
    }
}
