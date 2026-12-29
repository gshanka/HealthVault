package com.gshanka.healthvault.di

import android.content.Context
import androidx.room.Room
import com.gshanka.healthvault.data.local.AppDatabase
import com.gshanka.healthvault.data.local.dao.FamilyMemberDao
import com.gshanka.healthvault.data.local.dao.MedicalRecordDao
import com.gshanka.healthvault.data.local.dao.MedicationScheduleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [DatabaseModule::class],
)
object TestDatabaseModule {
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

    @Provides
    @Singleton
    fun provideFamilyMemberDao(database: AppDatabase): FamilyMemberDao = database.familyMemberDao()

    @Provides
    @Singleton
    fun provideMedicalRecordDao(database: AppDatabase): MedicalRecordDao = database.medicalRecordDao()

    @Provides
    @Singleton
    fun provideMedicationScheduleDao(database: AppDatabase): MedicationScheduleDao =
        database.medicationScheduleDao()
}
