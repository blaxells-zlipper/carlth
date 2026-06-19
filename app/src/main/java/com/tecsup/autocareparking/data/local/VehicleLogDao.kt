package com.tecsup.autocareparking.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleLogDao {
    @Query("SELECT * FROM vehicle_logs ORDER BY createdAt DESC")
    fun observeLogs(): Flow<List<VehicleLogEntity>>

    @Query("SELECT * FROM vehicle_logs WHERE id = :id LIMIT 1")
    fun observeLogById(id: Long): Flow<VehicleLogEntity?>

    @Query("SELECT COUNT(*) FROM vehicle_logs")
    suspend fun countLogs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: VehicleLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<VehicleLogEntity>)

    @Update
    suspend fun update(log: VehicleLogEntity)

    @Delete
    suspend fun delete(log: VehicleLogEntity)
}
