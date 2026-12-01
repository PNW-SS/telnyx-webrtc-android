package com.telnyx.webrtc.sdk.peer

/** ICE candidates in the local description that will actually go out in the answer. */
internal class AnswerAudioRoutes(sdp: String) {
    private val media = sdp.splitToSequence("\nm=").firstOrNull {
        it.removePrefix("m=").startsWith("audio ")
    }
    // Preserve the SDK's fallback for descriptions without a separate audio section.
    private val audio = media ?: sdp
    private val direct = audio.contains(" typ srflx")
    private val relay = audio.contains(" typ relay")
    val hasServerCandidate = direct || relay

    fun ready(initialAnswer: Boolean, quiet: Boolean, waitedMax: Boolean): Boolean {
        // The first pickup can send both a public address and a relay fallback in one answer.
        // Video candidates and late extra addresses need not delay that answer.
        if (initialAnswer && media != null && direct && relay) return true
        return quiet && (hasServerCandidate || waitedMax)
    }
}
