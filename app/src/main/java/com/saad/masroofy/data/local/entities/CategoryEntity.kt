package com.saad.masroofy.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val kind: String, // EXPENSE, INCOME, TRANSFER
    val iconKey: String,
    val isSystem: Boolean = false
)
