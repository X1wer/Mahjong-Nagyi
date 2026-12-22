package hu.ulpifex.mahjong.ui

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.ulpifex.mahjong.data.Settings
import hu.ulpifex.mahjong.data.Store
import hu.ulpifex.mahjong.game.Board
import hu.ulpifex.mahjong.game.Dealer
import hu.ulpifex.mahjong.game.LevelAccess
import hu.ulpifex.mahjong.game.Levels
import hu.ulpifex.mahjong.game.SavedGame
import hu.ulpifex.mahjong.game.Solver
import hu.ulpifex.mahjong.game.Tile
import hu.ulpifex.setapont.client.SetapontClient
import hu.ulpifex.setapont.client.SetapontLevelGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class Screen { HOME, LEVELS, GAME, SETTINGS, HELP }

data class GameState(
    val level: Int,
    val total: Int,
    val tiles: List<Tile>,
    val selected: Int? = null,
    val hint: Pair<Int, Int>? = null,
    val won: Boolean = false,
)

enum class MessageKind {
    NOT_FREE, NOT_SAME, SHUFFLED, RELOCATED, NOTHING_TO_UNDO, HINT, NO_PAIRS, DEAD_END,

    /** A free new level was opened; args: how many free ones are left today. */
    FREE_LEVEL,

    /** A Sétapont point opened new levels; args: first, last, points left. */
    OPENED,
}

data class Message(val kind: MessageKind, val serial: Int, val args: List<Int> = emptyList())

/** The panel shown at a locked level. */
sealed interface AccessDialog {
    data class OpenFirst(val next: Int) : AccessDialog
    data object NoSetapont : AccessDialog
    data class NotEnough(val stepsToNextPoint: Int?) : AccessDialog
    data class Ask(val level: Int, val first: Int, val last: Int, val balance: Int) : AccessDialog
    data object NotAvailable : AccessDialog
    data object TryLater : AccessDialog

    /** An earlier purchase is unsettled and Sétapont cannot tell now whether it was booked. */
    data object PendingTryLater : AccessDialog
}

sealed interface GameEvent {
    data class Matched(val a: Tile, val b: Tile) : GameEvent
    data class NotFree(val id: Int) : GameEvent
    data object Selected : GameEvent
    data object Shuffled : GameEvent
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val sounds = Sounds(app)
    private val setapont = SetapontClient(app)
    private val gate = SetapontLevelGate(app, setapont)

    var screen by mutableStateOf(Screen.HOME)
        private set
    var settings by mutableStateOf(store.loadSettings())
        private set

    /** The level after the highest one finished. */
    var reached by mutableIntStateOf(store.reached)
        private set

    /** The highest open level. */
    var openUpTo by mutableIntStateOf(gate.unlockedUpTo)
        private set
    var completed by mutableStateOf(store.completed)
        private set
    var game by mutableStateOf<GameState?>(null)
        private set
    var message by mutableStateOf<Message?>(null)
        private set
    var canUndo by mutableStateOf(false)
        private set
    var access by mutableStateOf<AccessDialog?>(null)
        private set

    /** Sétapont is being asked to spend a point. */
    var buying by mutableStateOf(false)
        private set

    private val history = ArrayList<List<Tile>>()
    private var serial = 0
    private var hintJob: Job? = null
    private var accessJob: Job? = null
    private val gateReady: Job

    private val _events = MutableSharedFlow<GameEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<GameEvent> get() = _events

    init {
        sounds.enabled = settings.sound
        val saved = store.loadGame()
        saved?.let { game = GameState(it.level, it.total, it.tiles) }
        gateReady = viewModelScope.launch {
            withContext(Dispatchers.IO) {
                // Only the very first start counts: the levels played so far stay open (grandma is around 40).
                gate.adoptOpenLevelsOnce(LevelAccess.alreadyOpen(store.reached, saved?.level))
                gate.recoverPending()
            }
            openUpTo = gate.unlockedUpTo
        }
    }

    /** The level the big button on the home screen opens. */
    val nextLevel: Int get() = game?.takeIf { !it.won }?.level ?: reached

    val hasGameInProgress: Boolean get() = game?.let { !it.won } == true

    fun open(target: Screen) {
        screen = target
    }

    fun back() {
        screen = Screen.HOME
    }

    fun updateSettings(new: Settings) {
        settings = new
        sounds.enabled = new.sound
        store.saveSettings(new)
    }

    fun continueGame() {
        if (hasGameInProgress) screen = Screen.GAME else request(reached)
    }

    fun playLevel(level: Int) {
        val current = game
        if (current != null && !current.won && current.level == level) screen = Screen.GAME else request(level)
    }

    fun startNextLevel() = request((game?.level ?: 0) + 1)

    /** Starts [level] if it is open; at a locked one opens a free level or asks about a Sétapont point. */
    private fun request(level: Int) {
        if (accessJob?.isActive == true) return
        accessJob = viewModelScope.launch {
            gateReady.join()
            when (val step = LevelAccess.step(level, gate.unlockedUpTo, gate.freeLeftToday())) {
                LevelAccess.Step.Play -> startLevel(level)
                is LevelAccess.Step.OpenFirst -> access = AccessDialog.OpenFirst(step.next)
                LevelAccess.Step.UseFree ->
                    // False only if the day's free levels ran out just now (at midnight, say).
                    if (withContext(Dispatchers.IO) { gate.openFreeLevel() }) {
                        openUpTo = gate.unlockedUpTo
                        startLevel(level)
                        show(MessageKind.FREE_LEVEL, gate.freeLeftToday())
                    } else {
                        offerPoint(level)
                    }
                LevelAccess.Step.AskForPoint -> offerPoint(level)
            }
        }
    }

    private suspend fun offerPoint(level: Int) {
        val status = withContext(Dispatchers.IO) { setapont.status() }
        access = when (val offer = LevelAccess.offer(status, gate.unlockedUpTo + 1)) {
            LevelAccess.Offer.NoSetapont -> AccessDialog.NoSetapont
            is LevelAccess.Offer.NotEnough -> AccessDialog.NotEnough(offer.stepsToNextPoint)
            is LevelAccess.Offer.Ask -> AccessDialog.Ask(level, offer.first, offer.last, offer.balance)
        }
    }

    /** The player said yes: one Sétapont point for the next levels. */
    fun buyLevels() {
        val ask = access as? AccessDialog.Ask ?: return
        if (accessJob?.isActive == true) return
        accessJob = viewModelScope.launch {
            buying = true
            val spend = try {
                withContext(Dispatchers.IO) { gate.buyLevels() }
            } finally {
                buying = false
            }
            openUpTo = gate.unlockedUpTo
            when (val outcome = LevelAccess.outcome(spend, gate.hasPendingPurchase)) {
                is LevelAccess.Outcome.Opened -> {
                    access = null
                    if (gate.isOpen(ask.level)) startLevel(ask.level)
                    show(MessageKind.OPENED, outcome.first, outcome.last, outcome.balance)
                }
                LevelAccess.Outcome.NotEnough -> access = AccessDialog.NotEnough(null)
                LevelAccess.Outcome.NotAvailable -> access = AccessDialog.NotAvailable
                LevelAccess.Outcome.TryLater -> {
                    if (spend.result == SetapontClient.Result.BAD_REQUEST) {
                        Log.w(TAG, "Sétapont refused the request as invalid (first level ${ask.first})")
                    }
                    access = AccessDialog.TryLater
                }
                LevelAccess.Outcome.PendingTryLater -> access = AccessDialog.PendingTryLater
            }
        }
    }

    /** No, or "OK" on a notice. Nothing is spent. */
    fun dismissAccess() {
        if (!buying) access = null
    }

    /** Opens Sétapont, to walk for points; null if it is not installed. */
    fun setapontIntent(): Intent? = setapont.openIntent()

    private fun startLevel(level: Int) {
        val slots = Levels.layoutFor(level)
        val tiles = Dealer.deal(slots, Levels.planFor(level, slots.size), Random.Default)
        history.clear()
        canUndo = false
        message = null
        game = GameState(level, tiles.size, tiles)
        persist()
        screen = Screen.GAME
    }

    fun tap(id: Int) {
        val g = game ?: return
        if (g.won) return
        val tile = g.tiles.firstOrNull { it.id == id } ?: return
        val board = Board(g.tiles)
        if (!board.isFree(tile)) {
            show(MessageKind.NOT_FREE)
            sounds.play(Sounds.Effect.WRONG)
            _events.tryEmit(GameEvent.NotFree(id))
            return
        }
        val selected = g.selected?.let { s -> g.tiles.firstOrNull { it.id == s } }
        when {
            selected == null -> select(g, id)
            selected.id == id -> {
                game = g.copy(selected = null)
                sounds.play(Sounds.Effect.TAP)
            }
            selected.face == tile.face -> match(g, selected, tile)
            else -> {
                select(g, id)
                show(MessageKind.NOT_SAME)
            }
        }
    }

    private fun select(g: GameState, id: Int) {
        game = g.copy(selected = id)
        sounds.play(Sounds.Effect.TAP)
        _events.tryEmit(GameEvent.Selected)
    }

    private fun match(g: GameState, a: Tile, b: Tile) {
        history += g.tiles
        val rest = g.tiles.filter { it.id != a.id && it.id != b.id }
        val won = rest.isEmpty()
        game = g.copy(tiles = rest, selected = null, hint = null, won = won)
        message = null
        _events.tryEmit(GameEvent.Matched(a, b))
        if (won) {
            sounds.play(Sounds.Effect.WIN)
            history.clear()
            completeLevel(g.level)
        } else {
            sounds.play(Sounds.Effect.MATCH)
        }
        canUndo = history.isNotEmpty()
        persist()
    }

    private fun completeLevel(level: Int) {
        completed = completed + level
        store.completed = completed
        // Finishing a level does not open the next one: that is the gate's job (free, or for a point).
        if (level + 1 > reached) {
            reached = level + 1
            store.reached = reached
        }
    }

    fun undo() {
        val g = game ?: return
        if (g.won) return
        if (history.isEmpty()) {
            show(MessageKind.NOTHING_TO_UNDO)
            return
        }
        val previous = history.removeAt(history.lastIndex)
        game = g.copy(tiles = previous, selected = null, hint = null)
        canUndo = history.isNotEmpty()
        message = null
        sounds.play(Sounds.Effect.TAP)
        persist()
    }

    fun shuffle() {
        val g = game ?: return
        if (g.won || g.tiles.size < 2) return
        history += g.tiles
        canUndo = true
        val result = Dealer.reshuffle(g.tiles, Random.Default)
        game = g.copy(tiles = result.tiles, selected = null, hint = null)
        show(if (result.relocated) MessageKind.RELOCATED else MessageKind.SHUFFLED)
        sounds.play(Sounds.Effect.SHUFFLE)
        _events.tryEmit(GameEvent.Shuffled)
        persist()
    }

    fun hint() {
        val g = game ?: return
        if (g.won) return
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            // Looking ahead past the traps usually takes no time at all, but stays off the screen's thread.
            val advice = withContext(Dispatchers.Default) { Solver.advise(g.tiles) }
            val now = game
            if (now == null || now.tiles !== g.tiles) return@launch // the board changed meanwhile
            when (advice) {
                Solver.Advice.NoPairs -> show(MessageKind.NO_PAIRS)
                Solver.Advice.Lost -> show(MessageKind.DEAD_END)
                is Solver.Advice.Take -> {
                    game = now.copy(hint = advice.a.id to advice.b.id, selected = null)
                    show(MessageKind.HINT)
                    sounds.play(Sounds.Effect.TAP)
                }
            }
        }
    }

    fun clearMessage(shown: Message) {
        if (message == shown) message = null
    }

    private fun show(kind: MessageKind, vararg args: Int) {
        message = Message(kind, ++serial, args.toList())
    }

    private fun persist() {
        val g = game
        store.saveGame(if (g == null || g.won) null else SavedGame(g.level, g.total, g.tiles))
    }

    override fun onCleared() {
        sounds.release()
    }

    private companion object {
        const val TAG = "Mahjong"
    }
}
