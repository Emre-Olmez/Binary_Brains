package dev.binarybrains.rota

import java.util.TimeZone

internal const val DAILY_STEPS = 10_000
internal const val WEEKLY_STEPS = 70_000
internal data class GoalTotals(val today: Int, val week: Int, val streak: Int)

internal fun localDay(now: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()) =
    Math.floorDiv(now + zone.getOffset(now), 86_400_000L)

// Epoch day zero was Thursday. Count Monday through today, including any excess over 10,000.
internal fun goalTotals(today: Long, steps: (Long) -> Int): GoalTotals {
    val monday = today - Math.floorMod(today + 3, 7L)
    val daily = steps(today)
    var cursor = if (daily >= DAILY_STEPS) today else today - 1
    var streak = 0
    while (steps(cursor) >= DAILY_STEPS) {
        streak++
        cursor--
    }
    return GoalTotals(daily, (monday..today).sumOf(steps), streak)
}

// TYPE_STEP_COUNTER is cumulative. Establish a fresh baseline on every opt-in or reset.
internal class StepCounter {
    private var previous: Int? = null
    fun accept(value: Int): Int {
        val baseline = previous ?: value
        previous = value
        return (value - baseline).coerceAtLeast(0)
    }
}

internal fun Demo.sampleSteps(): GoalTotals {
    val samples = mine().filter { it.w.sport == 3 && it.w.source != 2 && !it.pending && !it.review }
        .groupingBy { it.w.day }.fold(0) { n, row -> n + row.w.distance.toInt() }
    // The simulation starts on a Monday (15 June 2026).
    return goalTotals(4L + day) { samples[(it - 4).toInt()] ?: 0 }
}
