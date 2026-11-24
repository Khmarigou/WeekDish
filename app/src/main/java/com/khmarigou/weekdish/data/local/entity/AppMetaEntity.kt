package com.khmarigou.weekdish.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Technical metadata entity keeping Room schema valid until domain entities are added.
 */
@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey
    val key: String,
    val value: String
)
