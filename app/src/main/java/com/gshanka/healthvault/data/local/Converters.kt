package com.gshanka.healthvault.data.local

import androidx.room.TypeConverter
import com.gshanka.healthvault.data.local.entity.MedicalRecordCategory

class Converters {
    @TypeConverter
    fun categoryFromString(value: String): MedicalRecordCategory = MedicalRecordCategory.valueOf(value)

    @TypeConverter
    fun categoryToString(category: MedicalRecordCategory): String = category.name
}
