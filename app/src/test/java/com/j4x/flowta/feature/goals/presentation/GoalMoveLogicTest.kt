package com.j4x.flowta.feature.goals.presentation

import com.j4x.flowta.feature.accounts.domain.model.Account
import com.j4x.flowta.feature.accounts.domain.model.AccountType
import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.MonthlySuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalMoveLogicTest {

    private val goal = Goal("g", "Viaje", 1_500_000.0, 600_000.0, null, 1)
    private val account = Account("a", "Nequi", AccountType.DIGITAL_WALLET, 1_000_000.0, null, null, 1)

    @Test
    fun contributeNeedsAPositiveAmountAndAnAccount() {
        assertTrue(canMove(GoalMoveKind.CONTRIBUTE, goal, account, 150_000.0))
        assertFalse(canMove(GoalMoveKind.CONTRIBUTE, goal, account, 0.0))
        assertFalse(canMove(GoalMoveKind.CONTRIBUTE, goal, account, null))
        assertFalse(canMove(GoalMoveKind.CONTRIBUTE, goal, null, 150_000.0))
    }

    @Test
    fun contributeCannotExceedTheAccountBalance() {
        assertTrue(canMove(GoalMoveKind.CONTRIBUTE, goal, account, 1_000_000.0))
        assertFalse(canMove(GoalMoveKind.CONTRIBUTE, goal, account, 1_000_001.0))
    }

    @Test
    fun contributeMayExceedWhatTheGoalStillLacks() {
        assertTrue(canMove(GoalMoveKind.CONTRIBUTE, goal, account, 950_000.0))
    }

    @Test
    fun withdrawCannotExceedWhatTheGoalHolds() {
        assertTrue(canMove(GoalMoveKind.WITHDRAW, goal, account, 600_000.0))
        assertFalse(canMove(GoalMoveKind.WITHDRAW, goal, account, 600_001.0))
    }

    @Test
    fun withdrawIgnoresTheAccountBalance() {
        val empty = account.copy(balance = 0.0)
        assertTrue(canMove(GoalMoveKind.WITHDRAW, goal, empty, 100_000.0))
    }

    @Test
    fun withdrawNeedsAPositiveAmountAndAnAccount() {
        assertFalse(canMove(GoalMoveKind.WITHDRAW, goal, account, 0.0))
        assertFalse(canMove(GoalMoveKind.WITHDRAW, goal, null, 1.0))
    }

    @Test
    fun previewAfterAContribution() {
        assertEquals(MovePreview(750_000.0, 50), movePreview(GoalMoveKind.CONTRIBUTE, goal, 150_000.0))
    }

    @Test
    fun previewAfterAWithdrawal() {
        assertEquals(MovePreview(500_000.0, 33), movePreview(GoalMoveKind.WITHDRAW, goal, 100_000.0))
    }

    @Test
    fun previewClampsAtZeroAndAtOneHundredPercent() {
        assertEquals(MovePreview(0.0, 0), movePreview(GoalMoveKind.WITHDRAW, goal, 9_000_000.0))
        assertEquals(100, movePreview(GoalMoveKind.CONTRIBUTE, goal, 9_000_000.0).percent)
    }

    @Test
    fun previewIgnoresNegativeAmounts() {
        assertEquals(MovePreview(600_000.0, 40), movePreview(GoalMoveKind.CONTRIBUTE, goal, -5.0))
    }

    @Test
    fun contributeChipsOfferTheSuggestionAndCompleting() {
        val chips = moveChips(GoalMoveKind.CONTRIBUTE, goal, MonthlySuggestion(7, 900_000.0 / 7))

        assertEquals(listOf(MoveChip("Sugerido", 128_600.0), MoveChip("Completar", 900_000.0)), chips)
    }

    @Test
    fun contributeChipsWithoutSuggestionOnlyOfferCompleting() {
        assertEquals(listOf(MoveChip("Completar", 900_000.0)), moveChips(GoalMoveKind.CONTRIBUTE, goal, null))
    }

    @Test
    fun aReachedGoalOffersNoContributeChips() {
        val reached = goal.copy(currentAmount = 1_500_000.0)
        assertEquals(emptyList<MoveChip>(), moveChips(GoalMoveKind.CONTRIBUTE, reached, null))
    }

    @Test
    fun withdrawChipOffersEverythingSaved() {
        assertEquals(listOf(MoveChip("Todo", 600_000.0)), moveChips(GoalMoveKind.WITHDRAW, goal, null))
    }

    @Test
    fun withdrawHasNoChipWhenNothingIsSaved() {
        assertEquals(emptyList<MoveChip>(), moveChips(GoalMoveKind.WITHDRAW, goal.copy(currentAmount = 0.0), null))
    }
}
