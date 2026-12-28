package com.gshanka.healthvault.reminder

object ReminderFrequencyParser {
    private val timeOfDayPattern = Regex("\"(\\d{1,2}):(\\d{2})\"")
    private val numberPattern = Regex("-?\\d+")

    fun parse(frequencyTimesJson: String?): List<Int> {
        if (frequencyTimesJson.isNullOrBlank()) return emptyList()
        if (frequencyTimesJson.contains('"')) {
            return timeOfDayPattern.findAll(frequencyTimesJson).mapNotNull { match ->
                val hours = match.groupValues[1].toInt()
                val minutes = match.groupValues[2].toInt()
                if (hours in 0..23 && minutes in 0..59) hours * 60 + minutes else null
            }.distinct().sorted().toList()
        }
        return numberPattern.findAll(frequencyTimesJson)
            .map { it.value.toInt() }
            .filter { it in 0..1439 }
            .distinct()
            .sorted()
            .toList()
    }
}
