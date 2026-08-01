package com.example.dopaminelock.service

import android.accessibilityservice.AccessibilityService
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.app.NotificationCompat
import com.example.dopaminelock.R
import com.example.dopaminelock.data.AppDatabase
import com.example.dopaminelock.ui.OverlayActivity
import kotlinx.coroutines.*
import java.util.Calendar

class AppTrackerService : AccessibilityService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var currentForegroundApp: String? = null
    private var trackingJob: Job? = null
    private var lastCheckDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    
    private lateinit var database: AppDatabase
    private lateinit var notificationManager: NotificationManager
    private lateinit var audioManager: AudioManager
    
    companion object {
        private const val CHANNEL_ID = "focus_alerts"
        private const val STATUS_CHANNEL_ID = "service_status"
        private const val NOTIFICATION_ID = 1001
        private const val STATUS_NOTIFICATION_ID = 1000
    }

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        createNotificationChannels()
        startForegroundService()
        Log.d("AppTrackerService", "Service Created")
    }

    private fun createNotificationChannels() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val focusChannel = NotificationChannel(
                CHANNEL_ID,
                "Focus Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for app limits"
            }
            
            val statusChannel = NotificationChannel(
                STATUS_CHANNEL_ID,
                "Service Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Indicates that Screen Limit is monitoring"
            }
            
            notificationManager.createNotificationChannel(focusChannel)
            notificationManager.createNotificationChannel(statusChannel)
        }
    }

    private fun startForegroundService() {
        val intent = Intent(this, com.example.dopaminelock.MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, STATUS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Screen Limit Active")
            .setContentText("Monitoring application usage.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()

        startForeground(STATUS_NOTIFICATION_ID, notification)
    }

    private fun stopAllMedia() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener { }
                .build()
            audioManager.requestAudioFocus(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
        
        val downEvent = Intent(Intent.ACTION_MEDIA_BUTTON)
        downEvent.putExtra(Intent.EXTRA_KEY_EVENT, android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_MEDIA_PAUSE))
        sendOrderedBroadcast(downEvent, null)
        
        val upEvent = Intent(Intent.ACTION_MEDIA_BUTTON)
        upEvent.putExtra(Intent.EXTRA_KEY_EVENT, android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_MEDIA_PAUSE))
        sendOrderedBroadcast(upEvent, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        checkMidnightReset()
        
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                val packageName = event.packageName?.toString()
                if (packageName != null && packageName != currentForegroundApp) {
                    if (packageName != "com.android.systemui" && !packageName.contains("launcher")) {
                        currentForegroundApp = packageName
                        checkAndBlockImmediate(packageName)
                        restartTracking(packageName)
                    }
                }
            }
        }
    }

    private fun checkAndBlockImmediate(packageName: String) {
        serviceScope.launch {
            val limit = database.appLimitDao().getLimitForApp(packageName)
            if (limit != null && limit.isEnabled) {
                val isExtended = System.currentTimeMillis() < limit.extensionExpiryTimestamp
                val isLocked = limit.isLockedUntilTomorrow
                
                if (isLocked || (limit.usedTodayMinutes >= limit.dailyLimitMinutes && !isExtended)) {
                    withContext(Dispatchers.Main) {
                        stopAllMedia()
                        // Ensure app is minimized and PIP is interrupted
                        performGlobalAction(GLOBAL_ACTION_HOME)
                        delay(200)
                        launchOverlay(packageName)
                        // Launch again to ensure dominance
                        delay(300)
                        launchOverlay(packageName)
                    }
                }
            }
        }
    }

    private fun restartTracking(packageName: String) {
        trackingJob?.cancel()
        trackingJob = serviceScope.launch {
            while (isActive && currentForegroundApp == packageName) {
                val limit = database.appLimitDao().getLimitForApp(packageName)
                if (limit != null && limit.isEnabled) {
                    val isExtended = System.currentTimeMillis() < limit.extensionExpiryTimestamp
                    val isLocked = limit.isLockedUntilTomorrow

                    if (isLocked || (limit.usedTodayMinutes >= limit.dailyLimitMinutes && !isExtended)) {
                        withContext(Dispatchers.Main) {
                            stopAllMedia()
                            performGlobalAction(GLOBAL_ACTION_HOME)
                            delay(200)
                            launchOverlay(packageName)
                        }
                        break
                    }
                    
                    delay(1000)
                    
                    if (currentForegroundApp == packageName) {
                        val currentLimit = database.appLimitDao().getLimitForApp(packageName) ?: continue
                        if (currentLimit.usedTodaySeconds >= 59) {
                            database.appLimitDao().rolloverMinute(packageName)
                        } else {
                            database.appLimitDao().incrementUsedSeconds(packageName)
                        }
                    }
                } else {
                    delay(2000)
                }
            }
        }
    }

    private fun launchOverlay(packageName: String) {
        val intent = Intent(this, OverlayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
            putExtra("PACKAGE_NAME", packageName)
        }
        startActivity(intent)
    }

    private fun checkMidnightReset() {
        val currentDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        if (currentDay != lastCheckDay) {
            lastCheckDay = currentDay
            serviceScope.launch {
                database.appLimitDao().resetAllDailyLimits()
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
