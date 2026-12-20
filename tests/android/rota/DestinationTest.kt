package dev.binarybrains.rota

import org.junit.Assert.*
import org.junit.Test

class DestinationTest {
    @Test fun targetAndBoundsUsePublicCoordinatesOnly() {
        val lake = Demo().routes.first()
        val target = fixedTarget(lake)
        assertEquals(destinations.first(), target)
        assertNull(fixedTarget(null))
        assertNull(fixedTarget(lake.copy(location="Buluşma")))
        for (place in destinations) {
            assertTrue(place.embed.startsWith("https://www.openstreetmap.org/export/embed.html?bbox="))
            assertTrue(place.embed.endsWith("marker=${place.lat},${place.lon}"))
            assertFalse(place.embed.contains("Buluşma"))
            assertTrue(place.embed.contains("layer=mapnik"))
        }
    }
    @Test fun privacyAndActivityStates() {
        assertFalse(showMap(false, true))
        assertFalse(showMap(true, false))
        assertTrue(showMap(true, true))
        val s=Demo()
        assertTrue(s.start(1, 0, 3000))
        s.pause()
        assertEquals(3000L, s.session()!!.distance)
        assertEquals(30000L, s.finish()!!.units)
        assertNull(s.session())
    }
}
