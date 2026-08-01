package com.example.dopaminelock.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppLimitDao {
    @Query("SELECT * FROM app_limits")
    fun getAllLimits(): Flow<List<AppLimit>>

    @Query("SELECT * FROM app_limits WHERE packageName = :packageName")
    suspend fun getLimitForApp(packageName: String): AppLimit?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLimit(limit: AppLimit)

    @Update
    suspend fun updateLimit(limit: AppLimit)

    @Delete
    suspend fun deleteLimit(limit: AppLimit)

    @Query("UPDATE app_limits SET usedTodaySeconds = usedTodaySeconds + 1 WHERE packageName = :packageName")
    suspend fun incrementUsedSeconds(packageName: String)

    @Query("UPDATE app_limits SET usedTodayMinutes = usedTodayMinutes + 1, usedTodaySeconds = 0 WHERE packageName = :packageName")
    suspend fun rolloverMinute(packageName: String)

    @Query("UPDATE app_limits SET usedTodayMinutes = 0, usedTodaySeconds = 0, extensionCountToday = 0, gracePassUsedToday = 0, isLockedUntilTomorrow = 0")
    suspend fun resetAllDailyLimits()

    @Insert
    suspend fun insertJournalEntry(entry: JournalEntry)
}