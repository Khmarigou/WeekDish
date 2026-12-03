package com.khmarigou.weekdish.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.khmarigou.weekdish.core.units.MeasurementUnit

/** Presence of a row means the computed line [itemKey] is checked for that week. */
@Entity(
    tableName = "shopping_checks",
    primaryKeys = ["weekStartEpochDay", "itemKey"]
)
data class ShoppingCheckEntity(
    val weekStartEpochDay: Long,
    val itemKey: String
)

/**
 * Presence of a row means the computed line [itemKey] was removed from that week's list by the user.
 * [quantity] is what the line needed then, in its unit family's base unit: the line comes back once the plan
 * needs more. Null (no quantity, or removed before this was stored) keeps it removed for the week.
 */
@Entity(
    tableName = "shopping_removed",
    primaryKeys = ["weekStartEpochDay", "itemKey"]
)
data class ShoppingRemovedEntity(
    val weekStartEpochDay: Long,
    val itemKey: String,
    val quantity: Double? = null
)

@Entity(
    tableName = "shopping_manual_items",
    indices = [Index(value = ["weekStartEpochDay"])]
)
data class ShoppingManualItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val weekStartEpochDay: Long,
    val name: String,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val checked: Boolean
)
