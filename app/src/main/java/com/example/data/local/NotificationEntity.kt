package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["contentHash", "postedAt"], unique = true),
        Index(value = ["packageName", "postedAt"]),
        Index(value = ["postedAt"]),
        Index(value = ["isStarred", "postedAt"]),
        Index(value = ["isRedacted", "postedAt"]),
        Index(value = ["packageName", "conversationId", "postedAt"])
    ]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val notificationKey: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val body: String,
    val subText: String = "",
    val category: String = "",
    val channelId: String = "",
    val postedAt: Long,
    val isStarred: Boolean = false,
    val isRedacted: Boolean = false,
    val contentHash: String,
    val deviceLabel: String = "",
    val hasImageAttachment: Boolean = false,
    val privateImagePath: String? = null,
    val senderName: String = "",
    val conversationId: String = "",
    val conversationTitle: String = "",
    val shortcutId: String = "",
    val isGroupConversation: Boolean = false,
    val groupKey: String = "",
    val isRemovedFromShade: Boolean = false
)
