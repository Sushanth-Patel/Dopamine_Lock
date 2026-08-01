package com.example.dopaminelock.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.dopaminelock.data.AppDatabase
import com.example.dopaminelock.data.JournalEntry
import com.example.dopaminelock.ui.theme.DopamineLockTheme
import kotlinx.coroutines.launch

class JournalActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageName = intent.getStringExtra("PACKAGE_NAME") ?: ""

        setContent {
            DopamineLockTheme {
                JournalScreen(
                    packageName = packageName,
                    onSave = { text ->
                        saveEntry(packageName, text)
                        finish()
                    }
                )
            }
        }
    }

    private fun saveEntry(packageName: String, text: String) {
        val database = AppDatabase.getDatabase(this)
        val scope = kotlinx.coroutines.MainScope()
        scope.launch {
            database.appLimitDao().insertJournalEntry(JournalEntry(packageName = packageName, text = text))
        }
    }
}

@Composable
fun JournalScreen(packageName: String, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("What did you want to do in $packageName?", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))
        TextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth().height(150.dp),
            placeholder = { Text("Write your thoughts...") }
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { onSave(text) }) {
            Text("Save")
        }
    }
}