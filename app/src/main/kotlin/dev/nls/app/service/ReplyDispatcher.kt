package dev.nls.app.service

import android.app.Notification
import android.app.RemoteInput as AndroidRemoteInput
import android.content.Context
import android.content.Intent
import android.util.Log
import dev.nls.app.shared.MessagePaths
import dev.nls.app.shared.ReplyRequest
import dev.nls.app.shared.ReplyResult
import com.google.android.gms.wearable.Wearable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

object ReplyDispatcher {

    private const val TAG = "ReplyDispatcher"

    val replyActions = ConcurrentHashMap<String, Notification.Action>()

    fun dispatch(context: Context, nodeId: String, data: ByteArray) {
        val request = Json.decodeFromString<ReplyRequest>(data.decodeToString())
        Log.d(TAG, "Dispatch reply for id=${request.id}, cached actions=${replyActions.keys}")
        val action = replyActions[request.id]
        val result: ReplyResult

        if (action == null) {
            Log.w(TAG, "No cached action for id=${request.id}")
            result = ReplyResult(id = request.id, success = false)
        } else {
            result = try {
                Log.d(TAG, "Firing reply with text='${request.replyText}'")
                fireReply(context, action, request.replyText)
                Log.d(TAG, "Reply fired successfully")
                ReplyResult(id = request.id, success = true)
            } catch (e: Exception) {
                Log.e(TAG, "Reply failed", e)
                ReplyResult(id = request.id, success = false)
            }
        }

        val resultBytes = Json.encodeToString(ReplyResult.serializer(), result).toByteArray()
        Wearable.getMessageClient(context)
            .sendMessage(nodeId, MessagePaths.NOTIFICATION_REPLY_RESULT, resultBytes)
            .addOnSuccessListener { Log.d(TAG, "ReplyResult sent OK to $nodeId") }
            .addOnFailureListener { e -> Log.e(TAG, "ReplyResult send FAILED", e) }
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
