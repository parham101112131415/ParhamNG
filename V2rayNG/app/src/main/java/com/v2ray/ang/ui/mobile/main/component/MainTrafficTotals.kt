package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.core.CoreServiceManager
import com.v2ray.ang.extension.toTrafficString
import kotlinx.coroutines.delay

/**
 * ParhamNG: what this session has used so far — uploaded, downloaded and their sum — shown on
 * the main screen the way v2box shows it, and read from the core's own counters, so it starts
 * again at zero whenever the connection does. The same figures ride along in the notification.
 */
@Composable
fun MainTrafficTotals(isRunning: Boolean, modifier: Modifier = Modifier) {
    var uplink by remember { mutableLongStateOf(0L) }
    var downlink by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isRunning) {
        if (!isRunning) {
            uplink = 0L
            downlink = 0L
            return@LaunchedEffect
        }
        while (true) {
            readSessionTotals()?.let { (up, down) ->
                uplink = up
                downlink = down
            }
            delay(1000)
        }
    }

    if (!isRunning) return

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

/** Every outbound's counters added up, the core's tunnel and blocked traffic left out. */
private fun readSessionTotals(): Pair<Long, Long>? = try {
    var up = 0L
    var down = 0L
    CoreServiceManager.queryAllOutboundTrafficStats().forEach { stat ->
        when (stat.tag) {
            AppConfig.TAG_EXIT_NODE, AppConfig.TAG_BLOCKED -> Unit
            else -> when (stat.direction) {
                AppConfig.UPLINK -> up += stat.value
                AppConfig.DOWNLINK -> down += stat.value
                else -> Unit
            }
        }
    }
    up to down
} catch (_: Exception) {
    null
}
