package com.gshanka.healthvault.ui.home

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gshanka.healthvault.data.local.entity.FamilyMember
import com.gshanka.healthvault.data.local.entity.MedicalRecord
import com.gshanka.healthvault.ui.components.BatteryOptimizationCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onScanDocuments: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.summaryShareIntent) {
        state.summaryShareIntent?.let { intent ->
            context.startActivity(Intent.createChooser(intent, "Share doctor summary"))
            viewModel.onSummaryShareConsumed()
        }
    }

    val selectedMember = state.members.firstOrNull { it.id == state.selectedMemberId }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "HealthVault",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp),
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            items(state.members, key = { it.id }) { member ->
                FilterChip(
                    selected = member.id == state.selectedMemberId,
                    onClick = { viewModel.selectMember(member.id) },
                    label = { Text(member.name) },
                )
            }
        }

        if (selectedMember != null) {
            EmergencyCard(
                member = selectedMember,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            )
        }

        BatteryOptimizationCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        Button(
            onClick = onScanDocuments,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text("Scan prescription")
        }

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::onSearchQueryChange,
            singleLine = true,
            label = { Text("Search records") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        Button(
            onClick = viewModel::onShareSummaryClicked,
            enabled = selectedMember != null && !state.isGeneratingSummary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            if (state.isGeneratingSummary) {
                CircularProgressIndicator()
            } else {
                Text("Share doctor summary (PDF)")
            }
        }

        state.errorMessage?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        if (state.filteredRecords.isEmpty()) {
            Text(
                text = if (state.searchQuery.isBlank()) {
                    "No records yet."
                } else {
                    "No records match your search."
                },
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.filteredRecords, key = { it.id }) { record ->
                    RecordTimelineItem(record = record)
                }
            }
        }
    }
}

@Composable
private fun EmergencyCard(
    member: FamilyMember,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Emergency",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            EmergencyRow("Blood group", member.bloodGroup)
            EmergencyRow("Allergies", member.allergies)
            EmergencyRow("Emergency contact", member.emergencyContact)
        }
    }
}

@Composable
private fun EmergencyRow(label: String, value: String?) {
    Text(
        text = "$label: ${value ?: "-"}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onErrorContainer,
    )
}

@Composable
private fun RecordTimelineItem(
    record: MedicalRecord,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = formatRecordDate(record.recordDateEpoch),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = record.title,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = record.category.name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            record.extractedOcrText?.takeIf { it.isNotBlank() }?.let { ocrText ->
                Text(
                    text = ocrText.trim(),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val recordDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())

private fun formatRecordDate(epochMillis: Long): String =
    recordDateFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
