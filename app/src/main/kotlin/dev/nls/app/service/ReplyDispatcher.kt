package dev.nls.app.service

import android.app.Notification
import android.app.RemoteInput as AndroidRemoteInput
import android.content.Context
import android.content.Intent
import dev.nls.app.shared.MessagePaths
import dev.nls.app.shared.ReplyRequest
import dev.nls.app.shared.ReplyResult
import com.google.android.gms.wearable.Wearable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

object ReplyDispatcher {

    val replyActions = ConcurrentHashMap<String, Notification.Action>()

    fun dispatch(context: Context, nodeId: String, data: ByteArray) {
        val request = Json.decodeFromString<ReplyRequest>(data.decodeToString())
        val action = replyActions[request.id]
        val result: ReplyResult

        if (action == null) {
            result = ReplyResult(id = request.id, success = false)
        } else {
            result = try {
                fireReply(context, action, request.replyText)
                ReplyResult(id = request.id, success = true)
            } catch (_: Exception) {
                ReplyResult(id = request.id, success = false)
            }
        }

        val resultBytes = Json.encodeToString(ReplyResult.serializer(), result).toByteArray()
        Wearable.getMessageClient(context)
            .sendMessage(nodeId, MessagePaths.NOTIFICATION_REPLY_RESULT, resultBytes)
    }

    private fun fireReply(context: Context, action: Notification.Action, replyText: String) {
        val remoteInput = action.remoteInputs?.firstOrNull()
            ?: throw IllegalStateException("No RemoteInput on action")
        val intent = Intent().apply {
            AndroidRemoteInput.addResultsToIntent(
                arrayOf(remoteInput),
                this,
                android.os.Bundle().apply {
                    putCharSequence(remoteInput.resultKey, replyText)
                }
            )
        }
        action.actionIntent.send(context, 0, intent)
    }
}
