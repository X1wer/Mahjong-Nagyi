package hu.ulpifex.mahjong.game

import hu.ulpifex.mahjong.game.LevelAccess.Offer
import hu.ulpifex.mahjong.game.LevelAccess.Outcome
import hu.ulpifex.mahjong.game.LevelAccess.Step
import hu.ulpifex.setapont.client.SetapontClient
import hu.ulpifex.setapont.client.SetapontClient.Result
import org.junit.Assert.assertEquals
import org.junit.Test

class LevelAccessTest {
    @Test
    fun `open and finished levels are played for free`() {
        assertEquals(Step.Play, LevelAccess.step(1, 40, 0))
        assertEquals(Step.Play, LevelAccess.step(12, 40, 0))
        assertEquals(Step.Play, LevelAccess.step(40, 40, 0))
    }

    @Test
    fun `the next locked level takes a free one first`() {
        assertEquals(Step.UseFree, LevelAccess.step(41, 40, 2))
        assertEquals(Step.UseFree, LevelAccess.step(41, 40, 1))
    }

    @Test
    fun `without free ones left the next level needs a point`() {
        assertEquals(Step.AskForPoint, LevelAccess.step(41, 40, 0))
    }

    @Test
    fun `only the next level in line can be opened`() {
        assertEquals(Step.OpenFirst(41), LevelAccess.step(42, 40, 2))
        assertEquals(Step.OpenFirst(41), LevelAccess.step(60, 40, 0))
    }

    @Test
    fun `the endless levels after the crafted ones are locked the same way`() {
        val last = Levels.craftedCount
        assertEquals(Step.UseFree, LevelAccess.step(last + 1, last, 1))
        assertEquals(Step.AskForPoint, LevelAccess.step(last + 1, last, 0))
        assertEquals(Step.OpenFirst(last + 1), LevelAccess.step(last + 5, last, 2))
        assertEquals(Step.Play, LevelAccess.step(last + 9, last + 10, 0))
    }

    @Test
    fun `without Setapont no point can be spent`() {
        assertEquals(Offer.NoSetapont, LevelAccess.offer(null, 41))
    }

    @Test
    fun `with no points the steps to the next point are told`() {
        val status = SetapontClient.Status(balance = 0, levelsPerPoint = 10, stepsPerPoint = 1000, stepsToNextPoint = 350)
        assertEquals(Offer.NotEnough(350), LevelAccess.offer(status, 41))
    }

    @Test
    fun `with points the question names the next levels`() {
        val status = SetapontClient.Status(balance = 3, levelsPerPoint = 10, stepsPerPoint = 1000, stepsToNextPoint = 1000)
        assertEquals(Offer.Ask(41, 50, 3), LevelAccess.offer(status, 41))
        // Sétapont decides how many levels a point opens.
        assertEquals(Offer.Ask(41, 45, 3), LevelAccess.offer(status.copy(levelsPerPoint = 5), 41))
        assertEquals(Offer.Ask(41, 41, 3), LevelAccess.offer(status.copy(levelsPerPoint = 0), 41))
    }

    @Test
    fun `a booked purchase opens its levels`() {
        val ok = SetapontClient.Spend(Result.OK, balance = 2, firstLevel = 41, levels = 10)
        assertEquals(Outcome.Opened(41, 50, 2), LevelAccess.outcome(ok, pending = false))
        // An interrupted purchase settled later: the same levels, and no point was taken again.
        assertEquals(Outcome.Opened(41, 50, 2), LevelAccess.outcome(ok.copy(result = Result.ALREADY_DONE), pending = false))
    }

    @Test
    fun `a refused purchase opens nothing`() {
        fun outcome(result: Result) = LevelAccess.outcome(SetapontClient.Spend(result, 0, 41, 0), pending = false)
        assertEquals(Outcome.NotEnough, outcome(Result.NOT_ENOUGH_POINTS))
        assertEquals(Outcome.NotAvailable, outcome(Result.NOT_INSTALLED))
        assertEquals(Outcome.NotAvailable, outcome(Result.NOT_ALLOWED))
        assertEquals(Outcome.TryLater, outcome(Result.UNAVAILABLE))
        assertEquals(Outcome.TryLater, outcome(Result.BAD_REQUEST))
        assertEquals(Outcome.TryLater, outcome(Result.NOT_FOUND))
    }

    @Test
    fun `while an earlier purchase is unsettled the player is asked to try again later`() {
        // Sétapont is being updated or cannot be reached: the earlier purchase may already have cost a point.
        for (result in listOf(Result.UNAVAILABLE, Result.NOT_INSTALLED, Result.NOT_ALLOWED, Result.BAD_REQUEST)) {
            assertEquals(result.name, Outcome.PendingTryLater, LevelAccess.outcome(SetapontClient.Spend(result, 0, 41, 0), pending = true))
        }
        // Once it is settled, its levels open, whatever is still pending.
        val settled = SetapontClient.Spend(Result.ALREADY_DONE, balance = 3, firstLevel = 41, levels = 10)
        assertEquals(Outcome.Opened(41, 50, 3), LevelAccess.outcome(settled, pending = true))
    }

    @Test
    fun `the levels reached before the points stay open`() {
        assertEquals(41, LevelAccess.alreadyOpen(reached = 41, savedLevel = 40))
        assertEquals(41, LevelAccess.alreadyOpen(reached = 41, savedLevel = null))
        assertEquals(12, LevelAccess.alreadyOpen(reached = 10, savedLevel = 12))
        assertEquals(11, LevelAccess.alreadyOpen(reached = 11, savedLevel = null))
    }

    @Test
    fun `a fresh install starts with 10 open levels`() {
        assertEquals(10, LevelAccess.alreadyOpen(reached = 1, savedLevel = null))
        assertEquals(10, LevelAccess.alreadyOpen(reached = 0, savedLevel = null))
        assertEquals(10, LevelAccess.alreadyOpen(reached = 4, savedLevel = 5))
        // Then level 11 comes from the day's free ones.
        assertEquals(LevelAccess.Step.UseFree, LevelAccess.step(11, LevelAccess.alreadyOpen(1, null), 2))
    }
}
