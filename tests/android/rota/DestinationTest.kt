package dev.binarybrains.rota

import org.junit.Assert.*
import org.junit.Test

class DestinationTest {
    @Test fun targetAndExternalLinkUsePublicCoordinatesOnly() {
        val lake = Demo().routes.first()
        assertEquals(destinations.first(), fixedTarget(lake))
        assertNull(fixedTarget(null))
        assertNull(fixedTarget(lake.copy(location="Buluşma")))
        for (place in destinations) {
            assertEquals(place, fixedTarget(lake.copy(location=place.name)))
            assertEquals("https://www.openstreetmap.org/?mlat=${place.lat}&mlon=${place.lon}#map=15/${place.lat}/${place.lon}", place.url)
        }
    }

    @Test fun onlyRunningForegroundSessionsWithConsentCanReadLocation() {
        assertFalse(showDistance(false, true, false))
        assertFalse(showDistance(true, false, false))
        assertFalse(showDistance(true, true, true))
        assertTrue(showDistance(true, true, false))
        val s=Demo()
        assertTrue(s.start(1, 0, 3000))
        s.pause()
        assertEquals(3000L, s.session()!!.distance)
        assertEquals(30000L, s.finish()!!.units)
        assertNull(s.session())
    }
}
