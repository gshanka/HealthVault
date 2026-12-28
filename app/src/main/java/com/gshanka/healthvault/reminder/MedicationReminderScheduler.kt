package com.gshanka.healthvault.reminder

import android.app.AlarmManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.gshanka.healthvault.data.local.dao.MedicationScheduleDao
import com.gshanka.healthvault.data.local.entity.MedicationSchedule
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MedicationReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val medicationScheduleDao: MedicationScheduleDao,
) {
    suspend fun rescheduleAll() {
        medicationScheduleDao.getActiveAll().forEach { schedule ->
            reschedule(schedule)
        }
    }

    suspend fun reschedule(scheduleId: Long) {
        val schedule = medicationScheduleDao.getById(scheduleId) ?: return
        reschedule(schedule)
    }

    suspend fun snooze(scheduleId: Long) {
        val schedule = medicationScheduleDao.getById(scheduleId) ?: return
        schedule(schedule, System.currentTimeMillis() + ReminderActions.SNOOZE_DURATION_MILLIS)
    }

    fun schedule(schedule: MedicationSchedule, triggerEpoch: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerEpoch,
            ReminderPendingIntents.reminder(
                context = context,
                scheduleId = schedule.id,
                triggerEpoch = triggerEpoch,
                medicineName = schedule.medicineName,
                dosage = schedule.dosage,
            ),
        )
    }

    fun cancel(scheduleId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(ReminderPendingIntents.cancelAlias(context, scheduleId))
    }

    private suspend fun reschedule(schedule: MedicationSchedule) {
        if (!schedule.isActive) {
            cancel(schedule.id)
            return
        }
        val triggerEpoch = ReminderTimeCalculator.nextTriggerEpoch(
            frequencyMinutes = ReminderFrequencyParser.parse(schedule.frequencyTimesJson),
            startDateEpoch = schedule.startDateEpoch,
            endDateEpoch = schedule.endDateEpoch,
            nowEpoch = System.currentTimeMillis(),
        )
        if (triggerEpoch != null) {
            schedule(schedule, triggerEpoch)
        } else {
            cancel(schedule.id)
        }
    }
}
