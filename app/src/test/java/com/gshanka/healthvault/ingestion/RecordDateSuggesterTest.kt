package com.gshanka.healthvault.ingestion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class RecordDateSuggesterTest {
    private val expectedEpoch: Long =
        LocalDate.of(2024, 3, 12).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun `suggests day first numeric date`() {
        val ocrText = "Prescription\nDate: 12/03/2024\nDr Sharma"
        assertEquals(expectedEpoch, RecordDateSuggester.suggestRecordDateEpoch(ocrText))
    }

    @Test
    fun `suggests ISO date`() {
        assertEquals(
            expectedEpoch,
            RecordDateSuggester.suggestRecordDateEpoch("Visit on 2024-03-12"),
        )
    }

    @Test
    fun `suggests day month name date`() {
        assertEquals(
            expectedEpoch,
            RecordDateSuggester.suggestRecordDateEpoch("Issued 12 Mar 2024"),
        )
    }

    @Test
    fun `suggests month name first date`() {
        assertEquals(
            expectedEpoch,
            RecordDateSuggester.suggestRecordDateEpoch("Issued Mar 12, 2024"),
        )
    }

    @Test
    fun `rejects impossible date`() {
        assertNull(RecordDateSuggester.suggestRecordDateEpoch("Date: 31/02/2024"))
    }

    @Test
    fun `returns null for blank or missing text`() {
        assertNull(RecordDateSuggester.suggestRecordDateEpoch(null))
        assertNull(RecordDateSuggester.suggestRecordDateEpoch("   "))
        assertNull(RecordDateSuggester.suggestRecordDateEpoch("No date here"))
    }
}
