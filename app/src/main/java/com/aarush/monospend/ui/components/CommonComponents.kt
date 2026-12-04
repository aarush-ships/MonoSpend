package com.aarush.monospend.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aarush.monospend.ui.theme.LocalMonoColors
import java.text.NumberFormat
import java.util.Locale

fun formatCurrency(paise: Long, currency: String = "INR", showDecimals: Boolean = false): String {
    val locale = when (currency) {
        "USD" -> Locale.US
        "EUR" -> Locale.GERMANY
        "GBP" -> Locale.UK
        else -> Locale.forLanguageTag("en-IN")
    }
    val fmt = NumberFormat.getCurrencyInstance(locale).apply {
        maximumFractionDigits = if (showDecimals || paise % 100L != 0L) 2 else 0
        minimumFractionDigits = if (showDecimals) 2 else 0
    }
    return fmt.format(paise / 100.0)
}

@Composable
fun InsetGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val mono = LocalMonoColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(mono.card)
            .border(0.5.dp, mono.separator.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
        content = content
    )
}

@Composable
fun InsetHairlineDivider(startIndentDp: Int = 16) {
    val mono = LocalMonoColors.current
    HorizontalDivider(
        modifier = Modifier.padding(start = startIndentDp.dp),
        thickness = 0.5.dp,
        color = mono.separator
    )
}

@Composable
fun SectionHeader(title: String, trailing: String? = null) {
    val mono = LocalMonoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = mono.inkSecondary
        )
        Spacer(Modifier.weight(1f))
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = mono.inkSecondary
            )
        }
    }
}

@Composable
fun MergeBadge(count: Int, onClick: (() -> Unit)? = null) {
    val mono = LocalMonoColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(mono.elevated)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = "${count}×",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = mono.inkPrimary
        )
    }
}

@Composable
fun MonochromeSparkline(
    values: List<Float>,
    modifier: Modifier = Modifier
) {
    val mono = LocalMonoColors.current
    val strokeColor = mono.inkPrimary
    val gridColor = mono.separator.copy(alpha = 0.45f)

    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)

        // Subtle baseline
        drawLine(
            color = gridColor,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx()
        )

        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v / maxVal) * (size.height - 6.dp.toPx())) - 3.dp.toPx()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun OtpCountdownRing(
    progress: Float, // 1.0f -> 0.0f
    isLow: Boolean,
    modifier: Modifier = Modifier.size(18.dp)
) {
    val mono = LocalMonoColors.current
    val activeColor = if (isLow) mono.otpWarning else mono.otpAccent
    val trackColor = mono.separator.copy(alpha = 0.4f)

    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke
        )
        drawArc(
            color = activeColor,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            style = stroke
        )
    }
}

@Composable
fun MerchantMonogram(name: String, modifier: Modifier = Modifier.size(38.dp)) {
    val mono = LocalMonoColors.current
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(mono.elevated),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = mono.inkPrimary
        )
    }
}
