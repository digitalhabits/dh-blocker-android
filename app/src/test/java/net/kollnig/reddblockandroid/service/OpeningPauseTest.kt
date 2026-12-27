package net.kollnig.reddblockandroid.service

import org.junit.Assert.*
import org.junit.Test

class OpeningPauseTest {
    private val visits = OpeningVisits()

    @Test fun reconnectAndRepeatedEventsDoNotInterruptAnExistingVisit() {
        visits.adopt("app")
        assertFalse(visits.enter("app", 0, 0, blocked = false))
        visits.adopt("home")
        assertTrue(visits.enter("app", 0, 0, blocked = false))
        assertFalse(visits.enter("app", 1, 0, blocked = false))
    }

    @Test fun scheduleGateConsumesTheVisitEvenAfterUnlock() {
        assertFalse(visits.enter("app", 0, 0, blocked = true))
        assertFalse(visits.enter("app", 1, 0, blocked = false))
        visits.adopt("home")
        assertTrue(visits.enter("app", 2, 0, blocked = false))
    }

    @Test fun graceIsPerAppAndExpiryDoesNotInterruptAVisit() {
        val until = OpeningPause.graceUntil(100)
        assertEquals(600100L, until)
        assertFalse(visits.enter("a", until - 1, until, blocked = false))
        assertFalse(visits.enter("a", until, until, blocked = false))
        assertTrue(visits.enter("b", until, 0, blocked = false))
        assertTrue(visits.enter("a", until, until, blocked = false))
    }

    @Test fun countdownRequiresAnExplicitStartAndCannotRestart() {
        val timer = OpeningCountdown()
        assertNull(timer.remaining(10000))
        timer.start(10000)
        timer.start(12000)
        assertEquals(1L, timer.remaining(14999))
        assertEquals(0L, timer.remaining(15000))
    }
}
