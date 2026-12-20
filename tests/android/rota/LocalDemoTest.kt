package dev.binarybrains.rota

import org.junit.Assert.*
import org.junit.Test
import java.io.*

class LocalDemoTest {
    private fun Demo.runSample(distance: Long = 3000, sport: Int = 1, source: Int = 0) {
        check(start(sport, source, distance))
        pause()
        check(session()!!.paused)
        pause()
        check(finish() != null)
    }

    @Test fun rehearsalAndPrivacy() {
        val s = Demo()
        assertFalse(s.start(1, 2, 3000))
        assertTrue(s.join(0))
        assertFalse(s.join(1))
        assertEquals(0L, s.bound(0))
        s.runSample(source = 2)
        s.replay(false)
        assertEquals(30000L, s.bound(0))
        assertEquals(20000L, s.free())
        assertFalse(s.give(0,31,0,0))
        assertTrue(s.give(0,30,0,0))
        assertFalse(s.give(0,30,0,0))
        assertEquals(1000L, s.total(0))
        assertEquals(20000L, s.free())
        assertFalse(s.advance(0, 0))
        assertTrue(s.advance(0, 2))
        assertTrue(s.advance(0, 3, true))
        assertFalse(s.advance(0, 2))
        assertTrue(s.results().isEmpty())
        assertTrue(s.advance(0, 3))
        assertTrue(s.advance(0, 3))
        assertFalse(s.advance(0, 3))
        assertEquals(1, s.results().size)
        s.user = 1
        assertTrue(s.results().isEmpty())
        assertEquals(0L, s.bound(0))
        assertTrue(s.join(0))
        s.runSample(5000)
        assertEquals(5000L,s.progress(0))
        s.user = 0
        assertEquals(3000L,s.progress(0))
    }

    @Test fun limitsAndFractions() {
        for (sport in 0..2) {
            val s = Demo()
            s.runSample(5000,sport)
            assertEquals(if (sport == 2) 25000L else 50000L,s.daily())
        }
        val s = Demo()
        s.runSample(12000)
        assertEquals(100000L,s.daily())
        s.nextDay()
        s.runSample(5000,3)
        assertEquals(50000L,s.daily())
        s.nextDay()
        s.runSample(50)
        s.runSample(50)
        assertEquals(1000L,s.daily())
        assertTrue(s.join(2))
        s.runSample(12000,0)
        assertEquals(120000L,s.bound(0))
        s.runSample(68000,0)
        s.leave(2)
        assertNull(s.active())
        assertEquals(800000L,s.bound(0))
        assertFalse(s.give(1,800,0,0))
    }

    @Test fun plannedManualAndOffline() {
        val s = Demo()
        s.tracking[0] = false
        assertFalse(s.start(1, 0, 3000))
        assertFalse(s.start(1, 2, 3000))
        assertTrue(s.create(Route("Yarın",0,1,5000,1,30,personal=true,owner=0)))
        assertNull(s.active())
        s.nextDay()
        assertNotNull(s.active())
        s.online=false
        s.runSample(source=2)
        assertEquals(0L,s.bound(0))
        assertFalse(s.give(0,0,5,0))
        val bytes=ByteArrayOutputStream().apply { ObjectOutputStream(this).use { it.writeObject(s) } }
        val saved=ObjectInputStream(bytes.toByteArray().inputStream()).use { it.readObject() as Demo }
        saved.user=1
        saved.online=true
        saved.sync()
        assertTrue(saved.mine().isEmpty())
        saved.user=0
        assertTrue(saved.mine().single().pending)
        saved.sync()
        saved.sync()
        saved.replay(true)
        assertEquals(30000L,saved.bound(0))
        assertTrue(saved.give(0,20,10,0))
        assertEquals(10000L,saved.free())
        assertEquals(10000L,saved.bound(0))
    }
    @Test fun ownershipOnsiteAndNewPeriod() {
        val s=Demo()
        assertTrue(s.create(Route("Sabah",1,1,5000,0,0,onsite=true,location="İskele",owner=0)))
        s.user=1
        s.cancel(4)
        assertTrue(s.join(4))
        s.runSample(source=2)
        assertEquals("Yarım kaldı",s.status(4))
        assertNull(s.active())
        assertEquals(30000L,s.bound(1))
        assertTrue(s.give(1,30,0,0))
        assertTrue(s.advance(1,2))
        assertFalse(s.advance(1,3))
        assertTrue(s.advance(1,4))
        assertTrue(s.advance(1,4))
        s.user=0
        assertTrue(s.results().isEmpty())
        assertTrue(s.give(1,0,10,0))
        assertEquals(10L,s.total(1))
        assertEquals(30L,s.total(1,1))
        assertTrue(s.results().isEmpty())
    }

    @Test fun constraintsAndDifferentSport() {
        val s=Demo()
        assertFalse(s.create(Route("Hatalı",0,0,5000,0,1,onsite=true,owner=0)))
        assertTrue(s.join(0))
        s.runSample(3000,2)
        assertEquals(0L,s.daily())
        assertEquals(0L,s.bound(0))
        s.runSample(6000)
        assertEquals(5000L,s.progress(0))
        assertNull(s.active())
        s.runSample(5000)
        s.replay(false)
        assertEquals(50000L,s.daily())
        assertEquals(50000L,s.bound(0))
        assertEquals(3,s.mine().size)
    }
}
