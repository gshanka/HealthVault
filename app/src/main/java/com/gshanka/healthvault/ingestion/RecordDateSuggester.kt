package com.gshanka.healthvault.ingestion

import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

object RecordDateSuggester {
    private val monthNames =
        "Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|" +
            "Jul(?:y)?|Aug(?:ust)?|Sep(?:t(?:ember)?)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?"

    private val candidatePattern =
        Regex(
            "\\b(?:" +
                "\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{4}|" +
                "\\d{4}[/.-]\\d{1,2}[/.-]\\d{1,2}|" +
                "\\d{1,2}\\s+(?:$monthNames)\\s+\\d{4}|" +
                "(?:$monthNames)\\s+\\d{1,2},?\\s+\\d{4}" +
                ")\\b",
            RegexOption.IGNORE_CASE,
        )

    private val numericFormatters =
        listOf("d/M/uuuu", "d-M-uuuu", "d.M.uuuu", "uuuu-M-d", "uuuu/M/d", "uuuu.M.d").map {
            DateTimeFormatter.ofPattern(it, Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)
        }

    private val textFormatters =
        listOf("d MMM uuuu", "d MMMM uuuu", "MMM d uuuu", "MMMM d uuuu").map {
            DateTimeFormatter.ofPattern(it, Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT)
        }

    fun suggestRecordDateEpoch(ocrText: String?): Long? {
        if (ocrText.isNullOrBlank()) return null
        for (match in candidatePattern.findAll(ocrText)) {
            val candidate = match.value.replace(",", "").replace(Regex("\\s+"), " ")
            for (formatter in numericFormatters + textFormatters) {
                val date = runCatching { LocalDate.parse(candidate, formatter) }.getOrNull() ?: continue
                return date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
            }
        }
        return null
    }
}
