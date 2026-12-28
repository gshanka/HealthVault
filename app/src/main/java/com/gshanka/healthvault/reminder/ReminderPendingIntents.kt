package com.gshanka.healthvault.reminder

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri

object ReminderPendingIntents {
    fun reminder(
        context: Context,
        scheduleId: Long,
        triggerEpoch: Long,
        medicineName: String,
        dosage: String?,
    ): PendingIntent = build(
        context,
        ReminderActions.REMINDER,
        scheduleId,
        triggerEpoch,
        medicineName,
        dosage,
    )

    fun action(
        context: Context,
        action: String,
        scheduleId: Long,
        triggerEpoch: Long,
        medicineName: String,
        dosage: String?,
    ): PendingIntent = build(context, action, scheduleId, triggerEpoch, medicineName, dosage)

    fun cancelAlias(context: Context, scheduleId: Long): PendingIntent = build(
        context,
        ReminderActions.REMINDER,
        scheduleId,
        0L,
        "",
        null,
    )

    private fun build(
        context: Context,
        action: String,
        scheduleId: Long,
        triggerEpoch: Long,
        medicineName: String,
        dosage: String?,
    ): PendingIntent {
        val intent = Intent(context, MedicationReminderReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("healthvault://reminder/$scheduleId"))
            .putExtra(ReminderActions.EXTRA_SCHEDULE_ID, scheduleId)
            .putExtra(ReminderActions.EXTRA_TRIGGER_EPOCH, triggerEpoch)
            .putExtra(ReminderActions.EXTRA_MEDICINE_NAME, medicineName)
            .putExtra(ReminderActions.EXTRA_DOSAGE, dosage)
        return PendingIntent.getBroadcast(
            context,
            scheduleId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
