package com.example.dopaminelock.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_limits")
data class AppLimit(
    @PrimaryKey val packageName: String,
    val dailyLimitMinutes: Int,
    val sessionLimitMinutes: Int = 0,
    val usedTodayMinutes: Int = 0,
    val usedTodaySeconds: Int = 0,
    val lastUsedTimestamp: Long = 0,
    val extensionCountToday: Int = 0,
    val isEnabled: Boolean = true,
    val extensionExpiryTimestamp: Long = 0,
    val gracePassUsedToday: Boolean = false,
    val isLockedUntilTomorrow: Boolean = false
)