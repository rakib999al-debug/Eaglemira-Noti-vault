package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class AppNotificationSummary(
    val packageName: String,
    val appName: String,
    val totalCount: Int,
    val starredCount: Int,
    val lastPostedAt: Long
)

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC")
    fun observeAllNotifications(): Flow<List<NotificationEntity>>

    @Query(
        """
        SELECT packageName, appName,
               COUNT(*) AS totalCount,
               SUM(CASE WHEN isStarred = 1 THEN 1 ELSE 0 END) AS starredCount,
               MAX(postedAt) AS lastPostedAt
        FROM notifications
        GROUP BY packageName
        ORDER BY totalCount DESC, lastPostedAt DESC
        """
    )
    fun observeAppSummaries(): Flow<List<AppNotificationSummary>>

    @Query("SELECT COUNT(*) FROM notifications")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE isStarred = 1")
    fun observeStarredCount(): Flow<Int>

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC")
    suspend fun getAllSnapshot(): List<NotificationEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(notifications: List<NotificationEntity>): List<Long>

    @Query("UPDATE notifications SET isStarred = :isStarred WHERE id = :id")
    suspend fun setStarred(id: Long, isStarred: Boolean)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notifications WHERE postedAt < :cutoffTimestamp AND isStarred = 0")
    suspend fun deleteOlderThan(cutoffTimestamp: Long): Int

    @Query("DELETE FROM notifications WHERE isStarred = 0")
    suspend fun clearNonStarred(): Int

    @Query("DELETE FROM notifications")
    suspend fun clearAll()

    @Query("SELECT * FROM excluded_apps ORDER BY appName ASC")
    fun observeExcludedApps(): Flow<List<ExcludedAppEntity>>

    @Query("SELECT * FROM excluded_apps")
    suspend fun getExcludedAppsSnapshot(): List<ExcludedAppEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM excluded_apps WHERE packageName = :packageName)")
    suspend fun isAppExcluded(packageName: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExcludedApp(app: ExcludedAppEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExcludedApps(apps: List<ExcludedAppEntity>)

    @Query("DELETE FROM excluded_apps WHERE packageName = :packageName")
    suspend fun removeExcludedApp(packageName: String)
}
