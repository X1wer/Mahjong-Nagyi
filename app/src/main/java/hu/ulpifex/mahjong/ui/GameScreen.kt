package hu.ulpifex.mahjong.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.ulpifex.mahjong.R
import hu.ulpifex.mahjong.game.Board
import hu.ulpifex.mahjong.game.Bounds
import hu.ulpifex.mahjong.game.Levels
import hu.ulpifex.mahjong.game.Tile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameScreen(vm: AppViewModel) {
    val game = vm.game ?: return
    val settings = vm.settings
    val p = LocalPalette.current
    val haptics = LocalHapticFeedback.current
    val latestSettings by rememberUpdatedState(settings)

    // Slow thinking is fine: the screen must not go dark in the middle of a level.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val board = remember(game.tiles) { Board(game.tiles) }
    val freeIds = remember(game.tiles) { board.freeIds() }
    // After the safe levels, pairing the wrong two of a trap leads here sooner or later.
    val stuck = remember(game.tiles, game.won) {
        !game.won && game.tiles.isNotEmpty() && board.availablePairs().isEmpty()
    }
    val bounds = remember(game.level, game.tiles) {
        Bounds.of(Levels.layoutFor(game.level) + game.tiles.map { it.slot })
    }

    val removeAnim = remember { Animatable(1f) }
    var removing by remember { mutableStateOf(emptyList<Tile>()) }
    val shakeAnim = remember { Animatable(1f) }
    var shakeId by remember { mutableStateOf<Int?>(null) }
    val appear = remember { Animatable(1f) }

    LaunchedEffect(vm) {
        vm.events.collect { event ->
            val vibrate = latestSettings.vibration
            when (event) {
                is GameEvent.Matched -> {
                    removing = listOf(event.a, event.b)
                    if (vibrate) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    launch {
                        removeAnim.snapTo(0f)
                        removeAnim.animateTo(1f, tween(450))
                    }
                }
                is GameEvent.NotFree -> {
                    shakeId = event.id
                    if (vibrate) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    launch {
                        shakeAnim.snapTo(0f)
                        shakeAnim.animateTo(1f, tween(500))
                    }
                }
                GameEvent.Selected -> if (vibrate) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                GameEvent.Shuffled -> launch {
                    appear.snapTo(0.15f)
                    appear.animateTo(1f, tween(600))
                }
            }
        }
    }

    val message = vm.message
    LaunchedEffect(message) {
        if (message != null) {
            delay(3500)
            vm.clearMessage(message)
        }
    }

    var showWin by remember(game.level) { mutableStateOf(false) }
    LaunchedEffect(game.won) {
        if (game.won) {
            delay(700)
            showWin = true
        } else {
            showWin = false
        }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(p.bar)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarButton(stringResource(R.string.menu), Icons.Filled.Home, vm::back)
            Text(
                stringResource(R.string.level_n, game.level),
                color = p.text,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }

        InfoLine(
            text = when {
                message != null -> stringResource(message.kind.text)
                game.won -> stringResource(R.string.win_text, game.level)
                else -> pluralStringResource(R.plurals.pairs_left, game.tiles.size / 2, game.tiles.size / 2)
            },
            highlighted = message != null,
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            BoardView(
                tiles = game.tiles,
                bounds = bounds,
                freeIds = freeIds,
                selectedId = game.selected,
                hint = game.hint,
                removing = removing,
                removeProgress = removeAnim.value,
                shakeId = shakeId,
                shakeProgress = shakeAnim.value,
                appear = appear.value,
                tileSet = settings.tileSet,
                highlightFree = settings.highlightFree,
                onTap = vm::tap,
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp),
            )
            if (stuck) StuckPanel(canUndo = vm.canUndo, onShuffle = vm::shuffle, onUndo = vm::undo)
            if (game.won && showWin) WinPanel(game.level, onNext = vm::startNextLevel, onMenu = vm::back)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(p.bar)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActionButton(stringResource(R.string.action_hint), GameIcons.Bulb, vm::hint, Modifier.weight(1f))
            ActionButton(
                stringResource(R.string.action_undo), GameIcons.Undo, vm::undo, Modifier.weight(1f),
                looksEnabled = vm.canUndo,
            )
            ActionButton(stringResource(R.string.action_shuffle), GameIcons.Shuffle, vm::shuffle, Modifier.weight(1f))
        }
    }
}

private val MessageKind.text: Int
    get() = when (this) {
        MessageKind.NOT_FREE -> R.string.msg_not_free
        MessageKind.NOT_SAME -> R.string.msg_not_same
        MessageKind.SHUFFLED -> R.string.msg_shuffled
        MessageKind.RELOCATED -> R.string.msg_relocated
        MessageKind.NOTHING_TO_UNDO -> R.string.msg_nothing_to_undo
        MessageKind.HINT -> R.string.msg_hint
        MessageKind.NO_PAIRS -> R.string.msg_no_pairs
        MessageKind.DEAD_END -> R.string.msg_dead_end
    }

/** One line under the top bar: the pairs left, or for a few seconds a message on a bright band. */
@Composable
private fun InfoLine(text: String, highlighted: Boolean) {
    val p = LocalPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(if (highlighted) p.primary else Color.Transparent)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (highlighted) p.onPrimary else p.text,
            fontSize = if (highlighted) 21.sp else 24.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun ActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    looksEnabled: Boolean = true,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .height(96.dp)
            .alpha(if (looksEnabled) 1f else 0.5f)
            .clip(shape)
            .background(p.primary)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = p.onPrimary, modifier = Modifier.size(40.dp))
        Text(label, color = p.onPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Covers the board and swallows taps, so nothing happens behind a panel. */
@Composable
private fun Scrim(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .padding(16.dp)
            .widthIn(max = 520.dp)
            .clip(shape)
            .background(p.bar)
            .border(3.dp, p.secondaryBorder, shape)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) { content() }
}

@Composable
private fun StuckPanel(canUndo: Boolean, onShuffle: () -> Unit, onUndo: () -> Unit) {
    val p = LocalPalette.current
    Scrim {
        Panel {
            Text(stringResource(R.string.stuck_title), color = p.text, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.stuck_text), color = p.text, fontSize = 24.sp, lineHeight = 30.sp,
                textAlign = TextAlign.Center,
            )
            BigButton(stringResource(R.string.action_shuffle), onShuffle, icon = GameIcons.Shuffle)
            if (canUndo) BigButton(stringResource(R.string.stuck_undo), onUndo, primary = false, icon = GameIcons.Undo)
        }
    }
}

@Composable
private fun WinPanel(level: Int, onNext: () -> Unit, onMenu: () -> Unit) {
    val p = LocalPalette.current
    Scrim {
        Confetti(Modifier.fillMaxSize())
        Panel {
            Text(stringResource(R.string.win_title), color = p.primary, fontSize = 46.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.win_text, level), color = p.text, fontSize = 28.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            BigButton(stringResource(R.string.next_level), onNext, icon = Icons.Filled.PlayArrow, minHeight = 96.dp)
            BigButton(stringResource(R.string.menu), onMenu, primary = false, icon = Icons.Filled.Home)
        }
    }
}

private class Piece(random: Random) {
    val x = random.nextFloat()
    val start = random.nextFloat()
    val speed = 0.6f + random.nextFloat() * 0.8f
    val phase = random.nextFloat()
    val spin = random.nextFloat() * 2f - 1f
    val color = listOf(
        Color(0xFFFFEB3B), Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFEC407A), Color.White,
    )[random.nextInt(6)]
}

@Composable
private fun Confetti(modifier: Modifier) {
    val t by rememberInfiniteTransition(label = "confetti").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing)),
        label = "confettiTime",
    )
    val pieces = remember { List(70) { Piece(Random(it)) } }
    Canvas(modifier) {
        val w = 14.dp.toPx()
        val h = 9.dp.toPx()
        for (piece in pieces) {
            val y = ((piece.start + t * piece.speed) % 1.15f - 0.08f) * size.height
            val x = piece.x * size.width + sin((t * 4f + piece.phase) * 2f * PI).toFloat() * 18.dp.toPx()
            rotate(t * 720f * piece.spin, Offset(x, y)) {
                drawRect(piece.color, Offset(x - w / 2, y - h / 2), Size(w, h))
            }
        }
    }
}
