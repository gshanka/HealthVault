package com.gshanka.healthvault.reminder

object ReminderActions {
    const val REMINDER = "com.gshanka.healthvault.action.MEDICATION_REMINDER"
    const val TAKEN = "com.gshanka.healthvault.action.TAKEN"
    const val SNOOZE = "com.gshanka.healthvault.action.SNOOZE"

    const val EXTRA_SCHEDULE_ID = "schedule_id"
    const val EXTRA_TRIGGER_EPOCH = "trigger_epoch"
    const val EXTRA_MEDICINE_NAME = "medicine_name"
    const val EXTRA_DOSAGE = "dosage"

    const val SNOOZE_DURATION_MILLIS = 15 * 60 * 1000L
}
