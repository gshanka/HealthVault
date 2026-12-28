package com.gshanka.healthvault.ingestion

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gshanka.healthvault.data.local.dao.FamilyMemberDao
import com.gshanka.healthvault.data.local.entity.MedicalRecordCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DocumentIngestionViewModel @Inject constructor(
    familyMemberDao: FamilyMemberDao,
    private val repository: DocumentVaultRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        DocumentIngestionUiState(recordDateEpoch = System.currentTimeMillis())
    )
    val uiState: StateFlow<DocumentIngestionUiState> = _uiState.asStateFlow()

    private var prepareJob: Job? = null

    init {
        viewModelScope.launch {
            familyMemberDao.observeAll().collect { members ->
                _uiState.update { state ->
                    state.copy(
                        members = members,
                        selectedMemberId = state.selectedMemberId ?: members.firstOrNull()?.id,
                    )
                }
            }
        }
    }

    fun onUrisReceived(uris: List<Uri>) {
        val state = _uiState.value
        if (uris.isEmpty() || state.isPreparing || state.isSaving) return
        prepareJob?.cancel()
        repository.discardDocuments(state.preparedDocuments)
        _uiState.update {
            it.copy(
                isPreparing = true,
                preparedDocuments = emptyList(),
                errorMessage = null,
                saveSucceeded = false,
            )
        }
        prepareJob = viewModelScope.launch {
            try {
                val prepared = repository.prepareDocuments(uris)
                val suggestedDate = prepared.firstNotNullOfOrNull { it.suggestedRecordDateEpoch }
                _uiState.update { current ->
                    current.copy(
                        isPreparing = false,
                        preparedDocuments = prepared,
                        recordDateEpoch = suggestedDate ?: current.recordDateEpoch,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isPreparing = false,
                        errorMessage = error.message ?: "Failed to import documents",
                    )
                }
            }
        }
    }

    fun selectMember(memberId: Long) {
        _uiState.update { it.copy(selectedMemberId = memberId) }
    }

    fun selectCategory(category: MedicalRecordCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectRecordDate(epochMillis: Long) {
        _uiState.update { it.copy(recordDateEpoch = epochMillis) }
    }

    fun save() {
        val state = _uiState.value
        val memberId = state.selectedMemberId
        val category = state.selectedCategory
        if (memberId == null || category == null || state.preparedDocuments.isEmpty() || state.isSaving) {
            return
        }
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                repository.saveDocuments(
                    documents = state.preparedDocuments,
                    memberId = memberId,
                    category = category,
                    recordDateEpoch = state.recordDateEpoch,
                )
                _uiState.update { it.copy(isSaving = false, saveSucceeded = true) }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "Failed to save records",
                    )
                }
            }
        }
    }

    fun onDismissed() {
        prepareJob?.cancel()
        val state = _uiState.value
        if (!state.saveSucceeded) {
            repository.discardDocuments(state.preparedDocuments)
        }
        _uiState.update {
            it.copy(
                preparedDocuments = emptyList(),
                isPreparing = false,
                errorMessage = null,
                saveSucceeded = false,
            )
        }
    }

    override fun onCleared() {
        prepareJob?.cancel()
        val state = _uiState.value
        if (!state.saveSucceeded) {
            repository.discardDocuments(state.preparedDocuments)
        }
        super.onCleared()
    }
}
