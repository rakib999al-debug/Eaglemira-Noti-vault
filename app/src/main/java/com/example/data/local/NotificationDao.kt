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
    val lastPostedAt: Long,
    val conversationCount: Int = 0
)

data class ConversationSummaryRow(
    val conversationId: String,
    val conversationTitle: String,
    val senderName: String,
    val isGroupConversation: Boolean,
    val totalCount: Int,
    val starredCount: Int,
    val lastPostedAt: Long,
    val latestPreview: String
)

data class AnalyticsRecordTuple(
    val packageName: String,
    val appName: String,
    val conversationId: String,
    val conversationTitle: String,
    val senderName: String,
    val postedAt: Long,
    val isStarred: Boolean,
    val isRedacted: Boolean
)

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC")
    fun observeAllNotifications(): Flow<List<NotificationEntity>>

    @Query(
        """
        SELECT * FROM notifications
        WHERE (:onlyStarred = 0 OR isStarred = 1)
          AND (:onlyRedacted = 0 OR isRedacted = 1)
          AND (:packageFilter IS NULL OR packageName = :packageFilter)
          AND (:searchPattern IS NULL
               OR appName LIKE :searchPattern ESCAPE '\'
               OR title LIKE :searchPattern ESCAPE '\'
               OR body LIKE :searchPattern ESCAPE '\'
               OR senderName LIKE :searchPattern ESCAPE '\'
               OR conversationTitle LIKE :searchPattern ESCAPE '\'
               OR packageName LIKE :searchPattern ESCAPE '\')
        ORDER BY postedAt DESC
        LIMIT :limit
        """
    )
    fun observePagedNotifications(
        onlyStarred: Int,
        onlyRedacted: Int,
        packageFilter: String?,
        searchPattern: String?,
        limit: Int
    ): Flow<List<NotificationEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM notifications
        WHERE (:onlyStarred = 0 OR isStarred = 1)
          AND (:onlyRedacted = 0 OR isRedacted = 1)
          AND (:packageFilter IS NULL OR packageName = :packageFilter)
          AND (:searchPattern IS NULL
               OR appName LIKE :searchPattern ESCAPE '\'
               OR title LIKE :searchPattern ESCAPE '\'
               OR body LIKE :searchPattern ESCAPE '\'
               OR senderName LIKE :searchPattern ESCAPE '\'
               OR conversationTitle LIKE :searchPattern ESCAPE '\'
               OR packageName LIKE :searchPattern ESCAPE '\')
        """
    )
    fun observeFilteredCount(
        onlyStarred: Int,
        onlyRedacted: Int,
        packageFilter: String?,
        searchPattern: String?
    ): Flow<Int>

    @Query(
        """
        SELECT packageName, appName,
               COUNT(*) AS totalCount,
               SUM(CASE WHEN isStarred = 1 THEN 1 ELSE 0 END) AS starredCount,
               MAX(postedAt) AS lastPostedAt,
               COUNT(DISTINCT CASE WHEN conversationId != '' THEN conversationId ELSE packageName END) AS conversationCount
        FROM notifications
        GROUP BY packageName
        ORDER BY totalCount DESC, lastPostedAt DESC
        """
    )
    fun observeAppSummaries(): Flow<List<AppNotificationSummary>>

    @Query(
        """
        SELECT CASE WHEN conversationId != '' THEN conversationId ELSE ('unknown:' || packageName) END AS conversationId,
               CASE
                   WHEN conversationTitle != '' THEN conversationTitle
                   WHEN senderName != '' THEN senderName
                   ELSE 'Unknown Sender'
               END AS conversationTitle,
               MAX(senderName) AS senderName,
               MAX(CASE WHEN isGroupConversation = 1 THEN 1 ELSE 0 END) AS isGroupConversation,
               COUNT(*) AS totalCount,
               SUM(CASE WHEN isStarred = 1 THEN 1 ELSE 0 END) AS starredCount,
               MAX(postedAt) AS lastPostedAt,
               (
                   SELECT n2.body
                   FROM notifications n2
                   WHERE n2.packageName = :packageName
                     AND (CASE WHEN n2.conversationId != '' THEN n2.conversationId ELSE ('unknown:' || n2.packageName) END) =
                         (CASE WHEN notifications.conversationId != '' THEN notifications.conversationId ELSE ('unknown:' || notifications.packageName) END)
                   ORDER BY n2.postedAt DESC, n2.id DESC
                   LIMIT 1
               ) AS latestPreview
        FROM notifications
        WHERE packageName = :packageName
        GROUP BY (CASE WHEN conversationId != '' THEN conversationId ELSE ('unknown:' || packageName) END)
        ORDER BY lastPostedAt DESC
        """
    )
    fun observeConversationsForApp(packageName: String): Flow<List<ConversationSummaryRow>>

    @Query(
        """
        SELECT * FROM notifications
        WHERE packageName = :packageName
          AND (CASE WHEN conversationId != '' THEN conversationId ELSE ('unknown:' || packageName) END) = :conversationId
        ORDER BY postedAt ASC, id ASC
        """
    )
    fun observeConversationTimeline(
        packageName: String,
        conversationId: String
    ): Flow<List<NotificationEntity>>

    @Query(
        """
        SELECT packageName, appName, conversationId, conversationTitle, senderName,
               postedAt, isStarred, isRedacted
        FROM notifications
        ORDER BY postedAt DESC
        """
    )
    fun observeAnalyticsTuples(): Flow<List<AnalyticsRecordTuple>>

    @Query("SELECT appName FROM notifications WHERE packageName = :packageName ORDER BY postedAt DESC LIMIT 1")
    fun observeAppNameForPackage(packageName: String): Flow<String?>

    @Query("SELECT COUNT(*) FROM notifications")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE isStarred = 1")
    fun observeStarredCount(): Flow<Int>

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC")
    suspend fun getAllSnapshot(): List<NotificationEntity>

    @Query(
        """
        SELECT packageName, appName,
               COUNT(*) AS totalCount,
               SUM(CASE WHEN isStarred = 1 THEN 1 ELSE 0 END) AS starredCount,
               MAX(postedAt) AS lastPostedAt,
               COUNT(DISTINCT CASE WHEN conversationId != '' THEN conversationId ELSE packageName END) AS conversationCount
        FROM notifications
        GROUP BY packageName
        ORDER BY totalCount DESC, lastPostedAt DESC
        """
    )
    suspend fun getAppSummariesSnapshot(): List<AppNotificationSummary>

    @Query("SELECT COUNT(*) FROM notifications")
    suspend fun getTotalCountSnapshot(): Int

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC LIMIT 1")
    suspend fun getLatestNotificationSnapshot(): NotificationEntity?

    @Query("SELECT * FROM notifications WHERE conversationId = '' OR conversationTitle = ''")
    suspend fun getLegacyUnindexedNotifications(): List<NotificationEntity>

    @Query(
        """
        UPDATE notifications
        SET senderName = :senderName,
            conversationId = :conversationId,
            conversationTitle = :conversationTitle
        WHERE id = :id
        """
    )
    suspend fun updateConversationMetadata(
        id: Long,
        senderName: String,
        conversationId: String,
        conversationTitle: String
    )

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM notifications
            WHERE packageName = :packageName
              AND title = :title
              AND body = :body
              AND (notificationKey = :notificationKey OR postedAt >= :sinceMs)
        )
        """
    )
    suspend fun existsRecentDuplicate(
        notificationKey: String,
        packageName: String,
        title: String,
        body: String,
        sinceMs: Long
    ): Boolean

    @Query("UPDATE notifications SET isRemovedFromShade = 1 WHERE notificationKey = :notificationKey AND isRemovedFromShade = 0")
    suspend fun markNotificationRemovedFromShade(notificationKey: String)

    @Query("SELECT * FROM notifications WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): NotificationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(notifications: List<NotificationEntity>): List<Long>

    @Query("UPDATE notifications SET isStarred = :isStarred WHERE id = :id")
    suspend fun setStarred(id: Long, isStarred: Boolean)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT privateImagePath FROM notifications WHERE id = :id")
    suspend fun getPrivateImagePathById(id: Long): String?

    @Query("UPDATE notifications SET privateImagePath = NULL WHERE id = :id")
    suspend fun clearPrivateImagePath(id: Long)

    @Query("SELECT privateImagePath FROM notifications WHERE isStarred = 0 AND privateImagePath IS NOT NULL")
    suspend fun getNonStarredPrivateImagePaths(): List<String>

    @Query("SELECT privateImagePath FROM notifications WHERE privateImagePath IS NOT NULL")
    suspend fun getAllPrivateImagePaths(): List<String>

    @Query("SELECT privateImagePath FROM notifications WHERE postedAt < :cutoffTimestamp AND isStarred = 0 AND privateImagePath IS NOT NULL")
    suspend fun getExpiredNonStarredPrivateImagePaths(cutoffTimestamp: Long): List<String>

    @Query("DELETE FROM notifications WHERE postedAt < :cutoffTimestamp AND isStarred = 0")
    suspend fun deleteOlderThan(cutoffTimestamp: Long): Int

    @Query("DELETE FROM notifications WHERE isStarred = 0")
    suspend fun clearNonStarred(): Int

    @Query("DELETE FROM notifications")
    suspend fun clearAll()

    // Excluded Apps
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

    // Categories & Assignments
    @Query("SELECT * FROM app_categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<AppCategoryEntity>>

    @Query("SELECT * FROM app_categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getCategoriesSnapshot(): List<AppCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: AppCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoriesIfAbsent(categories: List<AppCategoryEntity>)

    @Query("UPDATE app_categories SET name = :name WHERE id = :id")
    suspend fun renameCategory(id: String, name: String)

    @Query("UPDATE app_categories SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateCategorySortOrder(id: String, sortOrder: Int)

    @Query("UPDATE app_category_assignments SET categoryId = :newCategoryId WHERE categoryId = :oldCategoryId")
    suspend fun reassignCategoryApps(oldCategoryId: String, newCategoryId: String)

    @Query("DELETE FROM app_categories WHERE id = :id AND isSystemDefault = 0")
    suspend fun deleteCustomCategory(id: String)

    @Query("SELECT * FROM app_category_assignments")
    fun observeCategoryAssignments(): Flow<List<AppCategoryAssignmentEntity>>

    @Query("SELECT * FROM app_category_assignments")
    suspend fun getCategoryAssignmentsSnapshot(): List<AppCategoryAssignmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryAssignment(assignment: AppCategoryAssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoryAssignmentsIfAbsent(assignments: List<AppCategoryAssignmentEntity>)

    @Query("SELECT packageName FROM app_category_assignments")
    suspend fun getAssignedPackageNames(): List<String>

    @Query("SELECT DISTINCT packageName, appName, category FROM notifications")
    suspend fun getDistinctPackagesForClassification(): List<PackageCategorySeedRow>
}

data class PackageCategorySeedRow(
    val packageName: String,
    val appName: String,
    val category: String
)
