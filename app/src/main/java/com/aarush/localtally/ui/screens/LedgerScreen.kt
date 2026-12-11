package com.aarush.localtally.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aarush.localtally.data.TransactionEntity
import com.aarush.localtally.parser.ClauseSemanticScoper
import com.aarush.localtally.parser.MerchantNormalizer
import com.aarush.localtally.ui.LocalTallyViewModel
import com.aarush.localtally.ui.components.InsetGroupedCard
import com.aarush.localtally.ui.components.InsetHairlineDivider
import com.aarush.localtally.ui.components.MerchantMonogram
import com.aarush.localtally.ui.components.MergeBadge
import com.aarush.localtally.ui.components.SectionHeader
import com.aarush.localtally.data.AppCurrency
import com.aarush.localtally.ui.components.LocalCurrencyCode
import com.aarush.localtally.ui.components.formatCurrency
import com.aarush.localtally.ui.theme.LocalMonoColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LedgerScreen(
    viewModel: LocalTallyViewModel,
    onOpenSettings: () -> Unit
) {
    val mono = LocalMonoColors.current
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("All") }
    var editingTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filters = listOf("All", "UPI", "Cards", "Uncategorized", "Excluded")

    val filtered = remember(transactions, searchQuery, activeFilter) {
        transactions.filter { txn ->
            val filterMatch = when (activeFilter) {
                "UPI" -> txn.paymentMode == "UPI"
                "Cards" -> txn.paymentMode == "CARD"
                "Uncategorized" -> txn.category == "Uncategorized"
                "Excluded" -> txn.isExcluded
                else -> true
            }
            val queryMatch = searchQuery.isBlank() ||
                txn.merchantDisplay.contains(searchQuery, ignoreCase = true) ||
                txn.merchantRaw.contains(searchQuery, ignoreCase = true) ||
                txn.category.contains(searchQuery, ignoreCase = true) ||
                txn.bankOrIssuer.contains(searchQuery, ignoreCase = true)
            filterMatch && queryMatch
        }
    }

    val dayFormat = remember { SimpleDateFormat("EEE, dd MMM", Locale.US) }
    val grouped = remember(filtered) {
        filtered.groupBy { dayFormat.format(Date(it.timestampMs)) }
    }

    // Category proportion breakdown (monochrome bars)
    val categoryTotals = remember(filtered) {
        val debits = filtered.filter { !it.isExcluded && (it.kind == "DEBIT" || it.kind == "ATM_WITHDRAWAL") }
        val total = debits.sumOf { it.amountMinor }.coerceAtLeast(1L)
        debits.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountMinor } }
            .entries
            .sortedByDescending { it.value }
            .take(4)
            .map { Triple(it.key, it.value, it.value.toFloat() / total.toFloat()) }
    }

    Scaffold(
        containerColor = mono.canvas,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = mono.inkPrimary,
                contentColor = mono.canvas
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add manual expense")
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ledger",
                        style = MaterialTheme.typography.headlineMedium,
                        color = mono.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = mono.inkPrimary)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search merchant, VPA, category, bank") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { f ->
                        FilterChip(
                            selected = activeFilter == f,
                            onClick = { activeFilter = f },
                            label = { Text(f) }
                        )
                    }
                }
            }

            if (categoryTotals.isNotEmpty()) {
                item {
                    InsetGroupedCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Top categories", style = MaterialTheme.typography.labelMedium, color = mono.inkSecondary)
                            categoryTotals.forEach { (cat, minor, ratio) ->
                                Column {
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(cat, style = MaterialTheme.typography.bodyMedium, color = mono.inkPrimary, modifier = Modifier.weight(1f))
                                        Text(formatCurrency(minor), style = MaterialTheme.typography.bodyMedium, color = mono.inkSecondary)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(mono.elevated)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio.coerceIn(0.04f, 1f))
                                                .height(4.dp)
                                                .background(mono.inkPrimary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item {
                    InsetGroupedCard {
                        Text(
                            text = "No transactions yet. Enable auto-capture or tap + to add an expense manually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                grouped.forEach { (dateLabel, items) ->
                    item(key = dateLabel) {
                        val daySpend = items.filter { !it.isExcluded && it.kind == "DEBIT" }.sumOf { it.amountMinor }
                        SectionHeader(title = dateLabel, trailing = if (daySpend > 0) formatCurrency(daySpend) else null)
                        InsetGroupedCard {
                            items.forEachIndexed { idx, txn ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (txn.isExcluded) 0.5f else 1f)
                                        .clickable { editingTxn = txn }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MerchantMonogram(txn.merchantDisplay)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(txn.merchantDisplay, style = MaterialTheme.typography.bodyLarge, color = mono.inkPrimary)
                                            if (txn.sourceCount > 1) {
                                                Spacer(Modifier.width(6.dp))
                                                MergeBadge(txn.sourceCount)
                                            }
                                        }
                                        val suffix = txn.accountLast4?.let { " ••$it" }.orEmpty()
                                        val excl = if (txn.isExcluded) ", Excluded" else ""
                                        Text(
                                            text = "${txn.category}, ${txn.bankOrIssuer}$suffix$excl",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = mono.inkSecondary
                                        )
                                    }
                                    val prefix = if (txn.kind == "CREDIT" || txn.kind == "REVERSAL") "+" else ""
                                    Text(
                                        text = "$prefix${formatCurrency(txn.amountMinor, txn.currency)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (txn.kind == "CREDIT" || txn.kind == "REVERSAL") mono.creditAccent else mono.inkPrimary
                                    )
                                }
                                if (idx < items.lastIndex) InsetHairlineDivider(startIndentDp = 66)
                            }
                        }
                    }
                }
            }
        }
    }

    editingTxn?.let { txn ->
        TransactionEditDialog(
            txn = txn,
            onDismiss = { editingTxn = null },
            onSave = { merchant, category, applyAll ->
                viewModel.updateTransactionDetails(txn, merchant, category, applyAll)
                editingTxn = null
            },
            onToggleExclude = {
                viewModel.toggleExcludeTransaction(txn)
                editingTxn = null
            },
            onDelete = {
                viewModel.deleteTransaction(txn.id)
                editingTxn = null
            }
        )
    }

    if (showAddDialog) {
        AddManualTransactionDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { minor, merchant, cat, kind ->
                viewModel.addManualTransaction(minor, merchant, cat, kind, "UPI")
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun TransactionEditDialog(
    txn: TransactionEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean) -> Unit,
    onToggleExclude: () -> Unit,
    onDelete: () -> Unit
) {
    val mono = LocalMonoColors.current
    var merchant by remember { mutableStateOf(txn.merchantDisplay) }
    var category by remember { mutableStateOf(txn.category) }
    var applyRule by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant Alias") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MerchantNormalizer.DEFAULT_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = applyRule, onCheckedChange = { applyRule = it })
                    Text("Apply to past & future matching alerts", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Exclude from spend totals", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = txn.isExcluded, onCheckedChange = { onToggleExclude() })
                }
                if (txn.sourceCount > 1) {
                    Text(
                        text = "Merged ${txn.sourceCount}× sources: ${txn.mergedSources}",
                        style = MaterialTheme.typography.labelMedium,
                        color = mono.inkSecondary
                    )
                }
                if (txn.rawSnippet.isNotBlank()) {
                    Text(
                        text = "Source: ${txn.rawSnippet}",
                        style = MaterialTheme.typography.labelMedium,
                        color = mono.inkSecondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(merchant, category, applyRule) }) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Delete", color = mono.dangerAccent) }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
private fun AddManualTransactionDialog(
    onDismiss: () -> Unit,
    onAdd: (Long, String, String, String) -> Unit
) {
    var amountStr by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Food & Dining") }
    var isCredit by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount (${AppCurrency.symbolFor(LocalCurrencyCode.current)})") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant / Note") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MerchantNormalizer.DEFAULT_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mark as Credit / Income", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = isCredit, onCheckedChange = { isCredit = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val minor = ClauseSemanticScoper.parseToMinorUnits(amountStr) ?: 0L
                if (minor > 0L) onAdd(minor, merchant, category, if (isCredit) "CREDIT" else "DEBIT")
            }) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
