package com.telnyx.webrtc.sdk.peer

import com.telnyx.webrtc.lib.SessionDescription

/**
 * Waveline: how this device encodes Opus on every call, written into the Opus
 * fmtp line of the REMOTE SDP before it is applied (libwebrtc reads the send
 * codec's parameters from it). Values Telnyx already set for the same keys are
 * replaced, never duplicated. The local SDP is left alone: asking Telnyx to
 * send with DTX too (2026-11-20) starved this device of packets (1 received in
 * the first 5 s) and the decoder's concealment played loud artifacts.
 *
 * - maxaveragebitrate 20000: a ceiling (Opus still lowers itself on a bad
 *   network); chosen by ear over 30/24/20/16 kbps on 2026-11-20.
 * - usedtx 1: comfort noise instead of full packets during silence.
 * - useinbandfec 1: kept, it is what conceals loss.
 */
internal object OpusSettings {
    private val PARAMS = linkedMapOf(
        "maxaveragebitrate" to "20000",
        "usedtx" to "1",
        "useinbandfec" to "1",
    )

    fun apply(description: SessionDescription): SessionDescription {
        val sdp = description.description ?: return description
        val tuned = tune(sdp)
        return if (tuned == sdp) description else SessionDescription(description.type, tuned)
    }

    internal fun tune(sdp: String): String {
        val payload = Regex("a=rtpmap:(\\d+) opus/48000", RegexOption.IGNORE_CASE)
            .find(sdp)?.groupValues?.get(1) ?: return sdp
        val fmtp = Regex("(a=fmtp:$payload )([^\\r\\n]*)")
        return if (fmtp.containsMatchIn(sdp)) {
            sdp.replace(fmtp) { m -> m.groupValues[1] + merge(m.groupValues[2]) }
        } else {
            sdp.replace(Regex("(a=rtpmap:$payload opus/48000[^\\r\\n]*)(\\r?\\n)")) { m ->
                m.groupValues[1] + m.groupValues[2] + "a=fmtp:$payload " + merge("") + m.groupValues[2]
            }
        }
    }

    private fun merge(existing: String): String {
        val params = LinkedHashMap<String, String>()
        for (part in existing.split(";")) {
            val kv = part.trim()
            if (kv.isEmpty()) continue
            val i = kv.indexOf('=')
            if (i < 0) params[kv] = "" else params[kv.substring(0, i).trim()] = kv.substring(i + 1).trim()
        }
        params.putAll(PARAMS)
        return params.entries.joinToString(";") { if (it.value.isEmpty()) it.key else "${it.key}=${it.value}" }
    }
}
