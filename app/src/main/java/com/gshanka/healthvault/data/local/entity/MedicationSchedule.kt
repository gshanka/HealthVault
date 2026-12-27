package com.gshanka.healthvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "medication_schedules",
    foreignKeys = [
        ForeignKey(
            entity = FamilyMember::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("memberId"),
        Index("isActive")
    ]
)
data class MedicationSchedule(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val memberId: Long,
    val medicineName: String,
    val dosage: String?,
    @ColumnInfo(typeAffinity = ColumnInfo.TEXT)
    val frequencyTimesJson: String?,
    val startDateEpoch: Long,
    val endDateEpoch: Long?,
    @ColumnInfo(typeAffinity = ColumnInfo.TEXT)
    val instructions: String?,
    val isActive: Boolean
)
