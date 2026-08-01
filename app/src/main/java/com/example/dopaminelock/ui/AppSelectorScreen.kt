package com.example.dopaminelock.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.dopaminelock.data.AppInfo
import com.example.dopaminelock.data.AppLimit

@Composable
fun AppSelectorScreen(viewModel: AppSelectorViewModel) {
    val apps by viewModel.installedApps.collectAsState()
    val limits by viewModel.appLimits.collectAsState()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(apps) { app ->
                AppItemPremium(
                    app = app,
                    limit = limits[app.packageName],
                    onLimitChange = { minutes -> viewModel.setLimit(app.packageName, minutes) },
                    onToggle = { isEnabled -> viewModel.toggleAppRestriction(app.packageName, isEnabled) }
                )
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Created by Sushanth Patel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "sushanthpatel32@gmail.com",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AppItemPremium(app: AppInfo, limit: AppLimit?, onLimitChange: (Int) -> Unit, onToggle: (Boolean) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    val isEnabled = limit?.isEnabled ?: false
    
    // Automatically show dialog when toggled ON if no limit exists
    LaunchedEffect(isEnabled) {
        if (isEnabled && (limit?.dailyLimitMinutes ?: 0) == 0) {
            showDialog = true
        }
    }
    val progress = if (limit != null && limit.dailyLimitMinutes > 0) {
        val totalSeconds = limit.dailyLimitMinutes * 60
        val usedSeconds = (limit.usedTodayMinutes * 60) + limit.usedTodaySeconds
        usedSeconds.toFloat() / totalSeconds.toFloat()
    } else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (isEnabled) showDialog = true },
        shape = RoundedCornerShape(12.dp),
        color = if (isEnabled) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Color.Transparent,
        border = if (isEnabled) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                bitmap = app.icon.toBitmap().asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    maxLines = 1
                )
                
                if (limit != null && isEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(2.dp)
                            .clip(CircleShape),
                        color = if (progress >= 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${limit.usedTodayMinutes}m / ${limit.dailyLimitMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF34C759),
                    uncheckedThumbColor = Color.Gray,
                    uncheckedTrackColor = Color.LightGray.copy(alpha = 0.2f)
                ),
                modifier = Modifier.scale(0.7f)
            )
        }
    }

    if (showDialog) {
        LimitDialogPremium(
            currentLimit = limit?.dailyLimitMinutes ?: 0,
            onDismiss = { showDialog = false },
            onConfirm = { minutes ->
                onLimitChange(minutes)
                showDialog = false
            }
        )
    }
}

@Composable
fun LimitDialogPremium(currentLimit: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var text by remember { mutableStateOf(if (currentLimit > 0) currentLimit.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Configure Access Limit", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Enter maximum allowed duration (minutes):", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 4) text = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.toIntOrNull() ?: 0) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
