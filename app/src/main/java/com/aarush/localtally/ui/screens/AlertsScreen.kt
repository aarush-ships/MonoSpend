package com.aarush.localtally.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aarush.localtally.ui.LocalTallyViewModel
import com.aarush.localtally.ui.components.InsetGroupedCard
import com.aarush.localtally.ui.components.InsetHairlineDivider
import com.aarush.localtally.ui.theme.LocalMonoColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlertsScreen(viewModel: LocalTallyViewModel) {
    val mono = LocalMonoColors.current
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val muteRules by viewModel.muteRules.collectAsStateWithLifecycle()
    val query by viewModel.alertQuery.collectAsStateWithLifecycle()

    var segment by remember { mutableIntStateOf(0) } // 0 = History, 1 = Muted Rules
    var showNewRuleDialog by remember { mutableStateOf(false) }
    val timeFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Alerts",
                    style = MaterialTheme.typography.headlineMedium,
                    color = mono.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (segment == 1) {
                    IconButton(onClick = { showNewRuleDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = "New mute rule", tint = mono.inkPrimary)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = segment == 0, onClick = { segment = 0 }, label = { Text("History (${alerts.size})") })
                FilterChip(selected = segment == 1, onClick = { segment = 1 }, label = { Text("Muted Rules (${muteRules.size})") })
            }
        }

        if (segment == 0) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { viewModel.setAlertSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Instant FTS search across past notifications") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (alerts.isEmpty()) {
                item {
                    InsetGroupedCard {
                        Text(
                            text = "No logged notifications yet. Non-sensitive notifications appear here with instant full-text search.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                item {
                    InsetGroupedCard {
                        alerts.forEachIndexed { idx, alert ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(alert.appLabel, style = MaterialTheme.typography.titleMedium, color = mono.inkPrimary)
                                        Spacer(Modifier.weight(1f))
                                        Text(timeFmt.format(Date(alert.timestampMs)), style = MaterialTheme.typography.labelMedium, color = mono.inkSecondary)
                                    }
                                    if (alert.title.isNotBlank()) {
                                        Text(alert.title, style = MaterialTheme.typography.bodyMedium, color = mono.inkPrimary)
                                    }
                                    if (alert.body.isNotBlank()) {
                                        Text(alert.body, style = MaterialTheme.typography.bodyMedium, color = mono.inkSecondary, maxLines = 3)
                                    }
                                }
                                Column {
                                    IconButton(onClick = { viewModel.toggleStarAlert(alert) }) {
                                        Icon(
                                            imageVector = if (alert.isStarred) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Star alert",
                                            tint = mono.inkPrimary
                                        )
                                    }
                                    IconButton(onClick = {
                                        viewModel.addMuteRule(alert.packageName, alert.appLabel, "")
                                    }) {
                                        Icon(Icons.Outlined.Block, contentDescription = "Mute sender", tint = mono.inkSecondary)
                                    }
                                }
                            }
                            if (idx < alerts.lastIndex) InsetHairlineDivider(startIndentDp = 16)
                        }
                    }
                }
            }
        } else {
            if (muteRules.isEmpty()) {
                item {
                    InsetGroupedCard {
                        Text(
                            text = "No custom mute rules yet. Tap + or tap the block icon on any noisy alert to auto-dismiss future spam.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                item {
                    InsetGroupedCard {
                        muteRules.forEachIndexed { idx, rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (rule.keyword.isBlank()) "Mute all from ${rule.appLabel}" else "${rule.appLabel}: \"${rule.keyword}\"",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = mono.inkPrimary
                                    )
                                    Text(
                                        text = "Auto-dismissed ${rule.dismissedCount}×",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = mono.inkSecondary
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteMuteRule(rule.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete rule", tint = mono.dangerAccent)
                                }
                            }
                            if (idx < muteRules.lastIndex) InsetHairlineDivider(startIndentDp = 16)
                        }
                    }
                }
            }
        }
    }

    if (showNewRuleDialog) {
        var appName by remember { mutableStateOf("Any App") }
        var keyword by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewRuleDialog = false },
            title = { Text("New Promo Mute Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        label = { Text("Keyword to auto-dismiss (e.g. Pre-approved)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = appName,
                        onValueChange = { appName = it },
                        label = { Text("Label") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (keyword.isNotBlank()) {
                        viewModel.addMuteRule("*", appName.ifBlank { "Any App" }, keyword)
                        showNewRuleDialog = false
                    }
                }) { Text("Save Rule") }
            },
            dismissButton = {
                TextButton(onClick = { showNewRuleDialog = false }) { Text("Cancel") }
            }
        )
    }
}
