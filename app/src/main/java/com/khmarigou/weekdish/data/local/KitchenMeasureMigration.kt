package com.khmarigou.weekdish.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.khmarigou.weekdish.core.units.CommercialUnitConverter
import com.khmarigou.weekdish.core.units.MeasurementUnit

/**
 * Converts the spoons, cups and pinches already stored in the pantry and among manual shopping items
 * into the units products are sold in, as new entries now are. The schema does not change.
 */
internal object KitchenMeasureMigration {

    private val KITCHEN_UNITS = MeasurementUnit.entries
        .filter { CommercialUnitConverter.isKitchenMeasure(it) }
        .joinToString(",") { "'${it.name}'" }

    fun migrate(db: SupportSQLiteDatabase) {
        convert(
            db,
            select = "SELECT p.id, i.name, p.quantity, p.unit FROM pantry_items p " +
                "JOIN ingredients i ON i.id = p.ingredientId WHERE p.unit IN ($KITCHEN_UNITS)",
            table = "pantry_items"
        )
        convert(
            db,
            select = "SELECT id, name, quantity, unit FROM shopping_manual_items WHERE unit IN ($KITCHEN_UNITS)",
            table = "shopping_manual_items"
        )
    }

    private fun convert(db: SupportSQLiteDatabase, select: String, table: String) {
        val updates = mutableListOf<Array<Any?>>()
        db.query(select).use { cursor ->
            while (cursor.moveToNext()) {
                val unit = MeasurementUnit.valueOf(cursor.getString(3))
                val quantity = if (cursor.isNull(2)) null else cursor.getDouble(2)
                val converted = CommercialUnitConverter.toCommercialRounded(cursor.getString(1), quantity, unit)
                updates += arrayOf(converted.quantity, converted.unit.name, cursor.getLong(0))
            }
        }
        updates.forEach { args -> db.execSQL("UPDATE `$table` SET quantity = ?, unit = ? WHERE id = ?", args) }
    }
}
