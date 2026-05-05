package dev.nls.watch.shared

import kotlinx.serialization.Serializable

@Serializable
data class NotificationPayload(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val body: String,
    val timestamp: Long,
    val iconBytes: ByteArray? = null,
)

@Serializable
data class ReplyRequest(
    val id: String,
    val replyText: String,
)

@Serializable
data class ReplyResult(
    val id: String,
    val success: Boolean,
)
