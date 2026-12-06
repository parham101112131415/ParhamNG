package com.v2ray.ang.core

import com.tencent.mmkv.MMKV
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
 * ParhamNG: what this connection has used so far, and how fast it is going right now.
 *
 * Ownership matters here. The core hands its counters out per query and resets them with every one,
 * so exactly ONE reader may exist for the whole app; two readers (the daemon and the UI, as it used
 * to be) each stole the other's bytes — which is why the notification showed a few KB/s while the
 * phone was pulling a megabyte a second, and why the total on the main screen never left zero.
 *
 * The meter therefore runs in the service process ([start] is called from the notification side),
 * queries once a second, and mirrors its numbers into a multi-process MMKV file that the UI reads
 * through [TrafficMirror]. Speeds are per second over the real window and smoothed, so the figure
 * on screen matches the traffic that just went through.
 */
object TrafficMeter {
    data class Totals(val uplink: Long, val downlink: Long) {
        val sum: Long get() = uplink + downlink
    }

    data class Rates(val upPerSec: Long, val downPerSec: Long)

    private const val KV_ID = "traffic"
    private const val KEY_UP = "up"
    private const val KEY_DOWN = "down"
    private const val KEY_RUNNING = "running"
    private const val MIN_WINDOW_MS = 200L

    private val _totals = MutableStateFlow(Totals(0L, 0L))
    val totals: StateFlow<Totals> = _totals.asStateFlow()

    /** Byte rates per second, smoothed: proxy first, then the core's own direct outbound. */
    private val _proxyRates = MutableStateFlow(Rates(0L, 0L))
    val proxyRates: StateFlow<Rates> = _proxyRates.asStateFlow()

    private val _directRates = MutableStateFlow(Rates(0L, 0L))
    val directRates: StateFlow<Rates> = _directRates.asStateFlow()

    /** What the last second added per stream — the notification icon picks proxy/direct from it. */
    @Volatile
    var lastProxyDelta: Long = 0L
        private set

    @Volatile
    var lastDirectDelta: Long = 0L
        private set

    private val kv by lazy { MMKV.mmkvWithID(KV_ID, MMKV.MULTI_PROCESS_MODE) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var started = false
    private var wasRunning = false
    private var lastTickAt = 0L

    /** A new connection: what the last one used is not this one's. */
    fun reset() {
        _totals.value = Totals(0L, 0L)
        _proxyRates.value = Rates(0L, 0L)
        _directRates.value = Rates(0L, 0L)
        lastProxyDelta = 0L
        lastDirectDelta = 0L
        publish(0L, 0L, running = false)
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

        var proxyUp = 0L
        var proxyDown = 0L
        var directUp = 0L
        var directDown = 0L
        CoreServiceManager.queryAllOutboundTrafficStats().forEach { stat ->
            when (stat.tag) {
                // The Aether tunnel's own outbound, which dials the exit node a second time.
                AppConfig.TAG_EXIT_NODE, AppConfig.TAG_BLOCKED -> Unit
                AppConfig.TAG_DIRECT -> when (stat.direction) {
                    AppConfig.UPLINK -> directUp += stat.value
                    AppConfig.DOWNLINK -> directDown += stat.value
                }
                else -> when (stat.direction) {
                    AppConfig.UPLINK -> proxyUp += stat.value
                    AppConfig.DOWNLINK -> proxyDown += stat.value
                }
            }
        }

        val now = System.currentTimeMillis()
        val window = if (lastTickAt == 0L) 1000L else (now - lastTickAt).coerceAtLeast(MIN_WINDOW_MS)
        lastTickAt = now

        lastProxyDelta = proxyUp + proxyDown
        lastDirectDelta = directUp + directDown

        val up = proxyUp + directUp
        val down = proxyDown + directDown
        if (up <= 0L && down <= 0L && _totals.value.sum == 0L) return

        // Rates over the real window, then a soft EMA so the number does not flicker.
        _proxyRates.value = smooth(_proxyRates.value, proxyUp * 1000L / window, proxyDown * 1000L / window)
        _directRates.value = smooth(_directRates.value, directUp * 1000L / window, directDown * 1000L / window)
        _totals.update { Totals(it.uplink + up, it.downlink + down) }
        val totals = _totals.value
        publish(totals.uplink, totals.downlink, running = true)
    }

    private fun smooth(previous: Rates, up: Long, down: Long): Rates = Rates(
        upPerSec = (previous.upPerSec * 2 + up * 3) / 5,
        downPerSec = (previous.downPerSec * 2 + down * 3) / 5
    )

    private fun publish(up: Long, down: Long, running: Boolean) {
        runCatching {
            kv.encode(KEY_UP, up)
            kv.encode(KEY_DOWN, down)
            kv.encode(KEY_RUNNING, running)
        }
    }
}