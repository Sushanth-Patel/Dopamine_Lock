package com.example.dopaminelock.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dopaminelock.data.AppInfo
import com.example.dopaminelock.data.AppLimit
import com.example.dopaminelock.data.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AppSelectorViewModel(private val repository: AppRepository) : ViewModel() {

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps

    private val _appLimits = MutableStateFlow<Map<String, AppLimit>>(emptyMap())
    val appLimits: StateFlow<Map<String, AppLimit>> = _appLimits

    private val _isSettingsLocked = MutableStateFlow(true)
    val isSettingsLocked: StateFlow<Boolean> = _isSettingsLocked

    init {
        loadApps()
        observeLimits()
    }

    fun unlockSettings() {
        _isSettingsLocked.value = false
    }

    fun lockSettings() {
        _isSettingsLocked.value = true
    }

    private fun loadApps() {
        viewModelScope.launch {
            _installedApps.value = repository.getInstalledApps()
        }
    }

    private fun observeLimits() {
        viewModelScope.launch {
            repository.allLimits.collect { limits ->
                _appLimits.value = limits.associateBy { it.packageName }
            }
        }
    }

    fun setLimit(packageName: String, minutes: Int) {
        viewModelScope.launch {
            val currentLimit = repository.getLimitForApp(packageName)
            val newLimit = currentLimit?.copy(dailyLimitMinutes = minutes, isEnabled = true) 
                ?: AppLimit(packageName = packageName, dailyLimitMinutes = minutes, isEnabled = true)
            repository.saveLimit(newLimit)
        }
    }

    fun toggleAppRestriction(packageName: String, isEnabled: Boolean) {
        viewModelScope.launch {
            val currentLimit = repository.getLimitForApp(packageName)
            if (currentLimit != null) {
                val updatedLimit = if (!isEnabled) {
                    // Reset usage and limit when toggled OFF
                    currentLimit.copy(
                        isEnabled = false,
                        dailyLimitMinutes = 0,
                        usedTodayMinutes = 0,
                        usedTodaySeconds = 0,
                        extensionExpiryTimestamp = 0,
                        isLockedUntilTomorrow = false
                    )
                } else {
                    currentLimit.copy(isEnabled = true)
                }
                repository.saveLimit(updatedLimit)
            } else if (isEnabled) {
                // If enabling for the first time without a limit, set a default of 0m
                repository.saveLimit(AppLimit(packageName = packageName, dailyLimitMinutes = 0, isEnabled = true))
            }
        }
    }
}