package hu.ulpifex.mahjong.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import hu.ulpifex.mahjong.data.TileSet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val Ink = Color(0xFF1B1B1B)

/**
 * The pictures are drawn once per size into bitmaps, so a board full of tiles draws quickly.
 * Bitmaps are dropped when the tile size changes.
 */
class FaceCache(private val measurer: TextMeasurer) {
    private val bitmaps = HashMap<Long, ImageBitmap>()
    private var lastSize = -1

    fun get(set: TileSet, face: Int, sizePx: Int, paper: Color): ImageBitmap {
        val px = sizePx.coerceAtLeast(8)
        if (px != lastSize && bitmaps.size > 100) bitmaps.clear()
        lastSize = px
        val key = (set.ordinal.toLong() shl 48) or (face.toLong() shl 32) or px.toLong()
        return bitmaps.getOrPut(key) {
            val bitmap = ImageBitmap(px, px)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(px.toFloat(), px.toFloat())) {
                drawFace(set, face, measurer, paper)
            }
            bitmap
        }
    }
}

/** Draws picture [face] of [set] into the (square) draw area. */
fun DrawScope.drawFace(set: TileSet, face: Int, measurer: TextMeasurer, paper: Color) {
    val u = size.minDimension / 100f
    when (set) {
        TileSet.PICTURES -> Pictures(this, u, paper).draw(face)
        TileSet.CLASSIC -> Classic(this, u, measurer).draw(face)
    }
}

/** Drawing helpers in a 100 × 100 grid. */
private open class Sketch(val d: DrawScope, val u: Float) {
    fun o(x: Float, y: Float) = Offset(x * u, y * u)
    fun sz(w: Float, h: Float) = Size(w * u, h * u)

    inline fun path(block: Path.() -> Unit): Path = Path().apply(block)
    fun Path.m(x: Float, y: Float) = moveTo(x * u, y * u)
    fun Path.l(x: Float, y: Float) = lineTo(x * u, y * u)
    fun Path.c(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) =
        cubicTo(x1 * u, y1 * u, x2 * u, y2 * u, x * u, y * u)
    fun Path.q(x1: Float, y1: Float, x: Float, y: Float) = quadraticTo(x1 * u, y1 * u, x * u, y * u)

    fun circle(cx: Float, cy: Float, r: Float) = Path().apply { addOval(Rect(o(cx, cy), r * u)) }
    fun oval(l: Float, t: Float, r: Float, b: Float) = Path().apply { addOval(Rect(l * u, t * u, r * u, b * u)) }
    fun rect(l: Float, t: Float, r: Float, b: Float, corner: Float = 0f) =
        Path().apply { addRoundRect(RoundRect(l * u, t * u, r * u, b * u, CornerRadius(corner * u))) }

    fun poly(vararg xy: Float) = Path().apply {
        moveTo(xy[0] * u, xy[1] * u)
        var i = 2
        while (i < xy.size) {
            lineTo(xy[i] * u, xy[i + 1] * u)
            i += 2
        }
        close()
    }

    fun fill(p: Path, color: Color) = d.drawPath(p, color)
    fun outline(p: Path, width: Float = 4.5f, color: Color = Ink) =
        d.drawPath(p, color, style = Stroke(width * u, cap = StrokeCap.Round, join = StrokeJoin.Round))

    /** A filled shape with a dark edge. */
    fun shape(p: Path, color: Color, width: Float = 4.5f) {
        fill(p, color)
        outline(p, width)
    }

    /** Several overlapping shapes as one: only the outer edge is inked. */
    fun silhouette(paths: List<Path>, color: Color, width: Float = 4.5f) {
        paths.forEach { outline(it, width * 2) }
        paths.forEach { fill(it, color) }
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Color = Ink) =
        d.drawLine(color, o(x1, y1), o(x2, y2), width * u, StrokeCap.Round)

    fun dot(cx: Float, cy: Float, r: Float, color: Color) = d.drawCircle(color, r * u, o(cx, cy))

    fun turned(degrees: Float, px: Float, py: Float, block: () -> Unit) = d.rotate(degrees, o(px, py)) { block() }
}

/** Simple, bold pictures: strong colours, thick outlines, each with its own silhouette. */
private class Pictures(d: DrawScope, u: Float, private val paper: Color) : Sketch(d, u) {
    private val red = Color(0xFFE53935)
    private val darkRed = Color(0xFFC62828)
    private val orange = Color(0xFFFB8C00)
    private val deepOrange = Color(0xFFFF7043)
    private val gold = Color(0xFFFFB300)
    private val bellGold = Color(0xFFFFCA28)
    private val yellow = Color(0xFFFFEB3B)
    private val green = Color(0xFF43A047)
    private val darkGreen = Color(0xFF2E7D32)
    private val lightGreen = Color(0xFF8BC34A)
    private val teal = Color(0xFF00897B)
    private val cyan = Color(0xFF00ACC1)
    private val blue = Color(0xFF1E88E5)
    private val skyBlue = Color(0xFF90CAF9)
    private val iceBlue = Color(0xFF4FC3F7)
    private val indigo = Color(0xFF5C6BC0)
    private val purple = Color(0xFF8E24AA)
    private val violet = Color(0xFFBA68C8)
    private val pink = Color(0xFFEC407A)
    private val brown = Color(0xFF795548)
    private val lightBrown = Color(0xFFA1887F)
    private val cream = Color(0xFFFFF3E0)
    private val wall = Color(0xFFFFE082)
    private val silver = Color(0xFFB0BEC5)
    private val noteBlack = Color(0xFF263238)
    private val shine = Color.White.copy(alpha = 0.65f)

    fun draw(face: Int) = when (face) {
        0 -> heart()
        1 -> sun()
        2 -> drop()
        3 -> clover()
        4 -> star()
        5 -> moon()
        6 -> flower()
        7 -> apple()
        8 -> fish()
        9 -> bell()
        10 -> mushroom()
        11 -> tree()
        12 -> house()
        13 -> cloud()
        14 -> grapes()
        15 -> carrot()
        16 -> balloon()
        17 -> snowflake()
        18 -> umbrella()
        19 -> cup()
        20 -> key()
        21 -> note()
        22 -> ball()
        else -> butterfly()
    }

    private fun heart() {
        shape(path {
            m(50f, 88f); c(16f, 64f, 6f, 44f, 12f, 30f); c(18f, 14f, 40f, 10f, 50f, 28f)
            c(60f, 10f, 82f, 14f, 88f, 30f); c(94f, 44f, 84f, 64f, 50f, 88f); close()
        }, red)
        d.drawOval(shine, o(22f, 26f), sz(12f, 8f))
    }

    private fun sun() {
        for (k in 0 until 8) {
            val a = k * PI / 4
            val half = 0.28
            shape(poly(
                (50 + 24 * cos(a - half)).toFloat(), (50 + 24 * sin(a - half)).toFloat(),
                (50 + 47 * cos(a)).toFloat(), (50 + 47 * sin(a)).toFloat(),
                (50 + 24 * cos(a + half)).toFloat(), (50 + 24 * sin(a + half)).toFloat(),
            ), gold, 3.5f)
        }
        shape(circle(50f, 50f, 27f), yellow)
        dot(41f, 45f, 3.5f, Ink)
        dot(59f, 45f, 3.5f, Ink)
        d.drawArc(Ink, 25f, 130f, false, o(39f, 44f), sz(22f, 17f), style = Stroke(3.5f * u, cap = StrokeCap.Round))
    }

    private fun drop() {
        shape(path {
            m(50f, 8f); c(50f, 8f, 20f, 44f, 20f, 62f); c(20f, 80f, 34f, 92f, 50f, 92f)
            c(66f, 92f, 80f, 80f, 80f, 62f); c(80f, 44f, 50f, 8f, 50f, 8f); close()
        }, blue)
        d.drawOval(shine, o(31f, 58f), sz(9f, 18f))
    }

    private fun clover() {
        line(50f, 60f, 62f, 94f, 12f)
        line(50f, 60f, 62f, 94f, 5f, darkGreen)
        silhouette(listOf(circle(35f, 30f, 17f), circle(65f, 30f, 17f), circle(35f, 58f, 17f), circle(65f, 58f, 17f)), green)
        dot(50f, 44f, 5.5f, darkGreen)
    }

    private fun star() {
        shape(path {
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) 46.0 else 19.0
                val a = -PI / 2 + i * PI / 5
                val x = (50 + r * cos(a)).toFloat()
                val y = (54 + r * sin(a)).toFloat()
                if (i == 0) m(x, y) else l(x, y)
            }
            close()
        }, gold)
    }

    private fun moon() {
        shape(Path.combine(PathOperation.Difference, circle(46f, 50f, 38f), circle(66f, 40f, 32f)), indigo)
    }

    private fun flower() {
        val petals = (0 until 5).map { k ->
            val a = -PI / 2 + k * 2 * PI / 5
            circle((50 + 23 * cos(a)).toFloat(), (50 + 23 * sin(a)).toFloat(), 18f)
        }
        silhouette(petals, pink)
        shape(circle(50f, 50f, 14f), yellow)
    }

    private fun apple() {
        line(50f, 32f, 46f, 10f, 10f)
        line(50f, 32f, 46f, 10f, 4f, brown)
        shape(path {
            m(50f, 30f); c(38f, 20f, 12f, 22f, 12f, 52f); c(12f, 76f, 30f, 94f, 42f, 92f)
            c(46f, 91f, 54f, 91f, 58f, 92f); c(70f, 94f, 88f, 76f, 88f, 52f); c(88f, 22f, 62f, 20f, 50f, 30f); close()
        }, lightGreen)
        shape(path { m(51f, 22f); c(56f, 8f, 72f, 6f, 82f, 10f); c(76f, 22f, 62f, 28f, 51f, 22f); close() }, darkGreen, 3.5f)
        d.drawOval(shine, o(22f, 40f), sz(10f, 18f))
    }

    private fun fish() {
        shape(poly(66f, 50f, 92f, 26f, 86f, 50f, 92f, 74f), teal)
        shape(path { m(8f, 50f); c(22f, 20f, 62f, 20f, 74f, 50f); c(62f, 80f, 22f, 80f, 8f, 50f); close() }, cyan)
        d.drawArc(Ink, -60f, 120f, false, o(32f, 34f), sz(14f, 32f), style = Stroke(3.5f * u, cap = StrokeCap.Round))
        shape(circle(25f, 46f, 7f), Color.White, 3f)
        dot(26f, 46f, 3.5f, Ink)
    }

    private fun bell() {
        shape(circle(50f, 84f, 8f), lightBrown)
        shape(circle(50f, 11f, 5f), bellGold, 3.5f)
        shape(path {
            m(50f, 14f); c(28f, 14f, 24f, 32f, 24f, 50f); l(24f, 64f); l(12f, 78f); l(88f, 78f); l(76f, 64f)
            l(76f, 50f); c(76f, 32f, 72f, 14f, 50f, 14f); close()
        }, bellGold)
        line(34f, 40f, 34f, 62f, 5f, shine)
    }

    private fun mushroom() {
        shape(path { m(38f, 54f); l(62f, 54f); l(64f, 86f); c(64f, 93f, 36f, 93f, 36f, 86f); close() }, cream)
        shape(path { m(6f, 60f); c(6f, 14f, 94f, 14f, 94f, 60f); c(70f, 66f, 30f, 66f, 6f, 60f); close() }, red)
        dot(28f, 42f, 6.5f, Color.White)
        dot(52f, 30f, 7f, Color.White)
        dot(74f, 44f, 6.5f, Color.White)
        dot(48f, 52f, 4.5f, Color.White)
    }

    private fun tree() {
        shape(rect(43f, 72f, 57f, 94f), brown)
        silhouette(
            listOf(poly(50f, 6f, 24f, 38f, 76f, 38f), poly(50f, 22f, 18f, 56f, 82f, 56f), poly(50f, 38f, 12f, 76f, 88f, 76f)),
            darkGreen,
        )
    }

    private fun house() {
        shape(rect(66f, 14f, 76f, 40f), brown)
        shape(rect(20f, 46f, 80f, 90f), wall)
        shape(rect(42f, 62f, 58f, 90f), brown)
        shape(rect(62f, 54f, 74f, 66f), skyBlue, 3.5f)
        shape(poly(50f, 8f, 6f, 50f, 94f, 50f), darkRed)
    }

    private fun cloud() {
        silhouette(listOf(circle(32f, 60f, 18f), circle(54f, 46f, 24f), circle(72f, 62f, 16f), rect(32f, 58f, 72f, 78f)), skyBlue)
        d.drawOval(shine, o(42f, 32f), sz(14f, 8f))
    }

    private fun grapes() {
        line(50f, 26f, 54f, 8f, 9f)
        line(50f, 26f, 54f, 8f, 4f, brown)
        shape(path { m(54f, 18f); c(62f, 4f, 80f, 6f, 86f, 12f); c(80f, 24f, 64f, 26f, 54f, 18f); close() }, darkGreen, 3.5f)
        val berries = listOf(30f to 36f, 50f to 36f, 70f to 36f, 40f to 54f, 60f to 54f, 50f to 72f)
        berries.forEach { (x, y) ->
            shape(circle(x, y, 12f), purple)
            dot(x - 4f, y - 4f, 3f, shine)
        }
    }

    private fun carrot() {
        turned(-28f, 46f, 28f) { shape(oval(39f, 4f, 51f, 32f), green, 3.5f) }
        turned(28f, 54f, 28f) { shape(oval(49f, 4f, 61f, 32f), green, 3.5f) }
        shape(oval(44f, 2f, 56f, 32f), green, 3.5f)
        shape(path { m(28f, 34f); c(34f, 26f, 66f, 26f, 72f, 34f); c(72f, 44f, 56f, 80f, 50f, 95f); c(44f, 80f, 28f, 44f, 28f, 34f); close() }, orange)
        line(37f, 44f, 45f, 44f, 3.5f)
        line(55f, 56f, 62f, 56f, 3.5f)
        line(42f, 68f, 49f, 68f, 3.5f)
    }

    private fun balloon() {
        outline(path { m(50f, 72f); c(42f, 80f, 58f, 86f, 48f, 97f) }, 3.5f)
        shape(poly(44f, 76f, 56f, 76f, 50f, 66f), violet, 3f)
        shape(oval(24f, 4f, 76f, 70f), violet)
        d.drawOval(shine, o(33f, 14f), sz(10f, 17f))
    }

    private fun snowflake() {
        val segments = ArrayList<FloatArray>()
        for (k in 0 until 6) {
            val a = -PI / 2 + k * PI / 3
            val ex = (50 + 42 * cos(a)).toFloat()
            val ey = (50 + 42 * sin(a)).toFloat()
            segments += floatArrayOf(50f, 50f, ex, ey)
            val bx = (50 + 26 * cos(a)).toFloat()
            val by = (50 + 26 * sin(a)).toFloat()
            for (side in listOf(-1, 1)) {
                val b = a + side * PI / 4
                segments += floatArrayOf(bx, by, (bx + 13 * cos(b)).toFloat(), (by + 13 * sin(b)).toFloat())
            }
        }
        segments.forEach { s -> line(s[0], s[1], s[2], s[3], 12f) }
        segments.forEach { s -> line(s[0], s[1], s[2], s[3], 5.5f, iceBlue) }
    }

    private fun umbrella() {
        outline(path { m(50f, 50f); l(50f, 82f); c(50f, 93f, 34f, 93f, 34f, 82f) }, 9f)
        outline(path { m(50f, 50f); l(50f, 82f); c(50f, 93f, 34f, 93f, 34f, 82f) }, 4f, brown)
        line(50f, 24f, 50f, 10f, 6f)
        shape(path {
            m(8f, 52f); c(8f, 14f, 92f, 14f, 92f, 52f)
            q(85f, 44f, 78f, 52f); q(71f, 44f, 64f, 52f); q(57f, 44f, 50f, 52f)
            q(43f, 44f, 36f, 52f); q(29f, 44f, 22f, 52f); q(15f, 44f, 8f, 52f); close()
        }, teal)
    }

    private fun cup() {
        d.drawCircle(Ink, 14f * u, o(72f, 58f), style = Stroke(12f * u))
        d.drawCircle(lightBrown, 14f * u, o(72f, 58f), style = Stroke(5f * u))
        shape(path {
            m(16f, 38f); l(74f, 38f); l(70f, 80f); c(69f, 88f, 64f, 91f, 58f, 91f); l(32f, 91f)
            c(26f, 91f, 21f, 88f, 20f, 80f); close()
        }, lightBrown)
        shape(oval(16f, 32f, 74f, 44f), brown, 3.5f)
        outline(path { m(36f, 26f); c(28f, 20f, 42f, 14f, 34f, 6f) }, 3.5f)
        outline(path { m(54f, 26f); c(46f, 20f, 60f, 14f, 52f, 6f) }, 3.5f)
    }

    private fun key() {
        silhouette(listOf(rect(44f, 44f, 93f, 56f, 2f), rect(76f, 52f, 84f, 70f, 1f), rect(86f, 52f, 93f, 66f, 1f)), silver)
        shape(circle(30f, 50f, 22f), silver)
        shape(circle(30f, 50f, 8f), paper)
    }

    private fun note() {
        fill(poly(40f, 20f, 86f, 10f, 86f, 23f, 40f, 33f), noteBlack)
        fill(rect(40f, 24f, 47f, 78f), noteBlack)
        fill(rect(79f, 14f, 86f, 70f), noteBlack)
        turned(-20f, 32f, 79f) { fill(oval(18f, 70f, 46f, 88f), noteBlack) }
        turned(-20f, 71f, 71f) { fill(oval(57f, 62f, 85f, 80f), noteBlack) }
    }

    private fun ball() {
        val colors = listOf(red, Color.White, blue, Color.White, yellow, Color.White)
        colors.forEachIndexed { i, color ->
            d.drawArc(color, -90f + i * 60f, 60f, true, o(9f, 9f), sz(82f, 82f))
        }
        d.drawCircle(Ink, 41f * u, o(50f, 50f), style = Stroke(4.5f * u))
        shape(circle(50f, 50f, 8f), Color.White, 3.5f)
    }

    private fun butterfly() {
        silhouette(listOf(oval(8f, 12f, 50f, 54f), oval(50f, 12f, 92f, 54f), oval(16f, 46f, 50f, 86f), oval(50f, 46f, 84f, 86f)), deepOrange)
        dot(30f, 33f, 7f, Color.White)
        dot(70f, 33f, 7f, Color.White)
        dot(33f, 67f, 5f, yellow)
        dot(67f, 67f, 5f, yellow)
        outline(path { m(47f, 22f); q(40f, 6f, 30f, 6f) }, 3.5f)
        outline(path { m(53f, 22f); q(60f, 6f, 70f, 6f) }, 3.5f)
        fill(rect(44f, 18f, 56f, 88f, 6f), Ink)
    }
}

/** The traditional tiles: dots, bamboo, characters, winds and dragons. */
private class Classic(d: DrawScope, u: Float, private val measurer: TextMeasurer) : Sketch(d, u) {
    private val red = Color(0xFFC62828)
    private val green = Color(0xFF2E7D32)
    private val blue = Color(0xFF1565C0)
    private val navy = Color(0xFF0D47A1)

    fun draw(face: Int) {
        when (face) {
            in 0..5 -> dots(face + 1)
            in 6..11 -> bamboo(face - 5)
            in 12..16 -> characters(face - 11)
            17 -> glyph("東", 74f, Ink)
            18 -> glyph("南", 74f, Ink)
            19 -> glyph("西", 74f, Ink)
            20 -> glyph("北", 74f, Ink)
            21 -> glyph("中", 80f, red)
            22 -> glyph("發", 74f, green)
            else -> whiteDragon()
        }
    }

    private fun coin(cx: Float, cy: Float, r: Float, color: Color) {
        shape(circle(cx, cy, r), color, 3f)
        dot(cx, cy, r * 0.62f, Color.White)
        dot(cx, cy, r * 0.34f, color)
    }

    private fun dots(n: Int) {
        when (n) {
            1 -> {
                shape(circle(50f, 50f, 36f), green, 3.5f)
                dot(50f, 50f, 28f, Color.White)
                shape(circle(50f, 50f, 22f), red, 3f)
                dot(50f, 50f, 13f, Color.White)
                dot(50f, 50f, 8f, blue)
            }
            2 -> {
                coin(50f, 27f, 19f, green)
                coin(50f, 73f, 19f, blue)
            }
            3 -> {
                coin(24f, 23f, 16f, blue)
                coin(50f, 50f, 16f, red)
                coin(76f, 77f, 16f, green)
            }
            4 -> {
                coin(29f, 27f, 17f, blue)
                coin(71f, 27f, 17f, green)
                coin(29f, 73f, 17f, green)
                coin(71f, 73f, 17f, blue)
            }
            5 -> {
                coin(25f, 24f, 15f, blue)
                coin(75f, 24f, 15f, green)
                coin(50f, 50f, 15f, red)
                coin(25f, 76f, 15f, green)
                coin(75f, 76f, 15f, blue)
            }
            else -> {
                coin(31f, 18f, 13.5f, green)
                coin(69f, 18f, 13.5f, green)
                for (y in listOf(52f, 83f)) {
                    coin(31f, y, 13.5f, red)
                    coin(69f, y, 13.5f, red)
                }
            }
        }
    }

    private fun stick(cx: Float, cy: Float, w: Float, h: Float, color: Color) {
        shape(rect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, w / 2), color, 3f)
        line(cx - w / 2 + 2f, cy, cx + w / 2 - 2f, cy, 3f, Color.White)
        line(cx, cy - h / 2 + 5f, cx, cy - 4f, 2.5f, Color.White.copy(alpha = 0.6f))
        line(cx, cy + 4f, cx, cy + h / 2 - 5f, 2.5f, Color.White.copy(alpha = 0.6f))
    }

    private fun bamboo(n: Int) {
        val w = 15f
        val h = 40f
        when (n) {
            1 -> {
                shape(rect(40f, 8f, 60f, 92f, 10f), green, 3.5f)
                for (y in listOf(30f, 50f, 70f)) line(42f, y, 58f, y, 3.5f, Color.White)
                dot(50f, 50f, 5f, red)
            }
            2 -> {
                stick(50f, 27f, w, h, green)
                stick(50f, 73f, w, h, blue)
            }
            3 -> {
                stick(50f, 27f, w, h, blue)
                stick(30f, 73f, w, h, green)
                stick(70f, 73f, w, h, green)
            }
            4 -> {
                for (x in listOf(32f, 68f)) {
                    stick(x, 27f, w, h, if (x < 50f) blue else green)
                    stick(x, 73f, w, h, if (x < 50f) green else blue)
                }
            }
            5 -> {
                for (x in listOf(22f, 78f)) {
                    stick(x, 27f, w, h, green)
                    stick(x, 73f, w, h, green)
                }
                stick(50f, 50f, w, h, red)
            }
            else -> {
                for (x in listOf(22f, 50f, 78f)) {
                    stick(x, 27f, w, h, green)
                    stick(x, 73f, w, h, blue)
                }
            }
        }
    }

    private fun characters(n: Int) {
        glyph(listOf("一", "二", "三", "四", "五")[n - 1], 42f, navy, cy = 27f)
        glyph("萬", 48f, red, cy = 71f)
    }

    private fun whiteDragon() {
        d.drawRoundRect(blue, o(16f, 10f), sz(68f, 80f), CornerRadius(8f * u), style = Stroke(7f * u))
        d.drawRoundRect(blue, o(28f, 22f), sz(44f, 56f), CornerRadius(4f * u), style = Stroke(3.5f * u))
    }

    private fun glyph(text: String, sizeUnits: Float, color: Color, cx: Float = 50f, cy: Float = 50f) {
        val layout = measurer.measure(
            text,
            style = TextStyle(color = color, fontSize = (sizeUnits * u).sp, fontWeight = FontWeight.Bold),
            density = Density(1f),
        )
        d.drawText(layout, topLeft = Offset(cx * u - layout.size.width / 2f, cy * u - layout.size.height / 2f))
    }
}
