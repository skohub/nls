package dev.nls.watch.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<NotificationEntry>>

    @Query("SELECT * FROM notifications WHERE id = :id")
    suspend fun getById(id: String): NotificationEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: NotificationEntry)

    @Query("UPDATE notifications SET replied = 1 WHERE id = :id")
    suspend fun markReplied(id: String)

    @Query("UPDATE notifications SET reply_expired = 1 WHERE id = :id")
    suspend fun markReplyExpired(id: String)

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
