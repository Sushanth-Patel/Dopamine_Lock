package com.example.dopaminelock.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dopaminelock.ui.theme.DopamineLockTheme
import kotlinx.coroutines.delay

class UrgeSurfingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageName = intent.getStringExtra("PACKAGE_NAME") ?: ""
        setContent {
            DopamineLockTheme {
                UrgeSurfingScreen(
                    onFinish = {
                        val journalIntent = Intent(this, JournalActivity::class.java).apply {
                            putExtra("PACKAGE_NAME", packageName)
                        }
                        startActivity(journalIntent)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun UrgeSurfingScreen(onFinish: () -> Unit) {
    var timeLeft by remember { mutableIntStateOf(60) }
    val cues = listOf(
        "Notice the urge...",
        "It's just a sensation.",
        "Watch it rise and fall.",
        "Stay with the breath."
    )
    var currentCueIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (timeLeft > 0) {
            delay(1000)
            timeLeft--
            if (timeLeft % 15 == 0) {
                currentCueIndex = (currentCueIndex + 1) % cues.size
            }
        }
        onFinish()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    
    // Smooth inhale/exhale
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = cues[currentCueIndex],
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(80.dp))
            
            Box(
                modifier = Modifier
                    .size(240.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background pulse
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(scale * 1.1f)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape)
                )
                
                // Main circle
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .scale(scale)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                )
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (scale > 1f) "Exhale" else "Inhale",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(80.dp))
            
            Text(
                text = "$timeLeft",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "seconds remaining",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}