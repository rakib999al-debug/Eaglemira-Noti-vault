package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        NotificationEntity::class,
        ExcludedAppEntity::class,
        AppCategoryEntity::class,
        AppCategoryAssignmentEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun notificationDao(): NotificationDao

    companion object {
        private const val DATABASE_NAME = "eaglemira_notivault.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val legacyIndexes = mutableListOf<String>()
                db.query("PRAGMA index_list(`notifications`)").use { cursor ->
                    val nameCol = cursor.getColumnIndex("name")
                    val originCol = cursor.getColumnIndex("origin")
                    while (cursor.moveToNext()) {
                        val indexName = if (nameCol >= 0) cursor.getString(nameCol) else null
                        val origin = if (originCol >= 0) cursor.getString(originCol) else null
                        if (!indexName.isNullOrBlank() &&
                            !indexName.startsWith("sqlite_autoindex_") &&
                            origin != "pk" &&
                            indexName != "index_notifications_contentHash_postedAt"
                        ) {
                            legacyIndexes.add(indexName)
                        }
                    }
                }
                legacyIndexes.forEach { indexName ->
                    val escaped = indexName.replace("`", "``")
                    db.execSQL("DROP INDEX IF EXISTS `$escaped`")
                }
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_notifications_contentHash_postedAt` ON `notifications` (`contentHash`, `postedAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_notifications_packageName_postedAt` ON `notifications` (`packageName`, `postedAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_notifications_postedAt` ON `notifications` (`postedAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_notifications_isStarred_postedAt` ON `notifications` (`isStarred`, `postedAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_notifications_isRedacted_postedAt` ON `notifications` (`isRedacted`, `postedAt`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val existingColumns = HashSet<String>()
                db.query("PRAGMA table_info(`notifications`)").use { cursor ->
                    val nameCol = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameCol >= 0) {
                            existingColumns.add(cursor.getString(nameCol))
                        }
                    }
                }
                if ("hasImageAttachment" !in existingColumns) {
                    db.execSQL(
                        "ALTER TABLE `notifications` ADD COLUMN `hasImageAttachment` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                if ("privateImagePath" !in existingColumns) {
                    db.execSQL(
                        "ALTER TABLE `notifications` ADD COLUMN `privateImagePath` TEXT"
                    )
                }
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val existingColumns = HashSet<String>()
                db.query("PRAGMA table_info(`notifications`)").use { cursor ->
                    val nameCol = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameCol >= 0) {
                            existingColumns.add(cursor.getString(nameCol))
                        }
                    }
                }

                if ("senderName" !in existingColumns) {
                    db.execSQL("ALTER TABLE `notifications` ADD COLUMN `senderName` TEXT NOT NULL DEFAULT ''")
                }
                if ("conversationId" !in existingColumns) {
                    db.execSQL("ALTER TABLE `notifications` ADD COLUMN `conversationId` TEXT NOT NULL DEFAULT ''")
                }
                if ("conversationTitle" !in existingColumns) {
                    db.execSQL("ALTER TABLE `notifications` ADD COLUMN `conversationTitle` TEXT NOT NULL DEFAULT ''")
                }
                if ("shortcutId" !in existingColumns) {
                    db.execSQL("ALTER TABLE `notifications` ADD COLUMN `shortcutId` TEXT NOT NULL DEFAULT ''")
                }
                if ("isGroupConversation" !in existingColumns) {
                    db.execSQL("ALTER TABLE `notifications` ADD COLUMN `isGroupConversation` INTEGER NOT NULL DEFAULT 0")
                }
                if ("groupKey" !in existingColumns) {
                    db.execSQL("ALTER TABLE `notifications` ADD COLUMN `groupKey` TEXT NOT NULL DEFAULT ''")
                }
                if ("isRemovedFromShade" !in existingColumns) {
                    db.execSQL("ALTER TABLE `notifications` ADD COLUMN `isRemovedFromShade` INTEGER NOT NULL DEFAULT 0")
                }

                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_notifications_packageName_conversationId_postedAt` ON `notifications` (`packageName`, `conversationId`, `postedAt`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_categories` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `isSystemDefault` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_category_assignments` (
                        `packageName` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `isManualOverride` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`packageName`)
                    )
                    """.trimIndent()
                )

                AppCategoryClassifier.defaultCategories.forEach { cat ->
                    val safeName = cat.name.replace("'", "''")
                    val safeId = cat.id.replace("'", "''")
                    val safeIcon = cat.iconKey.replace("'", "''")
                    val defaultFlag = if (cat.isSystemDefault) 1 else 0
                    db.execSQL(
                        """
                        INSERT OR IGNORE INTO `app_categories`
                        (`id`, `name`, `iconKey`, `colorHex`, `sortOrder`, `isSystemDefault`)
                        VALUES ('$safeId', '$safeName', '$safeIcon', ${cat.colorHex}, ${cat.sortOrder}, $defaultFlag)
                        """.trimIndent()
                    )
                }
            }
        }

        fun create(context: Context): VaultDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                VaultDatabase::class.java,
                DATABASE_NAME
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
