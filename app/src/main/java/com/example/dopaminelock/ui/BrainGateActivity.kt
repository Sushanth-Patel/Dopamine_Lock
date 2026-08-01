package com.example.dopaminelock.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopaminelock.data.AppDatabase
import com.example.dopaminelock.ui.theme.DopamineLockTheme
import kotlinx.coroutines.launch
import kotlin.random.Random

class BrainGateActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageName = intent.getStringExtra("PACKAGE_NAME") ?: return

        setContent {
            var isVerified by remember { mutableStateOf(false) }
            
            DopamineLockTheme {
                if (!isVerified) {
                    SimpleMathGateScreen(
                        onSuccess = { isVerified = true },
                        onCancel = { finish() }
                    )
                } else {
                    LimitSetupDialog(
                        onConfirm = { minutes ->
                            resetUsageAndRedirect(packageName, minutes)
                        },
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }

    private fun resetUsageAndRedirect(packageName: String, newMinutes: Int) {
        val database = AppDatabase.getDatabase(this)
        val scope = kotlinx.coroutines.MainScope()
        scope.launch {
            val limit = database.appLimitDao().getLimitForApp(packageName)
            if (limit != null) {
                val newLimit = limit.copy(
                    dailyLimitMinutes = newMinutes,
                    usedTodayMinutes = 0,
                    usedTodaySeconds = 0,
                    extensionExpiryTimestamp = 0,
                    isLockedUntilTomorrow = false
                )
                database.appLimitDao().updateLimit(newLimit)
            }
            
            // Redirect back to the restricted app
            try {
                val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                if (launchIntent != null) {
                    startActivity(launchIntent)
                }
            } catch (e: Exception) {
                // Fail silently
            }
            
            finish()
        }
    }
}

@Composable
fun LimitSetupDialog(onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Configure Access Limit", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Enter session duration (minutes):", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 4) text = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.toIntOrNull() ?: 0) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Apply and Resume")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SimpleMathGateScreen(onSuccess: () -> Unit, onCancel: () -> Unit) {
    val problem = remember { generateMathProblem() }
    var answer by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Calculate,
                    contentDescription = null,
                    modifier = Modifier.padding(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Verification Required",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Solve the equation to restore access.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Text(
                text = problem.first,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = 4.sp
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            OutlinedTextField(
                value = answer,
                onValueChange = { 
                    answer = it 
                    isError = false
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                ),
                placeholder = { 
                    Text(
                        "Result", 
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    ) 
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = isError,
                shape = RoundedCornerShape(12.dp)
            )

            if (isError) {
                Text(
                    text = "Incorrect result. Please re-calculate.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(64.dp))
            
            Button(
                onClick = {
                    if (answer.trim() == problem.second) {
                        onSuccess()
                    } else {
                        isError = true
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Verify", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            TextButton(onClick = onCancel) {
                Text("Abort", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f))
            }
        }
    }
}

private fun generateMathProblem(): Pair<String, String> {
    val a = Random.nextInt(1, 20)
    val b = Random.nextInt(1, 20)
    val isAddition = Random.nextBoolean()
    
    return if (isAddition) {
        "$a + $b" to (a + b).toString()
    } else {
        val large = maxOf(a, b)
        val small = minOf(a, b)
        "$large - $small" to (large - small).toString()
    }
}
