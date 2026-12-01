package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_categories")
data class AppCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int,
    val isSystemDefault: Boolean = false
)

@Entity(tableName = "app_category_assignments")
data class AppCategoryAssignmentEntity(
    @PrimaryKey val packageName: String,
    val categoryId: String,
    val isManualOverride: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
