package com.aarush.localtally.ui.screens

import android.os.Build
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.aarush.localtally.ui.components.OtpCountdownRing
import com.aarush.localtally.ui.theme.LocalMonoColors

@Composable
fun VaultScreen(
    viewModel: LocalTallyViewModel,
    listenerGranted: Boolean,
    onRequestEnableListener: () -> Unit
) {
    val mono = LocalMonoColors.current
    val activeOtps by viewModel.activeOtps.collectAsStateWithLifecycle()
    val redactedCount by viewModel.osRedactedCount.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Vault", style = MaterialTheme.typography.headlineMedium, color = mono.inkPrimary)
                Text(
                    text = "In-memory OTPs, masked clipboard, zero disk storage",
                    style = MaterialTheme.typography.labelMedium,
                    color = mono.inkSecondary
                )
            }
        }

        // Honest Android 15+ OTP redaction notice (verified in Boss-Mode Audit)
        if (Build.VERSION.SDK_INT >= 35 || redactedCount > 0) {
            item {
                InsetGroupedCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Android 15+ OTP Protection Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = mono.inkPrimary
                        )
                        Text(
                            text = "Android 15+ redacts OTP notifications from third-party listeners for security (detected $redactedCount redacted alerts). Spend notifications from UPI & bank apps continue working normally.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary
                        )
                        Text(
                            text = "Power-user ADB unlock: adb shell cmd appops set --user 0 com.aarush.localtally RECEIVE_SENSITIVE_NOTIFICATIONS allow",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = mono.inkPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(mono.elevated)
                                .padding(10.dp)
                        )
                    }
                }
            }
        }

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
                        Text(
                            text = "Notification access is off. Enable to capture live OTPs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text("Enable", style = MaterialTheme.typography.titleMedium, color = mono.otpAccent)
                    }
                }
            }
        }

        if (activeOtps.isEmpty()) {
            item {
                InsetGroupedCard {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No Active OTPs", style = MaterialTheme.typography.titleMedium, color = mono.inkPrimary)
                        Text(
                            text = "Incoming OTPs appear here with a live countdown ring, copy with Android's sensitive clipboard flag, and vanish automatically on expiry.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary
                        )
                    }
                }
            }
        } else {
            items(activeOtps.size) { idx ->
                val otp = activeOtps[idx]
                val remainingSec = ((otp.expiresAtMs - nowMs) / 1000L).coerceAtLeast(0L)
                val progress = remainingSec.toFloat() / otp.validitySeconds.toFloat()
                val isLow = remainingSec < 15L

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(mono.card)
                        .border(1.dp, if (isLow) mono.otpWarning else mono.otpAccent, RoundedCornerShape(16.dp))
                        .clickable { viewModel.copyOtp(otp) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtpCountdownRing(progress = progress, isLow = isLow)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(otp.issuer, style = MaterialTheme.typography.labelMedium, color = mono.inkSecondary)
                        Text(
                            text = otp.code.chunked(3).joinToString(" "),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = mono.inkPrimary
                        )
                        Text(
                            text = "Expires in ${remainingSec}s, tap to copy",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isLow) mono.otpWarning else mono.inkSecondary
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

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(mono.elevated)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = mono.inkSecondary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "On-device only, no internet permission, RAM-only OTPs",
                    style = MaterialTheme.typography.labelMedium,
                    color = mono.inkSecondary
                )
            }
        }
    }
}
