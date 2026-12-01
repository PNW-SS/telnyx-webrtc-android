package com.telnyx.webrtc.sdk.peer

import java.util.Timer
import kotlin.concurrent.timerTask

/** Serializes candidate notifications and fallback checks on the same thread. */
internal class NegotiationChecks(private val newTimer: () -> Timer = { Timer() }) {
    private var closed = false
    @Volatile private var active: Timer? = null
    private var wake: (() -> Unit)? = null

    @Synchronized
    fun start(intervalMs: Long, initialAnswer: Boolean, ready: (periodic: Boolean) -> Boolean, complete: () -> Unit) {
        if (closed) return
        cancel()
        val timer = newTimer()
        active = timer
        fun check(periodic: Boolean) {
            if (active !== timer || !ready(periodic)) return
            synchronized(this) {
                if (active !== timer) return
                cancel()
            }
            complete()
        }
        timer.schedule(timerTask { check(true) }, intervalMs, intervalMs)
        if (initialAnswer) {
            wake = { timer.schedule(timerTask { check(false) }, 0L) }
            // The routes may already be in the SDP when the answer registers its callback.
            wake?.invoke()
        }
    }

    @Synchronized
    fun serverCandidateAdded() {
        wake?.invoke()
    }

    @Synchronized
    fun close() {
        closed = true
        cancel()
    }

    private fun cancel() {
        wake = null
        active?.cancel()
        active = null
    }
}
