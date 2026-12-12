package hu.ulpifex.mahjong.game

import kotlin.math.abs

/**
 * How the layers above the first one are built. A new tile goes to (x+[dx], y+[dy]) of a tile below,
 * and only where the tiles below fully support it, widened by [marginX] and [marginY] half tiles
 * (a margin makes each layer narrower than the one below).
 */
enum class Stacking(val dx: Int, val dy: Int, val marginX: Int, val marginY: Int) {
    /** Straight on top of every tile. */
    TOWER(0, 0, 0, 0),

    /** Straight on top, but only away from the edges in every direction. */
    SHRINK(0, 0, 2, 2),

    /** Straight on top, away from the left and right ends of the rows. */
    ROW_SHRINK(0, 0, 2, 0),

    /** Half a tile right and down, where four tiles meet: a classic pyramid. */
    PYRAMID(1, 1, 0, 0),

    /** Half a tile to the right, where two neighbours meet, like bricks in a wall. */
    BRICK(1, 0, 0, 0),
}

private class Variant(val stacking: Stacking, val layers: Int)

private class Shape(val rows: List<String>, val variants: List<Variant>)

private fun shape(vararg rows: String, variants: List<Variant>) = Shape(rows.toList(), variants)

private val FLAT = Variant(Stacking.TOWER, 1)
private fun tower(layers: Int) = Variant(Stacking.TOWER, layers)
private fun pyramid(layers: Int) = Variant(Stacking.PYRAMID, layers)
private fun shrink(layers: Int) = Variant(Stacking.SHRINK, layers)
private fun rowShrink(layers: Int) = Variant(Stacking.ROW_SHRINK, layers)
private fun brick(layers: Int) = Variant(Stacking.BRICK, layers)

object Levels {
    /** At most five tiles across and six down, so the tiles stay big on a phone. */
    const val MAX_WIDTH = 10
    const val MAX_HEIGHT = 12

    /*
     * The shapes of the first layer. 'X' is a tile, '.' an empty place; a row starting with '>' is
     * shifted half a tile to the right.
     */
    private val shapes = listOf(
        shape("XXX", "XXX", variants = listOf(FLAT, tower(2), pyramid(2))),
        shape("XX", "XX", "XX", variants = listOf(FLAT, tower(2))),
        shape("X.X", ".X.", "X.X", ".X.", variants = listOf(FLAT, tower(2), tower(3))),
        shape("XXXX", "XXXX", variants = listOf(FLAT, tower(2), pyramid(2), brick(2))),
        shape("XXX", "X.X", "XXX", variants = listOf(FLAT, tower(2), tower(3))),
        shape("XX", "XX", variants = listOf(tower(2), tower(3), tower(4))),
        shape("XXXX", ".XX.", ".XX.", variants = listOf(FLAT, tower(2), brick(2))),
        shape("X...", "XX..", "XXX.", "XXXX", variants = listOf(FLAT, brick(2), brick(3))),
        shape(">.X", ".XX", ">XXX", "XXXX", variants = listOf(FLAT, brick(2), brick(4))),
        shape(".X.", "XXX", ".X.", variants = listOf(tower(2), tower(3))),
        shape("X.X.X", ".X.X.", "X.X.X", ".X.X.", variants = listOf(FLAT, tower(2))),
        shape("XXXX", "XXXX", "XXXX", variants = listOf(FLAT, pyramid(2), shrink(2), pyramid(3), tower(2))),
        shape("XXX", "XXX", "XXX", "XXX", variants = listOf(FLAT, pyramid(3), shrink(2))),
        shape("X..X", "X..X", "XXXX", "X..X", "X..X", variants = listOf(FLAT, tower(2))),
        shape("XX.XX", "XX.XX", "XX.XX", variants = listOf(FLAT, pyramid(2), tower(2), tower(3))),
        shape(".XX.", "XXXX", "XXXX", ".XX.", variants = listOf(FLAT, pyramid(3), rowShrink(2))),
        shape("XXXX", "X..X", "X..X", "XXXX", variants = listOf(FLAT, tower(2), tower(3))),
        shape(".XX", ">XXX", "XXXX", ">XXX", ".XX", variants = listOf(FLAT, brick(2), brick(3), pyramid(3))),
        shape("XX.XX", "XXXXX", "XXXXX", ".XXX.", "..X..", variants = listOf(FLAT, pyramid(3), shrink(2))),
        shape(".XXX.", "XXXXX", "XXXXX", ".XXX.", variants = listOf(FLAT, pyramid(3), shrink(2), tower(2))),
        shape("X...X", "XX.XX", "XX.XX", "XX.XX", "X...X", variants = listOf(FLAT, pyramid(2), tower(2))),
        shape("XXXXX", ".XXX.", ".XXX.", "XXXXX", variants = listOf(FLAT, pyramid(3), rowShrink(3))),
        shape("XXXX", "XXXX", "XXXX", "XXXX", variants = listOf(FLAT, pyramid(4), shrink(2), tower(2))),
        shape("XXXX", ">XXX", "XXXX", ">XXX", "XXXX", variants = listOf(FLAT, brick(2), pyramid(3))),
        shape("XXXXX", "X...X", "X...X", "X...X", "X...X", "XXXXX", variants = listOf(FLAT, tower(2))),
        shape("XXXXX", "XXXXX", "XXXXX", "XXXXX", variants = listOf(FLAT, pyramid(4), shrink(2), rowShrink(3))),
        shape("XXXX", "XXXX", "XXXX", "XXXX", "XXXX", variants = listOf(FLAT, pyramid(4), shrink(2))),
        shape(".X.X.", "XXXXX", ".X.X.", "XXXXX", ".X.X.", variants = listOf(FLAT, rowShrink(2), tower(2))),
        shape("XX.XX", "XX.XX", ".....", "XX.XX", "XX.XX", variants = listOf(FLAT, pyramid(2), tower(2), tower(3))),
        shape("..X..", "..X..", "XXXXX", "XXXXX", "..X..", "..X..", variants = listOf(FLAT, rowShrink(2), tower(2))),
        shape("X..X", "X..X", "X..X", "XXXX", variants = listOf(FLAT, tower(2))),
        shape("X...", "X...", "XXXX", "XXXX", variants = listOf(FLAT, pyramid(2), tower(2))),
        shape("XX...", ".XX..", "..XX.", "...XX", variants = listOf(FLAT, tower(2))),
        shape(">XXXX", "XXXXX", ">XXXX", "XXXXX", ">XXXX", variants = listOf(FLAT, brick(2), pyramid(3))),
        shape("XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX",
            variants = listOf(FLAT, pyramid(5), shrink(3), rowShrink(3))),
        shape("XXXX", "XXXX", "XXXX", "XXXX", "XXXX", "XXXX", variants = listOf(FLAT, pyramid(4), shrink(2))),
        shape("XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", variants = listOf(pyramid(5), shrink(3))),
        shape("XXXXX", "X...X", "X.X.X", "X.X.X", "X...X", "XXXXX", variants = listOf(FLAT, tower(2))),
        shape("X...X", "XX.XX", ".XXX.", "..X..", variants = listOf(FLAT, tower(2))),
        shape("..X..", ".XXX.", "XXXXX", ".XXX.", "XXXXX", "..X..", variants = listOf(FLAT, pyramid(3), rowShrink(3))),
        shape("..X..", ">.XX", ".XXX.", ">XXXX", "XXXXX", variants = listOf(brick(2), brick(4))),
    )

    /** The hand-made levels, from the smallest and flattest to the biggest and tallest. */
    val layouts: List<List<Slot>> by lazy {
        val seen = HashSet<Set<Slot>>()
        shapes.flatMap { shape -> shape.variants.map { build(shape.rows, it) } }
            .filter { it.size >= 6 && seen.add(it.toSet()) }
            .sortedBy { difficulty(it) } // stable: equal ones keep the order of the list above
    }

    val craftedCount: Int get() = layouts.size

    private fun difficulty(slots: List<Slot>): Int = slots.size + 4 * slots.maxOf { it.z }

    /** Level numbers start at 1. After the hand-made ones the bigger layouts come back in turn. */
    fun layoutFor(level: Int): List<Slot> {
        val index = level - 1
        if (index < layouts.size) return layouts[maxOf(index, 0)]
        val big = layouts.takeLast(40)
        return big[(index - layouts.size) % big.size]
    }

    /** How many different pictures a level uses: few at first, more later, never more than pairs. */
    fun faceCountFor(level: Int, tileCount: Int): Int =
        minOf(3 + (level - 1) / 4, Dealer.FACE_COUNT, tileCount / 2).coerceAtLeast(1)

    private fun build(rows: List<String>, variant: Variant): List<Slot> {
        val layers = ArrayList<List<Slot>>()
        layers += parse(rows)
        while (layers.size < variant.layers) {
            val next = stack(layers.last(), variant.stacking)
            if (next.isEmpty()) break
            layers += next
        }
        // A lone tile on top of a pyramid would be the only free tile at the start: no pair to begin with.
        if (layers.size > 1 && layers.last().size == 1) layers.removeAt(layers.lastIndex)
        val slots = layers.flatten().toMutableList()
        if (slots.size % 2 != 0) {
            // One tile too many: drop the top tile closest to the middle.
            val top = slots.maxOf { it.z }
            val cx = (slots.minOf { it.x } + slots.maxOf { it.x }) / 2.0
            val cy = (slots.minOf { it.y } + slots.maxOf { it.y }) / 2.0
            slots.remove(slots.filter { it.z == top }.minBy { abs(it.x - cx) + abs(it.y - cy) })
        }
        return normalise(slots)
    }

    private fun parse(rows: List<String>): List<Slot> = rows.flatMapIndexed { r, row ->
        val shift = if (row.startsWith(">")) 1 else 0
        row.removePrefix(">").mapIndexedNotNull { c, ch ->
            if (ch == 'X') Slot(2 * c + shift, 2 * r, 0) else null
        }
    }

    private fun stack(below: List<Slot>, stacking: Stacking): List<Slot> {
        val covered = HashSet<Long>()
        for (s in below) for (hx in s.x..s.x + 1) for (hy in s.y..s.y + 1) covered += key(hx, hy)
        val z = below.first().z + 1
        return below.map { Slot(it.x + stacking.dx, it.y + stacking.dy, z) }
            .distinct()
            .filter { c ->
                (c.x - stacking.marginX..c.x + 1 + stacking.marginX).all { hx ->
                    (c.y - stacking.marginY..c.y + 1 + stacking.marginY).all { hy -> key(hx, hy) in covered }
                }
            }
    }

    private fun key(x: Int, y: Int): Long = (x.toLong() shl 32) or (y.toLong() and 0xffffffffL)

    private fun normalise(slots: List<Slot>): List<Slot> {
        val minX = slots.minOf { it.x }
        val minY = slots.minOf { it.y }
        return slots.map { Slot(it.x - minX, it.y - minY, it.z) }
            .sortedWith(compareBy({ it.z }, { it.y }, { it.x }))
    }
}
