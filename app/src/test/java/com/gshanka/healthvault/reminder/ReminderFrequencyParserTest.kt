package com.gshanka.healthvault.reminder

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderFrequencyParserTest {
    @Test
    fun `parses numeric minutes after midnight`() {
        assertEquals(listOf(480, 1200), ReminderFrequencyParser.parse("[1200, 480]"))
    }

    @Test
    fun `parses HH mm string entries`() {
        assertEquals(listOf(480, 1200), ReminderFrequencyParser.parse("[\"20:00\", \"08:00\"]"))
    }

    @Test
    fun `returns empty for null blank or invalid input`() {
        assertEquals(emptyList<Int>(), ReminderFrequencyParser.parse(null))
        assertEquals(emptyList<Int>(), ReminderFrequencyParser.parse("  "))
        assertEquals(emptyList<Int>(), ReminderFrequencyParser.parse("[]"))
        assertEquals(emptyList<Int>(), ReminderFrequencyParser.parse("[\"25:00\"]"))
    }

    @Test
    fun `filters out minutes outside a day`() {
        assertEquals(listOf(60), ReminderFrequencyParser.parse("[60, 1440, -30]"))
    }
}
