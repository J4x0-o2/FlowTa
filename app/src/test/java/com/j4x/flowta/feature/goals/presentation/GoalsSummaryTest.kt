package com.j4x.flowta.feature.goals.presentation

import com.j4x.flowta.feature.goals.domain.model.Goal
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalsSummaryTest {

    private fun goal(id: String, target: Double, saved: Double) = Goal(id, id, target, saved, null, 1)

    @Test
    fun addsUpSavedTargetAndWhatIsLeft() {
        val s = summarizeGoals(listOf(goal("a", 1_500_000.0, 600_000.0), goal("b", 4_000_000.0, 200_000.0)))

        assertEquals(GoalsSummary(saved = 800_000.0, target = 5_500_000.0, remaining = 4_700_000.0, count = 2), s)
    }

    @Test
    fun aReachedGoalContributesNothingToWhatIsLeft() {
        val s = summarizeGoals(listOf(goal("a", 900_000.0, 900_000.0), goal("b", 1_000_000.0, 400_000.0)))

        assertEquals(600_000.0, s.remaining, 0.0)
        assertEquals(2, s.count)
    }

    @Test
    fun noGoalsIsAllZeros() {
        assertEquals(GoalsSummary(0.0, 0.0, 0.0, 0), summarizeGoals(emptyList()))
    }

    @Test
    fun countReadsInSpanish() {
        assertEquals("1 meta", goalsCount(1))
        assertEquals("2 metas", goalsCount(2))
        assertEquals("0 metas", goalsCount(0))
    }
}
