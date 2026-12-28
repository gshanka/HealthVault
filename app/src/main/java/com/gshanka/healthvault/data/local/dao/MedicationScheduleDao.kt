package com.gshanka.healthvault.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gshanka.healthvault.data.local.entity.MedicationSchedule
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationScheduleDao {
    @Query("SELECT * FROM medication_schedules ORDER BY startDateEpoch DESC")
    fun observeAll(): Flow<List<MedicationSchedule>>

    @Query("SELECT * FROM medication_schedules WHERE memberId = :memberId ORDER BY startDateEpoch DESC")
    fun observeByMember(memberId: Long): Flow<List<MedicationSchedule>>

    @Query(
        "SELECT * FROM medication_schedules " +
            "WHERE memberId = :memberId AND isActive = 1 " +
            "ORDER BY startDateEpoch DESC"
    )
    fun observeActiveByMember(memberId: Long): Flow<List<MedicationSchedule>>

    @Query("SELECT * FROM medication_schedules WHERE isActive = 1 ORDER BY startDateEpoch DESC")
    suspend fun getActiveAll(): List<MedicationSchedule>

    @Query("SELECT * FROM medication_schedules WHERE id = :id")
    suspend fun getById(id: Long): MedicationSchedule?

    @Insert
    suspend fun insert(schedule: MedicationSchedule): Long

    @Update
    suspend fun update(schedule: MedicationSchedule)

    @Delete
    suspend fun delete(schedule: MedicationSchedule)

    @Query("UPDATE medication_schedules SET isActive = 0 WHERE id = :id")
    suspend fun deactivate(id: Long)

    @Query("UPDATE medication_schedules SET isActive = 1 WHERE id = :id")
    suspend fun activate(id: Long)

    @Query("DELETE FROM medication_schedules WHERE memberId = :memberId")
    suspend fun deleteByMember(memberId: Long)
}
