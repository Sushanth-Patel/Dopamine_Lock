package com.example.dopaminelock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.dopaminelock.service.AppTrackerService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("BootReceiver", "Device boot completed. Checking service state.")
            // Accessibility Service is managed by the OS, but we can nudge 
            // any foreground components if necessary. 
            // The AccessibilityService will restart automatically if enabled.
        }
    }
}
