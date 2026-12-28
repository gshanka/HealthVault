package com.gshanka.healthvault.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.gshanka.healthvault.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MedicationNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun showReminder(
        scheduleId: Long,
        medicineName: String,
        dosage: String?,
        triggerEpoch: Long,
    ) {
        createChannel()
        val takenIntent = ReminderPendingIntents.action(
            context, ReminderActions.TAKEN, scheduleId, triggerEpoch, medicineName, dosage,
        )
        val snoozeIntent = ReminderPendingIntents.action(
            context, ReminderActions.SNOOZE, scheduleId, triggerEpoch, medicineName, dosage,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_medication_reminder)
            .setContentTitle("Medication reminder")
            .setContentText(
                if (dosage.isNullOrBlank()) medicineName else "$medicineName - $dosage"
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .addAction(0, "Taken", takenIntent)
            .addAction(0, "Snooze 15m", snoozeIntent)
            .build()
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.notify(scheduleId.toInt(), notification)
        }
    }

    fun cancel(scheduleId: Long) {
        context.getSystemService(NotificationManager::class.java)?.cancel(scheduleId.toInt())
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Medication reminders",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Reminders for active medication schedules"
            enableVibration(true)
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "medication_reminders"
    }
}
