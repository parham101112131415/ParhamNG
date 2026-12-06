package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.core.TrafficMirror
import com.v2ray.ang.extension.toTrafficString

/**
 * ParhamNG: what this session has used so far — uploaded, downloaded and their sum — shown on
 * the main screen the way v2box shows it, and read from the core's own counters, so it starts
 * again at zero whenever the connection does. The same figures ride along in the notification.
 */
@Composable
fun MainTrafficTotals(isRunning: Boolean, modifier: Modifier = Modifier) {
    val snapshot by TrafficMirror.snapshot.collectAsState()
    val totals = TrafficMirror.Snapshot(uplink = snapshot.uplink, downlink = snapshot.downlink)

    // While nothing is connected and nothing has been used there is nothing to show; the moment
    // either is true the figure is on screen, whatever the notification is doing.
    if (!isRunning && totals.sum == 0L) return
    val uplink = totals.uplink
    val downlink = totals.downlink

    Row(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.75f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "↑ ${uplink.toTrafficString()}",
            color = Color(0xFFEDEDF2),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "↓ ${downlink.toTrafficString()}",
            color = Color(0xFFEDEDF2),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "Σ ${(uplink + downlink).toTrafficString()}",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
