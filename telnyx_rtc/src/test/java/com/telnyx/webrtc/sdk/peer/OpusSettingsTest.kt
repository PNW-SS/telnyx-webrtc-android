package com.telnyx.webrtc.sdk.peer

import kotlin.test.assertEquals
import org.junit.Test

class OpusSettingsTest {
    @Test
    fun `replaces Telnyx's bitrate and adds DTX without duplicating keys`() {
        val sdp = "m=audio 1 RTP/SAVPF 102 101\r\na=rtpmap:102 opus/48000/2\r\n" +
            "a=fmtp:102 useinbandfec=1; maxaveragebitrate=30000; maxplaybackrate=48000; ptime=20\r\n" +
            "a=rtpmap:101 telephone-event/8000\r\n"
        assertEquals(
            "m=audio 1 RTP/SAVPF 102 101\r\na=rtpmap:102 opus/48000/2\r\n" +
                "a=fmtp:102 useinbandfec=1;maxaveragebitrate=20000;maxplaybackrate=48000;ptime=20;usedtx=1\r\n" +
                "a=rtpmap:101 telephone-event/8000\r\n",
            OpusSettings.tune(sdp),
        )
    }

    @Test
    fun `adds an fmtp line when Opus has none`() {
        val sdp = "a=rtpmap:111 opus/48000/2\r\na=rtpmap:0 PCMU/8000\r\n"
        assertEquals(
            "a=rtpmap:111 opus/48000/2\r\na=fmtp:111 maxaveragebitrate=20000;usedtx=1;useinbandfec=1\r\na=rtpmap:0 PCMU/8000\r\n",
            OpusSettings.tune(sdp),
        )
    }

    @Test
    fun `leaves an SDP without Opus alone`() {
        val sdp = "a=rtpmap:9 G722/8000\r\n"
        assertEquals(sdp, OpusSettings.tune(sdp))
    }
}
