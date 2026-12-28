package com.gshanka.healthvault.summary

import com.gshanka.healthvault.data.local.entity.FamilyMember
import com.gshanka.healthvault.data.local.entity.MedicalRecord
import com.gshanka.healthvault.data.local.entity.MedicationSchedule
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DoctorSummarySection(
    val title: String,
    val lines: List<String>,
)

object DoctorSummaryContent {
    private const val RECENT_RECORD_LIMIT = 3

    private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())

    fun buildSections(
        member: FamilyMember,
        medications: List<MedicationSchedule>,
        records: List<MedicalRecord>,
    ): List<DoctorSummarySection> {
        val patientLines = listOf(
            "Name: ${member.name}",
            "Relation: ${member.relation}",
            "Date of birth: ${member.dateOfBirth ?: "-"}",
            "Blood group: ${member.bloodGroup ?: "-"}",
            "Allergies: ${member.allergies ?: "None reported"}",
            "Emergency contact: ${member.emergencyContact ?: "-"}",
        )

        val medicationLines = medications
            .filter { it.isActive }
            .sortedBy { it.medicineName.lowercase(Locale.ROOT) }
            .map { medication ->
                buildString {
                    append(medication.medicineName)
                    medication.dosage?.let { append(" - ").append(it) }
                    medication.instructions?.let { append(" (").append(it).append(")") }
                }
            }
            .ifEmpty { listOf("No active medications") }

        val recentRecords = records
            .sortedByDescending { it.recordDateEpoch }
            .take(RECENT_RECORD_LIMIT)
            .sortedBy { it.recordDateEpoch }
        val noteLines = recentRecords.flatMap { record ->
            val header = "${formatDate(record.recordDateEpoch)} - ${record.title} [${record.category.name}]"
            val ocr = record.extractedOcrText?.trim().orEmpty()
            if (ocr.isEmpty()) listOf(header) else listOf(header, "  $ocr")
        }.ifEmpty { listOf("No records") }

        return listOf(
            DoctorSummarySection("Patient", patientLines),
            DoctorSummarySection("Active medications", medicationLines),
            DoctorSummarySection("Recent notes (last 3 records)", noteLines),
        )
    }

    private fun formatDate(epochMillis: Long): String =
        dateFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
}
