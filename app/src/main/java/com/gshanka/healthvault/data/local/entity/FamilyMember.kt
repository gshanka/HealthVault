package com.gshanka.healthvault.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "family_members")
data class FamilyMember(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val relation: String,
    val dateOfBirth: String?,
    val bloodGroup: String?,
    val allergies: String?,
    val emergencyContact: String?,
    val avatarColorHex: String?
)
