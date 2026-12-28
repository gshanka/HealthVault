package com.gshanka.healthvault.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gshanka.healthvault.data.local.dao.FamilyMemberDao
import com.gshanka.healthvault.data.local.dao.MedicalRecordDao
import com.gshanka.healthvault.data.local.dao.MedicationScheduleDao
import com.gshanka.healthvault.data.local.entity.MedicalRecord
import com.gshanka.healthvault.data.local.entity.MedicationSchedule
import com.gshanka.healthvault.summary.DoctorSummaryPdfGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    familyMemberDao: FamilyMemberDao,
    medicalRecordDao: MedicalRecordDao,
    medicationScheduleDao: MedicationScheduleDao,
    private val pdfGenerator: DoctorSummaryPdfGenerator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val selectedMemberId = MutableStateFlow<Long?>(null)

    init {
        viewModelScope.launch {
            familyMemberDao.observeAll().collect { members ->
                _uiState.update { it.copy(members = members) }
                if (selectedMemberId.value == null) {
                    selectedMemberId.value = members.firstOrNull()?.id
                }
            }
        }
        viewModelScope.launch {
            selectedMemberId.collect { memberId ->
                _uiState.update { it.copy(selectedMemberId = memberId) }
            }
        }
        viewModelScope.launch {
            selectedMemberId.flatMapLatest { memberId ->
                if (memberId == null) {
                    flowOf(HomeData(emptyList(), emptyList()))
                } else {
                    combine(
                        medicalRecordDao.observeByMember(memberId),
                        medicationScheduleDao.observeActiveByMember(memberId),
                    ) { records, medications -> HomeData(records, medications) }
                }
            }.collect { data ->
                _uiState.update {
                    applySearch(
                        it.copy(
                            records = data.records,
                            activeMedications = data.medications,
                        )
                    )
                }
            }
        }
    }

    fun selectMember(memberId: Long) {
        selectedMemberId.value = memberId
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { applySearch(it.copy(searchQuery = query)) }
    }

    fun onShareSummaryClicked() {
        val state = _uiState.value
        val member = state.members.firstOrNull { it.id == state.selectedMemberId } ?: return
        if (state.isGeneratingSummary) return
        _uiState.update { it.copy(isGeneratingSummary = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val pdfFile = pdfGenerator.generatePdf(
                    member = member,
                    medications = state.activeMedications,
                    records = state.records,
                )
                _uiState.update {
                    it.copy(
                        isGeneratingSummary = false,
                        summaryShareIntent = pdfGenerator.createShareIntent(pdfFile),
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isGeneratingSummary = false,
                        errorMessage = error.message ?: "Failed to generate doctor summary",
                    )
                }
            }
        }
    }

    fun onSummaryShareConsumed() {
        _uiState.update { it.copy(summaryShareIntent = null) }
    }

    private fun applySearch(state: HomeUiState): HomeUiState {
        val query = state.searchQuery.trim()
        val filtered = if (query.isEmpty()) {
            state.records
        } else {
            state.records.filter { record: MedicalRecord ->
                record.title.contains(query, ignoreCase = true) ||
                    record.extractedOcrText?.contains(query, ignoreCase = true) == true
            }
        }
        return state.copy(filteredRecords = filtered)
    }

    private data class HomeData(
        val records: List<MedicalRecord>,
        val medications: List<MedicationSchedule>,
    )
}
