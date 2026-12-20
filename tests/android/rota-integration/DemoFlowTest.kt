package dev.binarybrains.rota

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Run only against a disposable instance inside the same isolated network namespace.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37])
class DemoFlowTest {
    @Test fun participationAndDonationAreScopedAndRetryable() {
        val api = RotaApi()
        val actor = "user-ayse"
        fun event() = api.view(actor).events.first { it.id == "event-a" }

        assertFalse(event().joined)
        assertThrows(Rejected::class.java) { api.send(actor, Command.activity("event-a", 3000)) }
        api.send(actor, Command.join("event-a"))
        assertEquals(0L, event().available)
        val activity = Command.activity("event-a", 3000)
        api.send(actor, activity)
        api.send(actor, Command.restore(activity.encode()))
        assertEquals(30L, event().available)
        assertEquals(3000L, event().progress)
        assertThrows(Rejected::class.java) { api.send(actor, Command.donation("event-a", 31)) }
        val donation = Command.donation("event-a", 30)
        api.send(actor, donation)
        api.send(actor, Command.restore(donation.encode()))
        assertEquals(0L, event().available)
        assertEquals(30L, event().given)
        assertEquals(2, api.view(actor).history.size)
        assertTrue(api.view("user-mert").history.isEmpty())
    }
}
