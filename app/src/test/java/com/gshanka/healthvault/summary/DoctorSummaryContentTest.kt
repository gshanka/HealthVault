package com.gshanka.healthvault.summary

import com.gshanka.healthvault.data.local.entity.FamilyMember
import com.gshanka.healthvault.data.local.entity.MedicalRecord
import com.gshanka.healthvault.data.local.entity.MedicalRecordCategory
import com.gshanka.healthvault.data.local.entity.MedicationSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class DoctorSummaryContentTest {
    private val member = FamilyMember(
        id = 1,
        name = "Asha Rao",
        relation = "Mother",
        dateOfBirth = "1965-04-10",
        bloodGroup = "B+",
        allergies = "Penicillin",
        emergencyContact = "+91 98000 00000",
        avatarColorHex = "#FF5722",
    )

    private fun medication(
        id: Long,
        name: String,
        isActive: Boolean,
    ) = MedicationSchedule(
        id = id,
        memberId = 1,
        medicineName = name,
        dosage = "500mg",
        frequencyTimesJson = "[1,1]",
        startDateEpoch = 0,
        endDateEpoch = null,
        instructions = "After food",
        isActive = isActive,
    )

    private fun record(
        id: Long,
        title: String,
        daysAgo: Long,
        ocrText: String? = null,
    ) = MedicalRecord(
        id = id,
        memberId = 1,
        title = title,
        category = MedicalRecordCategory.PRESCRIPTION,
        recordDateEpoch = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysAgo),
        doctorOrHospitalName = null,
        extractedOcrText = ocrText,
        localFilePath = null,
        mimeType = null,
        createdAt = 0,
    )

    @Test
    fun `patient section includes vitals allergies and emergency contact`() {
        val sections = DoctorSummaryContent.buildSections(member, emptyList(), emptyList())
        val patient = sections.first { it.title == "Patient" }

        assertTrue(patient.lines.contains("Name: Asha Rao"))
        assertTrue(patient.lines.contains("Blood group: B+"))
        assertTrue(patient.lines.contains("Allergies: Penicillin"))
        assertTrue(patient.lines.contains("Emergency contact: +91 98000 00000"))
    }

    @Test
    fun `medication section includes only active medications`() {
        val sections = DoctorSummaryContent.buildSections(
            member,
            medications = listOf(
                medication(id = 1, name = "Metformin", isActive = true),
                medication(id = 2, name = "OldMedicine", isActive = false),
            ),
            records = emptyList(),
        )
        val medications = sections.first { it.title == "Active medications" }

        assertEquals(1, medications.lines.size)
        assertTrue(medications.lines.single().startsWith("Metformin"))
        assertFalse(medications.lines.any { it.contains("OldMedicine") })
    }

    @Test
    fun `medication section shows fallback when none active`() {
        val sections = DoctorSummaryContent.buildSections(member, emptyList(), emptyList())
        val medications = sections.first { it.title == "Active medications" }

        assertEquals(listOf("No active medications"), medications.lines)
    }

    @Test
    fun `notes section keeps only last 3 records in chronological order`() {
        val records = listOf(
            record(id = 1, title = "Record one", daysAgo = 30),
            record(id = 2, title = "Record two", daysAgo = 20),
            record(id = 3, title = "Record three", daysAgo = 10),
            record(id = 4, title = "Record four", daysAgo = 1),
        )
        val sections = DoctorSummaryContent.buildSections(member, emptyList(), records)
        val notes = sections.first { it.title.startsWith("Recent notes") }
        val headers = notes.lines.filter { !it.startsWith("  ") }

        assertEquals(3, headers.size)
        assertFalse(headers.any { it.contains("Record one") })
        assertTrue(headers[0].contains("Record two"))
        assertTrue(headers[1].contains("Record three"))
        assertTrue(headers[2].contains("Record four"))
    }

    @Test
    fun `notes section includes OCR text and fallback when empty`() {
        val withOcr = DoctorSummaryContent.buildSections(
            member,
            emptyList(),
            listOf(record(id = 1, title = "Prescription", daysAgo = 1, ocrText = "  Amoxicillin 5ml ")),
        )
        val notes = withOcr.first { it.title.startsWith("Recent notes") }
        assertTrue(notes.lines.contains("  Amoxicillin 5ml"))

        val empty = DoctorSummaryContent.buildSections(member, emptyList(), emptyList())
        val emptyNotes = empty.first { it.title.startsWith("Recent notes") }
        assertEquals(listOf("No records"), emptyNotes.lines)
    }
}
