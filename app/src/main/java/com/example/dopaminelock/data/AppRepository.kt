package com.example.dopaminelock.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import kotlinx.coroutines.flow.Flow

class AppRepository(private val context: Context, private val appLimitDao: AppLimitDao) {

    val allLimits: Flow<List<AppLimit>> = appLimitDao.getAllLimits()

    fun getInstalledApps(): List<AppInfo> {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val myPackage = context.packageName
        
        return apps.filter { 
            (it.flags and ApplicationInfo.FLAG_SYSTEM == 0 || it.packageName == "com.google.android.youtube") && 
            it.packageName != myPackage 
        }
            .map {
                AppInfo(
                    name = it.loadLabel(pm).toString(),
                    packageName = it.packageName,
                    icon = it.loadIcon(pm)
                )
            }.sortedBy { it.name }
    }

    suspend fun saveLimit(limit: AppLimit) {
        appLimitDao.insertLimit(limit)
    }

    suspend fun getLimitForApp(packageName: String): AppLimit? {
        return appLimitDao.getLimitForApp(packageName)
    }
}

data class AppInfo(
    val name: String,
    val packageName: String,
    val icon: android.graphics.drawable.Drawable
)