package dev.nls.watch.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<NotificationEntry>>

    @Query("SELECT * FROM notifications WHERE id = :id")
    suspend fun getById(id: String): NotificationEntry?

    @Query("SELECT * FROM notifications WHERE id = :id")
    fun observeById(id: String): Flow<NotificationEntry?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: NotificationEntry)

    @Query("""
        UPDATE notifications
        SET title = :title, body = :body, timestamp = :timestamp,
            app_label = :appLabel, package_name = :packageName,
            icon_bytes = :iconBytes
        WHERE id = :id
    """)
    suspend fun updateContent(
        id: String, title: String, body: String, timestamp: Long,
        appLabel: String, packageName: String, iconBytes: ByteArray?,
    )

    @Query("""
        UPDATE notifications
        SET title = :title, body = :body, timestamp = :timestamp,
            app_label = :appLabel, package_name = :packageName,
            icon_bytes = :iconBytes,
            replied = 0, reply_expired = 0
        WHERE id = :id
    """)
    suspend fun updateContentAndResetReplyState(
        id: String, title: String, body: String, timestamp: Long,
        appLabel: String, packageName: String, iconBytes: ByteArray?,
    )

    @Transaction
    suspend fun upsertPreservingLocalState(entry: NotificationEntry) {
        val existing = getById(entry.id)
        if (existing != null) {
            if (existing.body != entry.body || existing.title != entry.title) {
                updateContentAndResetReplyState(
                    id = entry.id,
                    title = entry.title,
                    body = entry.body,
                    timestamp = entry.timestamp,
                    appLabel = entry.appLabel,
                    packageName = entry.packageName,
                    iconBytes = entry.iconBytes,
                )
            } else {
                updateContent(
                    id = entry.id,
                    title = entry.title,
                    body = entry.body,
                    timestamp = entry.timestamp,
                    appLabel = entry.appLabel,
                    packageName = entry.packageName,
                    iconBytes = entry.iconBytes,
                )
            }
        } else {
            insert(entry)
        }
    }

    @Query("UPDATE notifications SET replied = 1 WHERE id = :id")
    suspend fun markReplied(id: String)

    @Query("UPDATE notifications SET reply_expired = 1 WHERE id = :id")
    suspend fun markReplyExpired(id: String)

    @Query("SELECT DISTINCT package_name, app_label FROM notifications ORDER BY app_label ASC")
    fun observeDistinctApps(): Flow<List<AppInfo>>

    @Query("""
        SELECT * FROM notifications
        WHERE package_name NOT IN (:blocked)
        ORDER BY timestamp DESC
        LIMIT :limit
    """)
    suspend fun getRecent(limit: Int, blocked: Set<String>): List<NotificationEntry>

    @Query("DELETE FROM notifications WHERE timestamp < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)

    @Query("SELECT COUNT(*) FROM notifications")
    suspend fun count(): Int

    @Query("""
        DELETE FROM notifications WHERE id IN (
            SELECT id FROM notifications ORDER BY timestamp ASC LIMIT :excess
        )
    """)
    suspend fun deleteOldest(excess: Int)
}
