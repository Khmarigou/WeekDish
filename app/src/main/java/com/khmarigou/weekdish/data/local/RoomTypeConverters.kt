package com.khmarigou.weekdish.data.local

import androidx.room.TypeConverter
import com.khmarigou.weekdish.core.units.MeasurementUnit
import java.time.LocalDate

class RoomTypeConverters {
    @TypeConverter
    fun fromMeasurementUnit(unit: MeasurementUnit): String = unit.name

    @TypeConverter
    fun toMeasurementUnit(value: String): MeasurementUnit =
        runCatching { MeasurementUnit.valueOf(value) }.getOrDefault(MeasurementUnit.NONE)

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toLocalDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)
}
