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

        /**
         * An earlier purchase is still unsettled and Sétapont cannot tell now whether it was booked (it is being
         * updated, say). No new purchase starts until it can: the point may already be spent.
         */
        data object PendingTryLater : Outcome
    }

    /** What a purchase ended with; [pending]: the gate still keeps an unsettled purchase afterwards. */
    fun outcome(spend: SetapontClient.Spend, pending: Boolean): Outcome {
        val result = spend.result
        return when {
            // ALREADY_DONE: an interrupted purchase was settled, its levels are open and no new point was spent.
            result == Result.OK || result == Result.ALREADY_DONE ->
                Outcome.Opened(spend.firstLevel, spend.lastLevel, spend.balance)
            pending -> Outcome.PendingTryLater
            result == Result.NOT_ENOUGH_POINTS -> Outcome.NotEnough
            result == Result.NOT_INSTALLED || result == Result.NOT_ALLOWED -> Outcome.NotAvailable
            else -> Outcome.TryLater // UNAVAILABLE, BAD_REQUEST, NOT_FOUND
        }
    }

    /** Levels open on a fresh install (the user's decision, 2026-12-22: "Yes, 10 levels"). */
    const val FRESH_START_LEVELS = 10

    /**
     * The levels open from the start, taken over once (at the first start of 1.5.1 or later): the level after the
     * last one finished ([reached]) or the saved game's level, whichever is higher, but at least
     * [FRESH_START_LEVELS].
     */
    fun alreadyOpen(reached: Int, savedLevel: Int?): Int = maxOf(reached, savedLevel ?: 1, FRESH_START_LEVELS)
}
