package dev.nls.watch.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notifications")
data class NotificationEntry(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "app_label") val appLabel: String,
    val title: String,
    val body: String,
    val timestamp: Long,
    @ColumnInfo(name = "icon_bytes") val iconBytes: ByteArray? = null,
    @ColumnInfo(name = "has_reply_action") val hasReplyAction: Boolean,
    val replied: Boolean = false,
    @ColumnInfo(name = "reply_expired") val replyExpired: Boolean = false,
)
