package hu.ulpifex.mahjong.game

import hu.ulpifex.setapont.client.SetapontClient
import hu.ulpifex.setapont.client.SetapontClient.Result

/**
 * Which level may be played, and what happens at a locked one. The user's rules (2026-12-22): the levels already
 * reached stay open and finished ones can be replayed for free; every day 2 new levels open for free, also without
 * Sétapont; beyond that one Sétapont point opens the next 10, and only after the player said yes.
 *
 * The state itself (open levels, today's free ones, a purchase in progress) is kept by SetapontLevelGate. This
 * object only makes the decisions, so that they can be tested without a phone.
 */
object LevelAccess {

    sealed interface Step {
        /** Open already (or finished before): play it. */
        data object Play : Step

        /** Locked, and not the next one in line: [next] has to be opened first. */
        data class OpenFirst(val next: Int) : Step

        /** The next level in line, and today's free levels are not used up. */
        data object UseFree : Step

        /** The next level in line, but today's free levels are used up: it takes a Sétapont point. */
        data object AskForPoint : Step
    }

    fun step(level: Int, openUpTo: Int, freeLeftToday: Int): Step = when {
        level <= openUpTo -> Step.Play
        level != openUpTo + 1 -> Step.OpenFirst(openUpTo + 1)
        freeLeftToday > 0 -> Step.UseFree
        else -> Step.AskForPoint
    }

    sealed interface Offer {
        /** Sétapont is not installed (or is not the genuine one): no more levels today. */
        data object NoSetapont : Offer

        data class NotEnough(val stepsToNextPoint: Int?) : Offer

        /** The question to put to the player: open [first]–[last] for one point, having [balance] now. */
        data class Ask(val first: Int, val last: Int, val balance: Int) : Offer
    }

    /** What to tell the player about [first], the first locked level, from Sétapont's answer ([status]). */
    fun offer(status: SetapontClient.Status?, first: Int): Offer = when {
        status == null -> Offer.NoSetapont
        status.balance < 1 -> Offer.NotEnough(status.stepsToNextPoint)
        else -> Offer.Ask(first, first + maxOf(status.levelsPerPoint, 1) - 1, status.balance)
    }

    sealed interface Outcome {
        data class Opened(val first: Int, val last: Int, val balance: Int) : Outcome

        /** The points ran out in the meantime (in the other game, say). Nothing was taken. */
        data object NotEnough : Outcome

        /** Sétapont is gone or refused the game. Nothing was taken. */
        data object NotAvailable : Outcome

        /** The outcome is not known yet; the gate settles it later, never spending twice. */
        data object TryLater : Outcome
    }

    fun outcome(spend: SetapontClient.Spend): Outcome = when (spend.result) {
        // ALREADY_DONE: an interrupted purchase was settled, its levels are open and no new point was spent.
        Result.OK, Result.ALREADY_DONE -> Outcome.Opened(spend.firstLevel, spend.lastLevel, spend.balance)
        Result.NOT_ENOUGH_POINTS -> Outcome.NotEnough
        Result.NOT_INSTALLED, Result.NOT_ALLOWED -> Outcome.NotAvailable
        Result.UNAVAILABLE, Result.BAD_REQUEST, Result.NOT_FOUND -> Outcome.TryLater
    }

    /**
     * The highest level the player could play before the points came, kept open once: the level after the last one
     * finished ([reached]), or the saved game's level if that is higher.
     */
    fun alreadyOpen(reached: Int, savedLevel: Int?): Int = maxOf(reached, savedLevel ?: 1, 1)
}
