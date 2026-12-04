package com.v2ray.ang.core

import com.v2ray.ang.AppConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ParhamNG: what this connection has used so far — uploaded, downloaded and their sum.
 *
 * The core hands its counters out per query and resets them with every one, so the figures cannot
 * be read straight off it: [start] runs a one-second loop that keeps adding them up, which is what
 * makes the number climb the way v2box's does. It starts again at zero whenever a connection comes
 * up, and it is the single source both the notification and the main screen read.
 */
object TrafficMeter {
    data class Totals(val uplink: Long, val downlink: Long) {
        val sum: Long get() = uplink + downlink
    }

    private val _totals = MutableStateFlow(Totals(0L, 0L))
    val totals: StateFlow<Totals> = _totals.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false
    private var wasRunning = false

    /** A new connection: what the last one used is not this one's. */
    fun reset() {
        _totals.value = Totals(0L, 0L)
    }

    @Synchronized
    fun start() {
        if (started) return
        started = true
        scope.launch {
            while (true) {
                try {
                    tick()
                } catch (_: Exception) {
                    // A query while the core is going down must not kill the loop.
                }
                delay(1000)
            }
        }
    }

    private fun tick() {
        if (!CoreServiceManager.isRunning()) {
            if (wasRunning) {
                wasRunning = false
                reset()
            }
            return
        }
        wasRunning = true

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
        if (up <= 0L && down <= 0L) return
        _totals.update { Totals(it.uplink + up, it.downlink + down) }
    }
}
