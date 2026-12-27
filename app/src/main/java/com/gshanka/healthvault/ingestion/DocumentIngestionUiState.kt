package com.gshanka.healthvault.ingestion

import com.gshanka.healthvault.data.local.entity.FamilyMember
import com.gshanka.healthvault.data.local.entity.MedicalRecordCategory

data class DocumentIngestionUiState(
    val members: List<FamilyMember> = emptyList(),
    val selectedMemberId: Long? = null,
    val selectedCategory: MedicalRecordCategory? = null,
    val recordDateEpoch: Long = 0L,
    val preparedDocuments: List<PreparedDocument> = emptyList(),
    val isPreparing: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val saveSucceeded: Boolean = false,
)
