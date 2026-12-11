package com.aarush.localtally.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aarush.localtally.data.AppCurrency
import com.aarush.localtally.data.AppearanceMode
import com.aarush.localtally.ui.LocalTallyViewModel
import com.aarush.localtally.ui.components.InsetGroupedCard
import com.aarush.localtally.ui.components.InsetHairlineDivider
import com.aarush.localtally.ui.components.SectionHeader
import com.aarush.localtally.ui.components.formatCurrency
import com.aarush.localtally.ui.theme.LocalMonoColors

@Composable
fun ProminentDisclosureDialog(
    onAgree: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Notification Access Disclosure") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "LocalTally reads incoming payment, banking, and alert notifications—even while the app is closed—to automatically log expenses, organize alerts, and mute promotional spam."
                )
                Text(
                    "100% On-Device Privacy: LocalTally has NO internet permission. Your notification text and transactions never leave your phone, and OTP codes are never saved to storage."
                )
                Text(
                    "If you tap Not Now, you can still use LocalTally with manual expense entry."
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onAgree) { Text("Agree & Open Settings") }
        },
        dismissButton = {
            TextButton(onClick = onDecline) { Text("Not Now") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    viewModel: LocalTallyViewModel,
    listenerGranted: Boolean,
    onDismiss: () -> Unit,
    onRequestEnableListener: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onExportCsv: () -> Unit,
    onCreateEncryptedBackup: (String) -> Unit,
    onRestoreEncryptedBackup: (String) -> Unit
) {
    val mono = LocalMonoColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val ownAccounts by viewModel.ownAccounts.collectAsStateWithLifecycle()

    var budgetInput by remember(settings.monthlyBudgetMinor) {
        mutableStateOf((settings.monthlyBudgetMinor / 100L).toString())
    }
    var newBank by remember { mutableStateOf("") }
    var newLast4 by remember { mutableStateOf("") }

    var backupDialogMode by remember { mutableStateOf<String?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = mono.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = mono.inkPrimary)

            SectionHeader("Appearance")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppearanceMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.appearance == mode,
                        onClick = { viewModel.setAppearance(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            SectionHeader("Currency")
            InsetGroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCurrencyPicker = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Main currency", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary)
                        Text(
                            text = "Totals, targets and manual entries use this",
                            style = MaterialTheme.typography.labelMedium,
                            color = mono.inkSecondary
                        )
                    }
                    Text(
                        text = "${settings.currencyCode} · ${AppCurrency.symbolFor(settings.currencyCode)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = mono.inkPrimary
                    )
                }
            }

            SectionHeader("Listener Health")
            InsetGroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRequestEnableListener)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notification Access", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary)
                        Text(
                            text = if (listenerGranted) "Active, listening locally" else "Disabled, tap to enable",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (listenerGranted) mono.creditAccent else mono.dangerAccent
                        )
                    }
                    Text(if (listenerGranted) "Manage" else "Enable", color = mono.otpAccent)
                }
                InsetHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBatterySettings)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("OEM Background Reliability", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary)
                        Text(
                            text = "Set LocalTally to Unrestricted on Xiaomi, Samsung, or OnePlus",
                            style = MaterialTheme.typography.labelMedium,
                            color = mono.inkSecondary
                        )
                    }
                    Text("Open", color = mono.otpAccent)
                }
            }

            SectionHeader("Automation")
            InsetGroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-dismiss promo notifications", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = settings.autoDismissPromos, onCheckedChange = { viewModel.setAutoDismissPromos(it) })
                }
                InsetHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-copy OTP (masked clipboard)", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = settings.autoCopyOtp, onCheckedChange = { viewModel.setAutoCopyOtp(it) })
                }
            }

            SectionHeader("Monthly Target", trailing = formatCurrency(settings.monthlyBudgetMinor))
            InsetGroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Monthly Target (${AppCurrency.symbolFor(settings.currencyCode)})") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val wholeUnits = budgetInput.toLongOrNull() ?: 25000L
                        viewModel.setMonthlyBudgetMinor(wholeUnits * 100L)
                    }) { Text("Save") }
                }
            }

            SectionHeader("My Accounts (Auto-Exclude Self-Transfers)")
            InsetGroupedCard {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ownAccounts.forEach { acc ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${acc.bankName} ••${acc.last4}", modifier = Modifier.weight(1f), color = mono.inkPrimary)
                            TextButton(onClick = { viewModel.removeOwnAccount(acc.id) }) {
                                Text("Remove", color = mono.dangerAccent)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newBank,
                            onValueChange = { newBank = it },
                            label = { Text("Bank") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newLast4,
                            onValueChange = { newLast4 = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Last 4") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                        TextButton(onClick = {
                            if (newLast4.length == 4) {
                                viewModel.addOwnAccount(newBank, newLast4)
                                newBank = ""
                                newLast4 = ""
                            }
                        }) { Text("Add") }
                    }
                }
            }

            SectionHeader("Data Ownership & Encrypted Backup")
            InsetGroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { backupDialogMode = "EXPORT" }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Encrypted Backup (.localtally)", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary)
                        Text("AES-256-GCM, PBKDF2-SHA256, local only", style = MaterialTheme.typography.labelMedium, color = mono.inkSecondary)
                    }
                    Text("Save", color = mono.otpAccent)
                }
                InsetHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { backupDialogMode = "RESTORE" }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Restore Encrypted Backup", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary)
                        Text("Merges without duplicating existing entries", style = MaterialTheme.typography.labelMedium, color = mono.inkSecondary)
                    }
                    Text("Open", color = mono.otpAccent)
                }
                InsetHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onExportCsv)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Export Ledger as CSV", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary, modifier = Modifier.weight(1f))
                    Text("Share", color = mono.otpAccent)
                }
                InsetHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPrivacyDialog = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Privacy Policy", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary)
                        Text("Offline-only processing and data controls", style = MaterialTheme.typography.labelMedium, color = mono.inkSecondary)
                    }
                    Text("Read", color = mono.otpAccent)
                }
            }

            Text(
                text = "LocalTally v1.0.0 by Aarush Gupta, zero internet permission",
                style = MaterialTheme.typography.labelMedium,
                color = mono.inkSecondary,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selected = settings.currencyCode,
            onPick = {
                viewModel.setCurrency(it)
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("LocalTally Privacy Policy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LocalTally declares no internet permission, no SMS permissions, and no analytics SDKs.")
                    Text("Payment notifications are parsed strictly on-device into a private Room database. OTPs stay in volatile memory only and are never saved to disk or backups.")
                    Text("Encrypted .localtally backups use PBKDF2-HMAC-SHA256 and AES-256-GCM locally. Clear app storage or uninstall to erase all data.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }

    backupDialogMode?.let { mode ->
        BackupPassphraseDialog(
            isExport = mode == "EXPORT",
            onDismiss = { backupDialogMode = null },
            onConfirm = { passphrase ->
                backupDialogMode = null
                if (mode == "EXPORT") onCreateEncryptedBackup(passphrase)
                else onRestoreEncryptedBackup(passphrase)
            }
        )
    }
}

@Composable
private fun BackupPassphraseDialog(
    isExport: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val mono = LocalMonoColors.current
    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isExport) "Encrypt Local Backup" else "Decrypt & Restore Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isExport) {
                        "Choose a strong passphrase (min 8 chars). LocalTally uses AES-256-GCM locally—there is no password recovery."
                    } else {
                        "Enter the passphrase used when creating this .localtally backup, then pick the file."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = mono.inkSecondary
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it; error = null },
                    label = { Text("Passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                if (isExport) {
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it; error = null },
                        label = { Text("Confirm Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
                error?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = mono.dangerAccent)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pass.length < 8 -> error = "Passphrase must be at least 8 characters."
                    isExport && pass != confirm -> error = "Passphrases do not match."
                    else -> onConfirm(pass)
                }
            }) {
                Text(if (isExport) "Save File" else "Choose File")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CurrencyPickerDialog(
    selected: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val mono = LocalMonoColors.current
    var query by remember { mutableStateOf("") }
    val options = AppCurrency.SUPPORTED.filter {
        query.isBlank() ||
            it.code.contains(query.trim(), ignoreCase = true) ||
            it.name.contains(query.trim(), ignoreCase = true)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Main currency") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    options.forEach { option ->
                        val isSelected = option.code == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(option.code) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option.symbol,
                                style = MaterialTheme.typography.bodyLarge,
                                color = mono.inkPrimary,
                                modifier = Modifier.width(44.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(option.name, style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary)
                                Text(option.code, style = MaterialTheme.typography.labelMedium, color = mono.inkSecondary)
                            }
                            if (isSelected) {
                                Text("✓", style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
