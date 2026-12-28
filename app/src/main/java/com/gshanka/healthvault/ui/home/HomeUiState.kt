package com.gshanka.healthvault.ui.home

import android.content.Intent
import com.gshanka.healthvault.data.local.entity.FamilyMember
import com.gshanka.healthvault.data.local.entity.MedicalRecord
import com.gshanka.healthvault.data.local.entity.MedicationSchedule

data class HomeUiState(
    val members: List<FamilyMember> = emptyList(),
    val selectedMemberId: Long? = null,
    val records: List<MedicalRecord> = emptyList(),
    val activeMedications: List<MedicationSchedule> = emptyList(),
    val searchQuery: String = "",
    val filteredRecords: List<MedicalRecord> = emptyList(),
    val isGeneratingSummary: Boolean = false,
    val summaryShareIntent: Intent? = null,
    val errorMessage: String? = null,
)
