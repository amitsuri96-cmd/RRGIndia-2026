package com.rrgindia.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rrgindia.app.data.AutoRefreshInterval

@Composable
fun SettingsDialog(
    darkMode: Boolean,
    autoRefreshInterval: AutoRefreshInterval,
    marketHoursOnly: Boolean,
    customFeedUrl: String,
    sourceLabel: String,
    onToggleDarkMode: () -> Unit,
    onSelectAutoRefresh: (AutoRefreshInterval) -> Unit,
    onToggleMarketHoursOnly: (Boolean) -> Unit,
    onSaveFeedUrl: (String) -> Unit,
    onSyncNow: () -> Unit,
    onDismiss: () -> Unit
) {
    var feedInput by remember(customFeedUrl) { mutableStateOf(customFeedUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("RRG India Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Dark Mode (TradingView style)", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text("AMOLED-friendly for S21 FE & Tab S9", fontSize = 11.sp)
                    }
                    Switch(checked = darkMode, onCheckedChange = { onToggleDarkMode() })
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Live Auto-Refresh Interval", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AutoRefreshInterval.entries.forEach { interval ->
                            FilterChip(
                                selected = autoRefreshInterval == interval,
                                onClick = { onSelectAutoRefresh(interval) },
                                label = { Text(interval.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Only during NSE hours", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        Text("9:15 AM – 3:30 PM IST (Mon–Fri)", fontSize = 11.sp)
                    }
                    Switch(checked = marketHoursOnly, onCheckedChange = onToggleMarketHoursOnly)
                }

                Text("Active Source: $sourceLabel", fontSize = 12.sp, fontWeight = FontWeight.Medium)

                OutlinedTextField(
                    value = feedInput,
                    onValueChange = { feedInput = it },
                    label = { Text("Live JSON Feed URL (optional)") },
                    placeholder = { Text("https://.../rrg-live.json") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "For rock-solid live updates across both S21 FE & Tab S9 without NSE Akamai limits, point to a cached backend JSON feed.",
                    fontSize = 11.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onSaveFeedUrl(feedInput)
                onSyncNow()
                onDismiss()
            }) { Text("Save & Sync") }
        },
        confirmButton = {
            TextButton(onClick = {
                onSaveFeedUrl(feedInput)
                onDismiss()
            }) { Text("Done") }
        }
    )
}
