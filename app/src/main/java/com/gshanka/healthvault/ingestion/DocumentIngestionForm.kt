package com.gshanka.healthvault.ingestion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gshanka.healthvault.data.local.entity.FamilyMember
import com.gshanka.healthvault.data.local.entity.MedicalRecordCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentIngestionForm(
    state: DocumentIngestionUiState,
    onSelectMember: (Long) -> Unit,
    onSelectCategory: (MedicalRecordCategory) -> Unit,
    onSelectDate: (Long) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var memberMenuExpanded by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedMember = state.members.firstOrNull { it.id == state.selectedMemberId }
    val canSave = state.selectedMemberId != null &&
        state.selectedCategory != null &&
        state.preparedDocuments.isNotEmpty() &&
        !state.isPreparing &&
        !state.isSaving

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "New vault documents",
            style = MaterialTheme.typography.titleLarge,
        )

        when {
            state.isPreparing -> {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text("Importing and extracting text on device…")
                }
            }
            state.preparedDocuments.isEmpty() -> {
                Text("No documents loaded.")
            }
            else -> {
                Text(
                    text = state.preparedDocuments.joinToString(
                        separator = "\n",
                        transform = { "• ${it.title}" },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        ExposedDropdownMenuBox(
            expanded = memberMenuExpanded,
            onExpandedChange = { memberMenuExpanded = !memberMenuExpanded },
        ) {
            OutlinedTextField(
                value = selectedMember?.name ?: "Select family member",
                onValueChange = {},
                readOnly = true,
                label = { Text("Family member") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberMenuExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true),
            )
            ExposedDropdownMenu(
                expanded = memberMenuExpanded,
                onDismissRequest = { memberMenuExpanded = false },
            ) {
                state.members.forEach { member: FamilyMember ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(member.name) },
                        onClick = {
                            onSelectMember(member.id)
                            memberMenuExpanded = false
                        },
                    )
                }
            }
        }

        ExposedDropdownMenuBox(
            expanded = categoryMenuExpanded,
            onExpandedChange = { categoryMenuExpanded = !categoryMenuExpanded },
        ) {
            OutlinedTextField(
                value = state.selectedCategory?.name?.lowercase(Locale.ROOT)
                    ?.replaceFirstChar { it.uppercase(Locale.ROOT) }
                    ?: "Select category",
                onValueChange = {},
                readOnly = true,
                label = { Text("Record category") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true),
            )
            ExposedDropdownMenu(
                expanded = categoryMenuExpanded,
                onDismissRequest = { categoryMenuExpanded = false },
            ) {
                MedicalRecordCategory.entries.forEach { category ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(category.name) },
                        onClick = {
                            onSelectCategory(category)
                            categoryMenuExpanded = false
                        },
                    )
                }
            }
        }

        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Record date: ${formatDate(state.recordDateEpoch)}")
        }

        state.errorMessage?.let { error ->
            Text(text = error, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = onSave,
            enabled = canSave,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isSaving) {
                CircularProgressIndicator()
            } else {
                Text("Save to vault")
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.recordDateEpoch,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onSelectDate)
                        showDatePicker = false
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun formatDate(epochMillis: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(epochMillis))
