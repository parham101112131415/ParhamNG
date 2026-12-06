package com.v2ray.ang.core

import com.tencent.mmkv.MMKV
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ParhamNG: the UI's read-only view of [TrafficMeter].
 *
 * The meter lives in the service process, where the core's counters are read; the screens live in
 * the app process and cannot touch that singleton. This mirror reads the same multi-process MMKV
 * file once a second, so the main screen shows the very numbers the notification does — and, most
 * importantly, the screen never queries the core's counters itself, which would reset them and rob
 * the meter of the bytes it is counting.
 */
object TrafficMirror {
    data class Snapshot(
        val uplink: Long = 0L,
        val downlink: Long = 0L,
        val upPerSec: Long = 0L,
        val downPerSec: Long = 0L,
        val running: Boolean = false
    ) {
        val sum: Long get() = uplink + downlink
    }

    private const val KV_ID = "traffic"
    private const val KEY_UP = "up"
    private const val KEY_DOWN = "down"
    private const val KEY_RATE_UP = "rateUp"
    private const val KEY_RATE_DOWN = "rateDown"
    private const val KEY_RUNNING = "running"

    private val _snapshot = MutableStateFlow(Snapshot())
    val snapshot: StateFlow<Snapshot> = _snapshot.asStateFlow()

    private val kv by lazy { MMKV.mmkvWithID(KV_ID, MMKV.MULTI_PROCESS_MODE) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            while (true) {
                read()
                delay(1000)
            }
        }
    }

    private fun read() {
        val next = runCatching {
            Snapshot(
                uplink = kv.decodeLong(KEY_UP, 0L),
                downlink = kv.decodeLong(KEY_DOWN, 0L),
                upPerSec = kv.decodeLong(KEY_RATE_UP, 0L),
                downPerSec = kv.decodeLong(KEY_RATE_DOWN, 0L),
                running = kv.decodeBool(KEY_RUNNING, false)
            )
        }.getOrDefault(Snapshot())
        if (next != _snapshot.value) _snapshot.value = next
    }
}