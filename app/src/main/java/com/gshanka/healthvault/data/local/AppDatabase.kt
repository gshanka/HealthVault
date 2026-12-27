package com.gshanka.healthvault.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.gshanka.healthvault.data.local.dao.FamilyMemberDao
import com.gshanka.healthvault.data.local.dao.MedicalRecordDao
import com.gshanka.healthvault.data.local.dao.MedicationScheduleDao
import com.gshanka.healthvault.data.local.entity.FamilyMember
import com.gshanka.healthvault.data.local.entity.MedicalRecord
import com.gshanka.healthvault.data.local.entity.MedicationSchedule

@Database(
    entities = [
        FamilyMember::class,
        MedicalRecord::class,
        MedicationSchedule::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun familyMemberDao(): FamilyMemberDao

    abstract fun medicalRecordDao(): MedicalRecordDao

    abstract fun medicationScheduleDao(): MedicationScheduleDao
}
