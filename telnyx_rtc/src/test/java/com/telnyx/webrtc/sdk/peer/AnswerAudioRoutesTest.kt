package com.telnyx.webrtc.sdk.peer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerAudioRoutesTest {
    private val direct = "a=candidate:1 1 udp 123 192.0.2.1 45000 typ srflx\r\n"
    private val relay = "a=candidate:2 1 udp 122 192.0.2.2 46000 typ relay\r\n"
    private val audio = "m=audio 9 RTP/SAVPF 111\r\n"
    private val video = "m=video 9 RTP/SAVPF 96\r\n"

    @Test fun initialAnswerCanSendBothRoutesBeforeIceSettles() {
        val routes = AnswerAudioRoutes("v=0\r\n" + audio + direct + relay)
        assertTrue(routes.ready(initialAnswer = true, quiet = false, waitedMax = false))
        assertFalse(routes.ready(initialAnswer = false, quiet = false, waitedMax = false))
        assertTrue(routes.ready(initialAnswer = false, quiet = true, waitedMax = false))
    }

    @Test fun singleAudioRouteUsesQuietWindowEvenWhenVideoHasBoth() {
        for (candidate in listOf(direct, relay)) {
            val routes = AnswerAudioRoutes(audio + candidate + video + direct + relay)
            assertFalse(routes.ready(initialAnswer = true, quiet = false, waitedMax = false))
            assertTrue(routes.ready(initialAnswer = true, quiet = true, waitedMax = false))
        }
    }

    @Test fun hostOnlyAudioRetainsTimeoutFallback() {
        val routes = AnswerAudioRoutes(audio + "a=candidate:3 1 udp 121 10.0.0.1 47000 typ host\r\n" + video + direct + relay)
        assertFalse(routes.ready(initialAnswer = true, quiet = true, waitedMax = false))
        assertFalse(routes.ready(initialAnswer = true, quiet = false, waitedMax = true))
        assertTrue(routes.ready(initialAnswer = true, quiet = true, waitedMax = true))
    }
}
