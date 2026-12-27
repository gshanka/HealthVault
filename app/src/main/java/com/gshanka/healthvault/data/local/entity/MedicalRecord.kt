package com.gshanka.healthvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MedicalRecordCategory {
    PRESCRIPTION,
    LAB_REPORT,
    VACCINATION,
    DISCHARGE_SUMMARY
}

@Entity(
    tableName = "medical_records",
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
        Index(value = ["memberId", "recordDateEpoch"])
    ]
)
data class MedicalRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val memberId: Long,
    val title: String,
    val category: MedicalRecordCategory,
    val recordDateEpoch: Long,
    val doctorOrHospitalName: String?,
    @ColumnInfo(typeAffinity = ColumnInfo.TEXT)
    val extractedOcrText: String?,
    val localFilePath: String?,
    val mimeType: String?,
    val createdAt: Long
)
