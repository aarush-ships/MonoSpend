package com.aarush.localtally.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aarush.localtally.ui.LocalTallyViewModel
import com.aarush.localtally.ui.components.InsetGroupedCard
import com.aarush.localtally.ui.components.InsetHairlineDivider
import com.aarush.localtally.ui.components.MerchantMonogram
import com.aarush.localtally.ui.components.MergeBadge
import com.aarush.localtally.ui.components.MonochromeSparkline
import com.aarush.localtally.ui.components.OtpCountdownRing
import com.aarush.localtally.ui.components.SectionHeader
import com.aarush.localtally.ui.components.formatCurrency
import com.aarush.localtally.ui.theme.LocalMonoColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun PulseScreen(
    viewModel: LocalTallyViewModel,
    listenerGranted: Boolean,
    onRequestEnableListener: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val mono = LocalMonoColors.current
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val unreviewed by viewModel.unreviewed.collectAsStateWithLifecycle()
    val activeOtps by viewModel.activeOtps.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()

    val cal = Calendar.getInstance()
    val currentMonthLabel = SimpleDateFormat("MMM yyyy", Locale.US).format(Date(nowMs))
    val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)

    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val startOfMonth = cal.timeInMillis

    val monthDebits = transactions.filter {
        it.timestampMs >= startOfMonth &&
            !it.isExcluded &&
            (it.kind == "DEBIT" || it.kind == "ATM_WITHDRAWAL")
    }
    val monthTotalMinor = monthDebits.sumOf { it.amountMinor }
    val dailyPaceMinor = monthTotalMinor / dayOfMonth
    val targetDailyMinor = settings.monthlyBudgetMinor / daysInMonth
    val isOverPace = dailyPaceMinor > targetDailyMinor

    // Daily spend series for monochrome sparkline (up to current day)
    val dailySeries = (1..dayOfMonth).map { day ->
        val daySum = monthDebits.filter { t ->
            val c = Calendar.getInstance().apply { timeInMillis = t.timestampMs }
            c.get(Calendar.DAY_OF_MONTH) == day
        }.sumOf { it.amountMinor }
        (daySum / 100f)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pulse",
                        style = MaterialTheme.typography.headlineMedium,
                        color = mono.inkPrimary
                    )
                    Text(
                        text = "$currentMonthLabel, on-device",
                        style = MaterialTheme.typography.labelMedium,
                        color = mono.inkSecondary
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = mono.inkPrimary)
                }
            }
        }

        // Listener onboarding banner when not yet enabled
        if (!listenerGranted) {
            item {
                InsetGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRequestEnableListener)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable Auto-Capture",
                                style = MaterialTheme.typography.titleMedium,
                                color = mono.inkPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Reads payment notifications locally. Zero internet permission. Manual entry works anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Enable",
                            style = MaterialTheme.typography.titleMedium,
                            color = mono.otpAccent
                        )
                    }
                }
            }
        }

        // Pinned Live OTP Strip (auto-collapses when no active OTP)
        val latestOtp = activeOtps.firstOrNull { it.expiresAtMs > nowMs }
        if (latestOtp != null) {
            val remainingMs = (latestOtp.expiresAtMs - nowMs).coerceAtLeast(0L)
            val progress = remainingMs.toFloat() / (latestOtp.validitySeconds * 1000f)
            val isLow = remainingMs < 15_000L

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(mono.card)
                        .border(1.dp, if (isLow) mono.otpWarning else mono.otpAccent, RoundedCornerShape(16.dp))
                        .clickable { viewModel.copyOtp(latestOtp) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtpCountdownRing(progress = progress, isLow = isLow)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live OTP from ${latestOtp.issuer}",
                            style = MaterialTheme.typography.labelMedium,
                            color = mono.inkSecondary
                        )
                        Text(
                            text = latestOtp.code.chunked(3).joinToString(" "),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 22.sp,
                                letterSpacing = 2.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = mono.inkPrimary
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy OTP",
                        tint = if (isLow) mono.otpWarning else mono.otpAccent
                    )
                }
            }
        }

        // Hero Burn-Rate Card
        item {
            InsetGroupedCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Monthly spend",
                        style = MaterialTheme.typography.labelMedium,
                        color = mono.inkSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatCurrency(monthTotalMinor),
                        style = MaterialTheme.typography.displayLarge,
                        color = mono.inkPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${formatCurrency(dailyPaceMinor)}/day",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isOverPace) mono.dangerAccent else mono.inkPrimary
                        )
                        Text(
                            text = "  vs  ${formatCurrency(targetDailyMinor)}/day target",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    MonochromeSparkline(
                        values = if (dailySeries.size >= 2) dailySeries else listOf(0f, 0f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    )
                }
            }
        }

        // Review Queue (Triage)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(title = "Review Queue (${unreviewed.size})")
            }
            if (unreviewed.isEmpty()) {
                InsetGroupedCard {
                    Text(
                        text = "All caught up. New auto-logged transactions needing review will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.inkSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                InsetGroupedCard {
                    unreviewed.forEachIndexed { idx, txn ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MerchantMonogram(txn.merchantDisplay)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = txn.merchantDisplay,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = mono.inkPrimary
                                    )
                                    if (txn.sourceCount > 1) {
                                        Spacer(Modifier.width(6.dp))
                                        MergeBadge(txn.sourceCount)
                                    }
                                }
                                Text(
                                    text = "${txn.category}, ${txn.bankOrIssuer}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = mono.inkSecondary
                                )
                            }
                            Text(
                                text = formatCurrency(txn.amountMinor, txn.currency),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (txn.kind == "CREDIT") mono.creditAccent else mono.inkPrimary
                            )
                            IconButton(onClick = { viewModel.confirmTransaction(txn) }) {
                                Icon(Icons.Outlined.Check, contentDescription = "Confirm", tint = mono.inkPrimary)
                            }
                        }
                        if (idx < unreviewed.lastIndex) InsetHairlineDivider(startIndentDp = 66)
                    }
                    InsetHairlineDivider(startIndentDp = 0)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { viewModel.markAllReviewed() }) {
                            Text("Mark all reviewed", color = mono.inkPrimary)
                        }
                    }
                }
            }
        }
    }
}
