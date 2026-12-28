package com.gshanka.healthvault.reminder

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderEntryPoint {
    fun scheduler(): MedicationReminderScheduler

    fun notifications(): MedicationNotificationManager
}
