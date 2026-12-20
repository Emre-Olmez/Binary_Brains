package dev.binarybrains.rota

import org.junit.Assert.*
import org.junit.Test

class LocalDemoTest {
    @Test fun joinProgressAndConfirmedDonation() {
        val s = LocalDemo()
        assertEquals(0L, s.events().first().available)
        s.join("event-a")
        assertEquals(0L, s.events().first().available)
        s.record("event-a", 3000)
        assertEquals(30L, s.events().first().available)
        assertFalse(s.give("event-a", 31))
        assertTrue(s.give("event-a", 30))
        assertFalse(s.give("event-a", 30))
        assertEquals(10000L, s.used("event-a"))
        s.record("event-a", 3000)
        assertEquals(5000L, s.events().first().progress)
        assertEquals(20L, s.events().first().available)
        s.account = 1
        assertTrue(s.history().isEmpty())
    }
    @Test fun noSponsorKeepsPoints() {
        val s = LocalDemo()
        s.join("event-b")
        s.record("event-b", 4000)
        assertFalse(s.give("event-b", 20))
        assertEquals(20L, s.events().last().available)
    }
}
