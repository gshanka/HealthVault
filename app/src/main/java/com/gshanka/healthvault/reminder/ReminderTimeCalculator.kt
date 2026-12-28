package com.gshanka.healthvault.reminder

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ReminderTimeCalculator {
    private const val MAX_DAYS_TO_SCAN = 3660

    fun nextTriggerEpoch(
        frequencyMinutes: List<Int>,
        startDateEpoch: Long,
        endDateEpoch: Long?,
        nowEpoch: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        val frequencies = frequencyMinutes.filter { it in 0..1439 }.distinct().sorted()
        if (frequencies.isEmpty()) return null

        val nowDate = Instant.ofEpochMilli(nowEpoch).atZone(zone).toLocalDate()
        val startDate = Instant.ofEpochMilli(startDateEpoch).atZone(zone).toLocalDate()
        val endDate = endDateEpoch?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }

        var day: LocalDate = if (startDate.isAfter(nowDate)) startDate else nowDate
        var scannedDays = 0
        while (scannedDays < MAX_DAYS_TO_SCAN && (endDate == null || !day.isAfter(endDate))) {
            val dayStart = day.atStartOfDay(zone)
            for (minute in frequencies) {
                val trigger = dayStart.plusMinutes(minute.toLong()).toInstant().toEpochMilli()
                if (trigger >= nowEpoch &&
                    trigger >= startDateEpoch &&
                    (endDateEpoch == null || trigger <= endDateEpoch)
                ) {
                    return trigger
                }
            }
            day = day.plusDays(1)
            scannedDays += 1
        }
        return null
    }
}
