package com.gshanka.healthvault.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ReminderTimeCalculatorTest {
    private val zone: ZoneId = ZoneId.of("UTC")
    private val dayMillis = 24 * 60 * 60 * 1000L

    private fun epoch(dayOffset: Long, minuteOfDay: Int = 0): Long =
        Instant.parse("2024-01-01T00:00:00Z").toEpochMilli() + dayOffset * dayMillis + minuteOfDay * 60 * 1000L

    @Test
    fun `returns next upcoming time today`() {
        val now = epoch(dayOffset = 0, minuteOfDay = 9 * 60)
        val trigger = ReminderTimeCalculator.nextTriggerEpoch(
            frequencyMinutes = listOf(8 * 60, 20 * 60),
            startDateEpoch = epoch(dayOffset = -30),
            endDateEpoch = null,
            nowEpoch = now,
            zone = zone,
        )
        assertEquals(epoch(dayOffset = 0, minuteOfDay = 20 * 60), trigger)
    }

    @Test
    fun `rolls over to next day after last daily time`() {
        val now = epoch(dayOffset = 0, minuteOfDay = 21 * 60)
        val trigger = ReminderTimeCalculator.nextTriggerEpoch(
            frequencyMinutes = listOf(8 * 60, 20 * 60),
            startDateEpoch = epoch(dayOffset = -30),
            endDateEpoch = null,
            nowEpoch = now,
            zone = zone,
        )
        assertEquals(epoch(dayOffset = 1, minuteOfDay = 8 * 60), trigger)
    }

    @Test
    fun `respects start date in the future`() {
        val now = epoch(dayOffset = 0)
        val trigger = ReminderTimeCalculator.nextTriggerEpoch(
            frequencyMinutes = listOf(8 * 60),
            startDateEpoch = epoch(dayOffset = 5, minuteOfDay = 9 * 60),
            endDateEpoch = null,
            nowEpoch = now,
            zone = zone,
        )
        assertEquals(epoch(dayOffset = 6, minuteOfDay = 8 * 60), trigger)
    }

    @Test
    fun `returns null when schedule ended`() {
        val trigger = ReminderTimeCalculator.nextTriggerEpoch(
            frequencyMinutes = listOf(8 * 60),
            startDateEpoch = epoch(dayOffset = -30),
            endDateEpoch = epoch(dayOffset = -1),
            nowEpoch = epoch(dayOffset = 0),
            zone = zone,
        )
        assertNull(trigger)
    }

    @Test
    fun `returns null without valid frequencies`() {
        val trigger = ReminderTimeCalculator.nextTriggerEpoch(
            frequencyMinutes = emptyList(),
            startDateEpoch = epoch(dayOffset = -30),
            endDateEpoch = null,
            nowEpoch = epoch(dayOffset = 0),
            zone = zone,
        )
        assertNull(trigger)
    }
}
