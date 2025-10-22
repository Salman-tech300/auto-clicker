package com.example.autoclicker.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@Composable
fun AutoClickerSettingsDialog(
    onDismiss: () -> Unit,
    onSave: (interval: Int, unit: String, stopOption: String, countdown: String, loopCount: Int) -> Unit
) {
    var interval by remember { mutableStateOf("100") }
    var selectedUnit by remember { mutableStateOf("millisecond") }

    var selectedOption by remember { mutableStateOf("Unlimited") }
    var countdownTime by remember { mutableStateOf("00:05:00") }
    var loopCount by remember { mutableStateOf("100") }

    var unitExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Settings", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {

                // Script Interval
                Text("Script Interval", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = interval,
                        onValueChange = { interval = it },
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Box {
                        OutlinedButton(onClick = { unitExpanded = true }) {
                            Text(selectedUnit)
                        }
                        DropdownMenu(expanded = unitExpanded, onDismissRequest = { unitExpanded = false }) {
                            listOf("millisecond", "second").forEach {
                                DropdownMenuItem(
                                    text = { Text(it) },
                                    onClick = {
                                        selectedUnit = it
                                        unitExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Stop after", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(4.dp))

                // Unlimited
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedOption == "Unlimited",
                        onClick = { selectedOption = "Unlimited" }
                    )
                    Text(
                        "Unlimited Loop: Until the stop button is pressed",
                        modifier = Modifier.clickable { selectedOption = "Unlimited" }
                    )
                }

                // Countdown Timer
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedOption == "Timer",
                        onClick = { selectedOption = "Timer" }
                    )
                    Text(
                        "Countdown Timer",
                        modifier = Modifier.clickable { selectedOption = "Timer" }
                    )
                }
                if (selectedOption == "Timer") {
                    TextField(
                        value = countdownTime,
                        onValueChange = { countdownTime = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 36.dp),
                        singleLine = true
                    )
                }

                // Loop the script
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedOption == "Loop",
                        onClick = { selectedOption = "Loop" }
                    )
                    Text(
                        "Loop the script",
                        modifier = Modifier.clickable { selectedOption = "Loop" }
                    )
                }
                if (selectedOption == "Loop") {
                    Row(
                        modifier = Modifier.padding(start = 36.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = loopCount,
                            onValueChange = { loopCount = it },
                            modifier = Modifier.width(100.dp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("times")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    interval.toIntOrNull() ?: 100,
                    selectedUnit,
                    selectedOption,
                    countdownTime,
                    loopCount.toIntOrNull() ?: 100
                )
            }) {
                Text("Save", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF4CAF50))
            }
        }
    )
}
