package com.example.autoclicker.presentation

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.autoclicker.presentation.utils.sharingValues

@Composable
fun ScriptScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        AutoClickerScreen()
    }
}

@Composable
fun AutoClickerScreen() {
    val context = LocalContext.current

    var appNameText by remember { mutableStateOf("") }
    var keyWord by remember { mutableStateOf("") }
    var developerNameText by remember { mutableStateOf("") }
    var sliderValue by remember { mutableStateOf(sharingValues.delayMillis.toFloat()) }

    val sliderRange = 1f..60000f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Enter KeyWord:", style = MaterialTheme.typography.labelLarge)

        TextField(
            value = keyWord,
            onValueChange = { keyWord = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            placeholder = { Text("Temple") }
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text("Enter App Name:", style = MaterialTheme.typography.labelLarge)

        TextField(
            value = appNameText,
            onValueChange = { appNameText = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            placeholder = { Text("Temple Run") }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text("Enter Developer Name:", style = MaterialTheme.typography.labelLarge)

        TextField(
            value = developerNameText,
            onValueChange = { developerNameText = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            placeholder = { Text("Imangi Studios") }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text("Set Time Interval: ${sliderValue.toInt()} ms", style = MaterialTheme.typography.labelLarge)

        Slider(
            value = sliderValue,
            onValueChange = {
                sliderValue = it
                sharingValues.delayMillis = it.toLong()
                Log.d("AutoClickerScreen", "Delay set to ${sharingValues.delayMillis}ms")
            },
            valueRange = sliderRange,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = {
            if (appNameText.isBlank() || developerNameText.isBlank()) {
                Log.w("AutoClickerScreen", "❗ App or Developer name is empty")
                return@Button
            }

            val intent = context.packageManager.getLaunchIntentForPackage("com.android.vending")
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)

                val clickIntent = Intent("AUTO_CLICK_SEARCH_RESULT").apply {
                    setPackage(context.packageName) // ✅ Explicit intent
                    putExtra("KeyWord", keyWord.trim())
                    putExtra("appTitle", appNameText.trim())
                    putExtra("developerName", developerNameText.trim())
                }
                context.sendBroadcast(clickIntent)

            } else {
                // fallback if Play Store not available
                val fallback = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store")
                )
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            }
        }) {
            Text("Auto Search & Install & Open")
        }
    }
}
