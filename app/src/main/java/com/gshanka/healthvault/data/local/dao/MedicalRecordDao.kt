package com.gshanka.healthvault.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gshanka.healthvault.data.local.entity.MedicalRecord
import com.gshanka.healthvault.data.local.entity.MedicalRecordCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicalRecordDao {
    @Query("SELECT * FROM medical_records ORDER BY recordDateEpoch DESC")
    fun observeAll(): Flow<List<MedicalRecord>>

    @Query("SELECT * FROM medical_records WHERE memberId = :memberId ORDER BY recordDateEpoch DESC")
    fun observeByMember(memberId: Long): Flow<List<MedicalRecord>>

    @Query(
        "SELECT * FROM medical_records " +
            "WHERE memberId = :memberId AND category = :category " +
            "ORDER BY recordDateEpoch DESC"
    )
    fun observeByMemberAndCategory(
        memberId: Long,
        category: MedicalRecordCategory
    ): Flow<List<MedicalRecord>>

    @Query("SELECT * FROM medical_records WHERE id = :id")
    suspend fun getById(id: Long): MedicalRecord?

    @Insert
    suspend fun insert(record: MedicalRecord): Long

    @Insert
    suspend fun insertAll(records: List<MedicalRecord>)

    @Update
    suspend fun update(record: MedicalRecord)

    @Delete
    suspend fun delete(record: MedicalRecord)

    @Query("DELETE FROM medical_records WHERE memberId = :memberId")
    suspend fun deleteByMember(memberId: Long)
}
