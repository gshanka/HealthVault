package com.gshanka.healthvault.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gshanka.healthvault.reminder.BatteryOptimizationPrompt

@Composable
fun BatteryOptimizationCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var visible by remember { mutableStateOf(BatteryOptimizationPrompt.isPromptNeeded(context)) }
    if (!visible) return

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Keep medication reminders reliable",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = "Your device may stop background alarms to save battery. " +
                    "Allow HealthVault to run without battery optimization so reminders are not delayed.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        context.startActivity(BatteryOptimizationPrompt.createSettingsIntent(context))
                    },
                ) {
                    Text("Allow")
                }
                TextButton(onClick = { visible = false }) {
                    Text("Not now")
                }
            }
        }
    }
}
