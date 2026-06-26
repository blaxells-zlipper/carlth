package com.tecsup.autocareparking.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE id = 1")
    fun observeLastWeather(): Flow<WeatherCacheEntity?>

    @Query("SELECT COUNT(*) FROM weather_cache")
    suspend fun countWeather(): Int

    @Query("SELECT * FROM weather_cache WHERE id = 1")
    suspend fun getLastWeather(): WeatherCacheEntity?

    @Query("DELETE FROM weather_cache")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(weather: WeatherCacheEntity)
}
