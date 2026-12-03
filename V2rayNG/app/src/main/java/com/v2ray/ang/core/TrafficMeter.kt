package com.v2ray.ang.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ParhamNG: what this connection has used so far — uploaded, downloaded, and their sum.
 *
 * The core's counters are handed out per query and reset with every one of them, so the figures
 * the app shows cannot be read straight from them: they are added up here, and the running total
 * is what the notification and the main screen both show. It starts again at zero whenever a
 * connection comes up, exactly like v2box.
 */
object TrafficMeter {
    data class Totals(val uplink: Long, val downlink: Long) {
        val sum: Long get() = uplink + downlink
    }

    private val _totals = MutableStateFlow(Totals(0L, 0L))
    val totals: StateFlow<Totals> = _totals.asStateFlow()

    /** A new connection: what the last one used is not this one's. */
    fun reset() {
        _totals.value = Totals(0L, 0L)
    }

    fun add(uplink: Long, downlink: Long) {
        if (uplink <= 0L && downlink <= 0L) return
        _totals.update { Totals(it.uplink + uplink, it.downlink + downlink) }
    }
}
