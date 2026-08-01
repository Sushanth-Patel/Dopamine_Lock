package com.example.dopaminelock

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopaminelock.data.AppDatabase
import com.example.dopaminelock.data.AppRepository
import com.example.dopaminelock.ui.AppSelectorScreen
import com.example.dopaminelock.ui.AppSelectorViewModel
import com.example.dopaminelock.ui.theme.DopamineLockTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        enableEdgeToEdge()
        setContent {
            DopamineLockTheme {
                val context = LocalContext.current
                val database = remember { AppDatabase.getDatabase(context) }
                val repository = remember { AppRepository(context, database.appLimitDao()) }
                val viewModel = remember { AppSelectorViewModel(repository) }

                var hasUsageStatsPermission by remember { mutableStateOf(hasUsageStatsPermission(context)) }
                var isAccessibilityEnabled by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }
                var hasNotificationPermission by remember { 
                    mutableStateOf(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            androidx.core.content.ContextCompat.checkSelfPermission(
                                context, android.Manifest.permission.POST_NOTIFICATIONS
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        } else true
                    )
                }

                val sharedPrefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }
                var isSetupComplete by remember { mutableStateOf(sharedPrefs.getBoolean("setup_complete", false)) }

                val notificationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    hasNotificationPermission = isGranted
                }

                // Continuous check when app enters foreground
                DisposableEffect(Unit) {
                    val lifecycleObserver = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            hasUsageStatsPermission = hasUsageStatsPermission(context)
                            isAccessibilityEnabled = isAccessibilityServiceEnabled(context)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                hasNotificationPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                    context, android.Manifest.permission.POST_NOTIFICATIONS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            }
                        }
                    }
                    val lifecycle = this@MainActivity.lifecycle
                    lifecycle.addObserver(lifecycleObserver)
                    onDispose {
                        lifecycle.removeObserver(lifecycleObserver)
                    }
                }

                if (!isSetupComplete && (!hasUsageStatsPermission || !isAccessibilityEnabled || !hasNotificationPermission)) {
                    ProfessionalPermissionScreen(
                        hasUsageStats = hasUsageStatsPermission,
                        isAccessibilityEnabled = isAccessibilityEnabled,
                        hasNotificationPermission = hasNotificationPermission,
                        onGrantUsageStats = {
                            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        },
                        onGrantAccessibility = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        onGrantNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRefresh = {
                            hasUsageStatsPermission = hasUsageStatsPermission(context)
                            isAccessibilityEnabled = isAccessibilityServiceEnabled(context)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                hasNotificationPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                    context, android.Manifest.permission.POST_NOTIFICATIONS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            }
                            
                            if (hasUsageStatsPermission && isAccessibilityEnabled && hasNotificationPermission) {
                                sharedPrefs.edit().putBoolean("setup_complete", true).apply()
                                isSetupComplete = true
                            }
                        }
                    )
                } else {
                    AppSelectorScreen(viewModel = viewModel)
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "focus_alerts",
                "Focus Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for app limits"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedService = "${context.packageName}/${com.example.dopaminelock.service.AppTrackerService::class.java.name}"
        val enabledServices = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        
        if (enabledServices.isNullOrEmpty()) return false
        
        val colonSplitter = android.text.TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)
        while (colonSplitter.hasNext()) {
            val componentName = colonSplitter.next()
            if (componentName.equals(expectedService, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}

@Composable
fun ProfessionalPermissionScreen(
    hasUsageStats: Boolean,
    isAccessibilityEnabled: Boolean,
    hasNotificationPermission: Boolean,
    onGrantUsageStats: () -> Unit,
    onGrantAccessibility: () -> Unit,
    onGrantNotifications: () -> Unit,
    onRefresh: () -> Unit
) {
    val bgGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFF1A1A2E), Color(0xFF16213E))
    )

    Box(modifier = Modifier.fillMaxSize().background(bgGradient)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = Color(0xFF00D2FF)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "System Authorization",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "To preserve your focus and enforce boundaries, this utility requires high-level system access.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                lineHeight = 24.sp
            )
            
            Spacer(modifier = Modifier.height(48.dp))

            PermissionCard(
                title = "Usage Analytics",
                description = "Enables real-time monitoring of application foreground time.",
                isGranted = hasUsageStats,
                onGrant = onGrantUsageStats
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            PermissionCard(
                title = "Accessibility Protocol",
                description = "Required to instantly detect and restrict access to limited applications.",
                isGranted = isAccessibilityEnabled,
                onGrant = onGrantAccessibility
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Spacer(modifier = Modifier.height(16.dp))
                PermissionCard(
                    title = "Priority Alerts",
                    description = "Needed to send instant notifications when focus time is over.",
                    isGranted = hasNotificationPermission,
                    onGrant = onGrantNotifications
                )
            }

            Spacer(modifier = Modifier.height(64.dp))
            
            Button(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE94560))
            ) {
                Text("Verify Permissions", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PermissionCard(title: String, description: String, isGranted: Boolean, onGrant: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (isGranted) Color(0xFF0F3460).copy(alpha = 0.8f) else Color(0xFF0F3460).copy(alpha = 0.4f),
        border = if (isGranted) null else androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isGranted) Color(0xFF00D2FF) else Color.White
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }
            
            if (isGranted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF00D2FF)
                )
            } else {
                TextButton(onClick = onGrant) {
                    Text("Authorize", color = Color(0xFFE94560), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
