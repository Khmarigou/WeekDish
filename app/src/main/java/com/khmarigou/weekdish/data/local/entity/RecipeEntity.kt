package com.khmarigou.weekdish.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val description: String,
    val baseServings: Int,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val imageUri: String?,
    val sourceUrl: String?
)
