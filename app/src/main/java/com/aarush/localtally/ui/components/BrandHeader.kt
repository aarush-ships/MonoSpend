package com.aarush.localtally.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aarush.localtally.R
import com.aarush.localtally.ui.theme.LocalMonoColors

/** The LocalTally logo (same artwork as docs/logo.svg and the launcher icon). */
@Composable
fun LocalTallyLogo(size: Dp = 28.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_localtally_logo),
        contentDescription = "LocalTally",
        modifier = modifier.size(size)
    )
}

/** Brand header shown above every tab: logo + wordmark. */
@Composable
fun LocalTallyBrandBar(modifier: Modifier = Modifier) {
    val mono = LocalMonoColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LocalTallyLogo(size = 28.dp)
        Text(
            text = "LocalTally",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = mono.inkPrimary
        )
    }
}
