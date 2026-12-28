package com.gshanka.healthvault.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MedicationReminderReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val scheduleId = intent.getLongExtra(ReminderActions.EXTRA_SCHEDULE_ID, -1L)
        if (scheduleId < 0) return
        when (intent.action) {
            ReminderActions.REMINDER -> {
                val entryPoint = EntryPointAccessors.fromApplication(context, ReminderEntryPoint::class.java)
                entryPoint.notifications().showReminder(
                    scheduleId = scheduleId,
                    medicineName = intent.getStringExtra(ReminderActions.EXTRA_MEDICINE_NAME).orEmpty(),
                    dosage = intent.getStringExtra(ReminderActions.EXTRA_DOSAGE),
                    triggerEpoch = intent.getLongExtra(ReminderActions.EXTRA_TRIGGER_EPOCH, 0L),
                )
            }
            ReminderActions.TAKEN, ReminderActions.SNOOZE -> {
                val pendingResult = goAsync()
                scope.launch {
                    val entryPoint = EntryPointAccessors.fromApplication(context, ReminderEntryPoint::class.java)
                    val scheduler = entryPoint.scheduler()
                    runCatching {
                        if (intent.action == ReminderActions.TAKEN) {
                            scheduler.reschedule(scheduleId)
                        } else {
                            scheduler.snooze(scheduleId)
                        }
                    }
                    entryPoint.notifications().cancel(scheduleId)
                    pendingResult.finish()
                }
            }
        }
    }
}
