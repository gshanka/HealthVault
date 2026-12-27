package com.gshanka.healthvault.di

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.gshanka.healthvault.data.local.AppDatabase
import com.gshanka.healthvault.data.local.dao.FamilyMemberDao
import com.gshanka.healthvault.data.local.dao.MedicalRecordDao
import com.gshanka.healthvault.data.local.dao.MedicationScheduleDao
import com.gshanka.healthvault.security.VaultKeyManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideVaultKeyManager(@ApplicationContext context: Context): VaultKeyManager =
        VaultKeyManager(context)

    @Provides
    @Singleton
    fun provideSqlCipherFactory(vaultKeyManager: VaultKeyManager): SupportSQLiteOpenHelper.Factory {
        System.loadLibrary("sqlcipher")
        return SupportOpenHelperFactory(vaultKeyManager.getOrCreatePassphrase())
    }

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context,
        factory: SupportSQLiteOpenHelper.Factory
    ): AppDatabase = Room.databaseBuilder(
        context,
        AppDatabase::class.java,
        DATABASE_NAME
    )
        .openHelperFactory(factory)
        .build()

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

    private const val DATABASE_NAME = "healthvault.db"
}
