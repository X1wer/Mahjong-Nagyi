package hu.ulpifex.mahjong.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import hu.ulpifex.mahjong.data.TileSet
import hu.ulpifex.mahjong.game.Board
import hu.ulpifex.mahjong.game.Bounds
import hu.ulpifex.mahjong.game.Slot
import hu.ulpifex.mahjong.game.Tile
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** Tile height / width. */
internal const val ASPECT = 1.25f

/** How far each layer is lifted up and to the left, in tile widths. */
internal const val LAYER_K = 0.09f

/** Thickness of a tile (drawn down and to the right), in tile widths. */
internal const val DEPTH_K = 0.08f

/** Space around a tile face, in tile widths. */
internal const val GAP_K = 0.03f

/** Room left around the board for the selection frame, in tile widths. */
internal const val FRAME_K = 0.10f

/** Where every tile goes on a board of [width] × [height] pixels: as big as fits, but at most [maxTile] wide. */
class BoardGeometry(private val bounds: Bounds, width: Float, height: Float, maxTile: Float) {
    val tileW: Float
    val tileH: Float
    private val originX: Float
    private val originY: Float

    init {
        val lift = LAYER_K * bounds.maxZ + DEPTH_K
        val byWidth = width / (bounds.columns + lift + 2 * FRAME_K)
        val byHeight = height / (bounds.rows * ASPECT + lift + 2 * FRAME_K)
        tileW = minOf(byWidth, byHeight, maxTile).coerceAtLeast(1f)
        tileH = tileW * ASPECT
        originX = (width - tileW * (bounds.columns + lift)) / 2f
        originY = (height - (tileH * bounds.rows + tileW * lift)) / 2f
    }

    fun cell(slot: Slot): Rect {
        val shift = (bounds.maxZ - slot.z) * LAYER_K * tileW
        val left = originX + (slot.x - bounds.minX) / 2f * tileW + shift
        val top = originY + (slot.y - bounds.minY) / 2f * tileH + shift
        return Rect(left, top, left + tileW, top + tileH)
    }

    val pictureSize: Int get() = pictureSizeFor(tileW)
}

internal fun pictureSizeFor(tileW: Float): Int = (tileW * (1 - 2 * GAP_K) * 0.80f).roundToInt().coerceAtLeast(8)

/**
 * One tile in [cell]: its thickness, its face and the picture. A tile that cannot be taken yet ([blocked])
 * gets a greyer face and a thinner edge, but its picture keeps the full contrast; a free tile is bright
 * white with a bold edge.
 */
internal fun DrawScope.drawTile(
    cell: Rect,
    tileW: Float,
    picture: ImageBitmap?,
    palette: Palette,
    blocked: Boolean,
    alpha: Float = 1f,
) {
    val face = cell.deflate(tileW * GAP_K)
    val depth = tileW * DEPTH_K
    val corner = CornerRadius(tileW * 0.12f)
    val line = max(1.5f, tileW * 0.022f)
    val edge = if (blocked) line else line * 2f
    val side = face.translate(depth, depth)

    drawRoundRect(if (blocked) palette.blockedSide else palette.tileSide, side.topLeft, side.size, corner, alpha = alpha)
    drawRoundRect(Ink, side.topLeft, side.size, corner, style = Stroke(line), alpha = alpha)

    drawRoundRect(if (blocked) palette.blockedFace else palette.tileFace, face.topLeft, face.size, corner, alpha = alpha)
    if (picture != null) {
        val s = picture.width
        drawImage(
            picture,
            dstOffset = IntOffset((face.center.x - s / 2f).roundToInt(), (face.center.y - s / 2f).roundToInt()),
            dstSize = IntSize(s, s),
            alpha = alpha,
        )
    }
    drawRoundRect(Ink, face.topLeft, face.size, corner, style = Stroke(edge), alpha = alpha)
}

/** The shadow a raised tile casts on the layer below it. */
internal fun DrawScope.drawShadow(cell: Rect, tileW: Float, alpha: Float) {
    val face = cell.deflate(tileW * GAP_K).translate(tileW * (DEPTH_K + 0.05f), tileW * (DEPTH_K + 0.05f))
    drawRoundRect(Color.Black.copy(alpha = 0.40f), face.topLeft, face.size, CornerRadius(tileW * 0.14f), alpha = alpha)
}

/** A thick coloured frame (with a dark edge, so it shows on any background) around a tile. */
internal fun DrawScope.drawFrame(cell: Rect, tileW: Float, color: Color, alpha: Float) {
    val w = tileW * 0.10f
    val r = cell.deflate(tileW * GAP_K).inflate(w * 0.3f)
    val corner = CornerRadius(tileW * 0.15f)
    drawRoundRect(Ink, r.topLeft, r.size, corner, style = Stroke(w + tileW * 0.05f), alpha = alpha)
    drawRoundRect(color, r.topLeft, r.size, corner, style = Stroke(w), alpha = alpha)
}

@Composable
fun BoardView(
    tiles: List<Tile>,
    bounds: Bounds,
    freeIds: Set<Int>,
    selectedId: Int?,
    hint: Pair<Int, Int>?,
    removing: List<Tile>,
    removeProgress: Float,
    shakeId: Int?,
    shakeProgress: Float,
    appear: Float,
    tileSet: TileSet,
    highlightFree: Boolean,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val cache = remember(measurer) { FaceCache(measurer) }
    val maxTile = with(LocalDensity.current) { 150.dp.toPx() }
    val pulse by rememberInfiniteTransition(label = "hint").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "hintPulse",
    )
    // Drawing order: lower layers first, then top to bottom and left to right.
    val ordered = remember(tiles) { tiles.sortedWith(compareBy({ it.slot.z }, { it.slot.y }, { it.slot.x })) }
    val latestTiles by rememberUpdatedState(ordered)
    val latestBounds by rememberUpdatedState(bounds)
    val latestOnTap by rememberUpdatedState(onTap)

    Canvas(
        modifier.pointerInput(Unit) {
            detectTapGestures { pos ->
                val g = BoardGeometry(latestBounds, size.width.toFloat(), size.height.toFloat(), maxTile)
                // The topmost tile under the finger.
                latestTiles.asReversed().firstOrNull { g.cell(it.slot).contains(pos) }?.let { latestOnTap(it.id) }
            }
        }
    ) {
        val g = BoardGeometry(bounds, size.width, size.height, maxTile)
        val px = g.pictureSize
        for (t in ordered) {
            var cell = g.cell(t.slot)
            // A soft shadow down and to the right shows that the tile stands higher than its neighbours.
            if (t.slot.z > 0) drawShadow(cell, g.tileW, appear)
            if (t.id == shakeId && shakeProgress < 1f) {
                val dx = sin(shakeProgress * PI * 6).toFloat() * g.tileW * 0.08f * (1f - shakeProgress)
                cell = cell.translate(dx, 0f)
            }
            drawTile(cell, g.tileW, cache.get(tileSet, t.face, px, palette.tileFace), palette,
                blocked = highlightFree && t.id !in freeIds, alpha = appear)
        }
        hint?.let { (a, b) ->
            for (t in ordered) if (t.id == a || t.id == b) drawFrame(g.cell(t.slot), g.tileW, palette.hint, pulse)
        }
        selectedId?.let { id ->
            ordered.firstOrNull { it.id == id }?.let { drawFrame(g.cell(it.slot), g.tileW, palette.select, 1f) }
        }
        if (removeProgress < 1f) {
            for (t in removing) {
                val cell = g.cell(t.slot)
                scale(1f + 0.35f * removeProgress, pivot = cell.center) {
                    drawTile(cell, g.tileW, cache.get(tileSet, t.face, px, palette.tileFace), palette,
                        blocked = false, alpha = 1f - removeProgress)
                }
            }
        }
    }
}

/** A single tile, as on the board: for previews on the settings and help screens. */
@Composable
fun TileImage(tileSet: TileSet, face: Int, modifier: Modifier = Modifier, blocked: Boolean = false) {
    val palette = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val cache = remember(measurer) { FaceCache(measurer) }
    Canvas(modifier) {
        val tileW = minOf(size.width / (1f + DEPTH_K), size.height / (ASPECT + DEPTH_K))
        val left = (size.width - tileW * (1f + DEPTH_K)) / 2f
        val top = (size.height - tileW * (ASPECT + DEPTH_K)) / 2f
        val cell = Rect(left, top, left + tileW, top + tileW * ASPECT)
        drawTile(cell, tileW, cache.get(tileSet, face, pictureSizeFor(tileW), palette.tileFace), palette, blocked)
    }
}

/** A few tiles drawn as on the board, the free ones white and the others greyish (for the help screen). */
@Composable
fun TileStack(tileSet: TileSet, tiles: List<Tile>, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val cache = remember(measurer) { FaceCache(measurer) }
    val maxTile = with(LocalDensity.current) { 110.dp.toPx() }
    val board = remember(tiles) { Board(tiles) }
    Canvas(modifier) {
        val g = BoardGeometry(Bounds.of(tiles.map { it.slot }), size.width, size.height, maxTile)
        for (t in tiles.sortedWith(compareBy({ it.slot.z }, { it.slot.y }, { it.slot.x }))) {
            val cell = g.cell(t.slot)
            if (t.slot.z > 0) drawShadow(cell, g.tileW, 1f)
            drawTile(cell, g.tileW, cache.get(tileSet, t.face, g.pictureSize, palette.tileFace), palette, !board.isFree(t))
        }
    }
}
