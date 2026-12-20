package dev.binarybrains.rota

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 37])
class RotaTest {
    @Test fun distanceUsesMetrePrecision() {
        assertEquals(3250L, metres("3,25"))
        assertEquals(1L, metres("0.001"))
        assertEquals(200000L, metres("200"))
        for (input in listOf("0", "-1", "200,001", "1.2345", "", "NaN", "3e1")) {
            assertNull(metres(input))
        }
    }

    @Test fun retryPreservesIdentityAndAmount() {
        val command = Command.activity("event-a", 3250)
        assertEquals("/events/event-a/activities", command.path)
        assertEquals("""{"km":3.250}""", command.body)
        assertEquals(command, Command.restore(command.encode()))
        assertNotEquals(command.key, Command.activity("event-a", 3250).key)
        val donation = Command.donation("event-a", 30)
        assertEquals("""{"points":30}""", donation.body)
        assertEquals(donation, Command.restore(donation.encode()))
    }

    @Test fun viewUsesServerTotals() {
        val view = parseView("""{
            "actor":{"name":"Demo","id":"user-ayse","role":"user"},
            "events":[{"card":{"id":"event-a","title":"Göl","ngo":{"name":"STK"},
                "location":"","description":"","sport":"running","goalMetres":5000,
                "pointsPerKm":10,"participants":1,"sponsors":[],"pledgedKurus":5000,
                "transferredKurus":200,"endsOn":"2026-12-30"},
                "joined":true,"progressMetres":3000,"earned":30,"given":12}],
            "activities":[],"donations":[]
        }""")
        assertEquals(18L, view.events.single().available)
        assertEquals("3", km(view.events.single().progress))
        assertEquals("3,25", km(3250))
    }
}
