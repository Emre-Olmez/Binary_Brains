package dev.binarybrains.rota

import org.junit.Assert.*
import org.junit.Test
import java.util.TimeZone

class StepGoalsTest {
    @Test fun onlyIncrementsAfterRegistrationCountAndResetDoesNotSubtract() {
        val counter=StepCounter()
        assertEquals(0, counter.accept(9200))
        assertEquals(125, counter.accept(9325))
        assertEquals(0, counter.accept(9325))
        assertEquals(0, counter.accept(5))
        assertEquals(1, counter.accept(6))
    }

    @Test fun mondayResetsWeekAndMidnightOnlyResetsToday() {
        val days=(4L..10L).associateWith { 10000 }
        val sunday=goalTotals(10) { days[it] ?: 0 }
        assertEquals(10000, sunday.today)
        assertEquals(70000, sunday.week)
        assertEquals(7, sunday.streak)
        assertEquals(GoalTotals(0,0,7), goalTotals(11){ days[it] ?: 0 })
        assertEquals(GoalTotals(0,0,0), goalTotals(12){ days[it] ?: 0 })
        assertEquals(GoalTotals(0,10000,1),goalTotals(5){ if(it==4L) 10000 else 0 })
        val zone=TimeZone.getTimeZone("GMT+03:00")
        assertEquals(0L,localDay(21*3600000L-1,zone))
        assertEquals(1L,localDay(21*3600000L,zone))
    }

    @Test fun goalsDoNotDependOnEventOrDoubleAward() {
        val s=Demo()
        assertTrue(s.join(0))
        val totals=goalTotals(6){ if(it in 4L..6L) 12000 else 0 }
        assertEquals(12000,totals.today)
        assertEquals(36000,totals.week)
        assertEquals(20000L,s.free())
        assertEquals(0L,s.bound(0))
        assertEquals(0L,s.progress(0))
    }

    @Test fun simulatedStepsExcludeDistanceAndOtherProfiles() {
        val s=Demo()
        assertTrue(s.start(3,0,5000))
        s.finish()
        assertTrue(s.join(0))
        assertTrue(s.start(3,0,5000))
        assertEquals(0L,s.finish()!!.units)
        assertEquals(0L,s.progress(0))
        assertTrue(s.start(1,2,3000))
        s.finish()
        assertEquals(GoalTotals(10000,10000,1),s.sampleSteps())
        s.nextDay()
        assertEquals(GoalTotals(0,10000,1),s.sampleSteps())
        s.user=1
        assertEquals(GoalTotals(0,0,0),s.sampleSteps())
    }
}
