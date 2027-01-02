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

    @Test fun websitesMatchWholeLabelsWithoutCollidingWithAppPackages() {
        val key = OpeningPause.websiteKey("example.com")
        val selected = setOf("com.example", key)
        assertEquals(key, OpeningPause.matchWebsite("example.com", selected))
        assertEquals(key, OpeningPause.matchWebsite("a.b.example.com", selected))
        assertNull(OpeningPause.matchWebsite("notexample.com", selected))
        assertNull(OpeningPause.matchWebsite("example.com.other.org", selected))
        assertNull(OpeningPause.matchWebsite("com.example", selected))
    }

    @Test fun nestedSelectionsShareGraceUntilLeavingTheSite() {
        val parent = OpeningPause.websiteKey("example.com")
        val nested = OpeningPause.websiteKey("m.example.com")
        val selected = setOf(nested, parent)
        fun enter(host: String, now: Long): Boolean {
            val site = requireNotNull(OpeningPause.matchWebsite(host, selected))
            return visits.enter(site, now, if (site == parent) 100 else 0, blocked = false)
        }
        assertFalse(enter("m.example.com", 99))
        assertFalse(enter("news.example.com", 101))
        visits.adopt(null)
        assertTrue(enter("example.com", 102))
        assertEquals(nested, OpeningPause.matchWebsite("m.example.com", setOf(nested)))
        assertNull(OpeningPause.matchWebsite("example.com", setOf(nested)))
    }

    @Test fun countdownRequiresAnExplicitStartAndCannotRestart() {
        val timer = OpeningCountdown()
        assertNull(timer.remaining(10000))
        timer.start(10000)
        timer.start(12000)
        assertEquals(1L, timer.remaining(19999))
        assertEquals(0L, timer.remaining(20000))
    }
}
