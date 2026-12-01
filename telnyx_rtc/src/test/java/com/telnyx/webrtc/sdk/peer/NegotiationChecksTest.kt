package com.telnyx.webrtc.sdk.peer

import io.mockk.every
import io.mockk.mockk
import java.util.Timer
import java.util.TimerTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NegotiationChecksTest {
    private val ticks = mutableListOf<TimerTask>()
    private val events = mutableListOf<TimerTask>()
    private val checks = NegotiationChecks {
        mockk<Timer>(relaxed = true).also { timer ->
            every { timer.schedule(capture(ticks), any<Long>(), any<Long>()) } returns Unit
            every { timer.schedule(capture(events), any<Long>()) } returns Unit
        }
    }

    @Test fun readyRoutesSendOnceBeforePeriodicTick() {
        var both = false
        var count = 0
        checks.start(300, true, { both }, { count++ })
        events.single().run()
        checks.serverCandidateAdded()
        both = true
        checks.serverCandidateAdded()
        events[1].run()
        assertEquals(1, count)
        events[2].run()
        ticks.single().run()
        assertEquals(1, count)
    }

    @Test fun eventsOnlyFastTrackInitialAnswersAndCannotCompleteReplacedOrCancelledWaits() {
        var count = 0
        checks.start(300, true, { true }, { count++ })
        checks.start(300, false, { true }, { count++ })
        checks.serverCandidateAdded()
        assertEquals(1, events.size)
        events.single().run()
        ticks.first().run()
        assertEquals(0, count)
        checks.close()
        checks.start(300, true, { true }, { count++ })
        assertEquals(1, events.size)
        ticks.last().run()
        assertEquals(0, count)
    }

    @Test fun closingDuringSdpReadSuppressesTheAnswer() {
        var sent = false
        checks.start(300, true, {
            checks.close()
            true
        }, { sent = true })
        events.single().run()
        assertEquals(false, sent)
    }

    @Test fun periodicFallbackStillRunsWhenCandidateCheckCannotFinish() {
        var sent = false
        checks.start(300, true, { periodic -> periodic }, { sent = true })
        events.single().run()
        assertEquals(false, sent)
        ticks.single().run()
        assertTrue(sent)
    }
}
