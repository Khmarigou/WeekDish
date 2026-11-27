package com.khmarigou.weekdish.data.local

import androidx.room.TypeConverter
import com.khmarigou.weekdish.core.units.MeasurementUnit

class RoomTypeConverters {
    @TypeConverter
    fun fromMeasurementUnit(unit: MeasurementUnit): String = unit.name

    @TypeConverter
    fun toMeasurementUnit(value: String): MeasurementUnit =
        runCatching { MeasurementUnit.valueOf(value) }.getOrDefault(MeasurementUnit.NONE)
}
