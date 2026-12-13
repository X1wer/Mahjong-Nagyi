package hu.ulpifex.mahjong.game

import kotlin.math.abs
import kotlin.random.Random

/**
 * How a pyramid narrows from one layer to the next. Every layer sits straight on the one below, so a
 * tile is either fully visible or fully covered: no half-hidden pictures.
 */
enum class Roof {
    /** Each layer loses its outer ring (where that leaves nothing: the row ends, then the column ends). */
    STEPPED,

    /** Each layer loses the two ends of every row, like a ridge roof (then the column ends, then the ring). */
    RIDGE,
}

/** A narrowing step: a tile is kept on the next layer only if the layer below reaches this far around it. */
private enum class Shrink(val marginX: Int, val marginY: Int) {
    RING(2, 2),
    ROW_ENDS(2, 0),
    COLUMN_ENDS(0, 2),
}

private class Variant(val roof: Roof, val maxLayers: Int)

private class Shape(val rows: List<String>)

private fun shape(vararg rows: String) = Shape(rows.toList())

private fun rectangle(columns: Int, rows: Int) = Shape(List(rows) { "X".repeat(columns) })

object Levels {
    /** At most five tiles across and six down, so the tiles stay big on a phone. */
    const val MAX_WIDTH = 10
    const val MAX_HEIGHT = 12

    /*
     * The first layer of each pyramid. 'X' is a tile, '.' an empty place; a row starting with '>' is
     * shifted half a tile to the right.
     */
    private val shapes: List<Shape> = buildList {
        for (columns in 2..5) for (rows in 2..6) if (columns * rows >= 6) add(rectangle(columns, rows))
        add(shape(".X.", "XXX", "XXX", ".X."))
        add(shape(".XX.", "XXXX", "XXXX", ".XX."))
        add(shape(".XXX.", "XXXXX", "XXXXX", ".XXX."))
        add(shape(".XXX.", "XXXXX", "XXXXX", "XXXXX", ".XXX."))
        add(shape(".XXX.", "XXXXX", "XXXXX", "XXXXX", "XXXXX", ".XXX."))
        add(shape(".XX.", "XXXX", "XXXX", "XXXX", "XXXX", ".XX."))
        add(shape("..X..", ".XXX.", "XXXXX", ".XXX.", "..X.."))
        add(shape("..X..", ".XXX.", "XXXXX", "XXXXX", ".XXX.", "..X.."))
        add(shape(".X.", "XXX", "XXX", "XXX", ".X."))
        add(shape("XX.XX", "XXXXX", "XXXXX", ".XXX.", "..X.."))
        add(shape("XX.XX", "XXXXX", "XXXXX", "XXXXX", ".XXX.", "..X.."))
        add(shape("..X..", ".XXX.", "XXXXX", ".XXX.", "XXXXX", ".XXX."))
        add(shape("XXXXX", ".XXX.", "..X..", ".XXX.", "XXXXX"))
        add(shape("XXXXX", "XXXXX", ".XXX.", ".XXX.", "XXXXX", "XXXXX"))
        add(shape("X...X", "XX.XX", "XXXXX", "XXXXX", "XX.XX", "X...X"))
        add(shape("XXX..", "XXX..", "XXXXX", "XXXXX", "..XXX", "..XXX"))
        add(shape("..XXX", "..XXX", "XXXXX", "XXXXX", "XXX..", "XXX.."))
        add(shape(".XXX.", ".XXX.", "XXXXX", "XXXXX", ".XXX.", ".XXX."))
        add(shape("XX.XX", "XX.XX", "XXXXX", "XXXXX", "XX.XX", "XX.XX"))
        add(shape("XXX", "XXX", "XXX", ".X.", "XXX"))
        add(shape("X...", "XX..", "XXX.", "XXXX"))
        add(shape("X....", "XX...", "XXX..", "XXXX.", "XXXXX"))
        add(shape("..X..", ".XXX.", "XXXXX", "XXXXX"))
        add(shape("..X..", ".XXX.", "XXXXX", "XXXXX", "XXXXX"))
        add(shape("XXXXX", "XXXXX", "XXXXX", ".XXX.", "..X.."))
        add(shape(".XX.", "XXXX", "XXXX", "XXXX"))
        add(shape("XXXX", "XXXX", "XXXX", ".XX."))
        add(shape("XXXXX", "XXXXX", "X...X"))
        add(shape("XXXXX", "XXXXX", "XXXXX", "X...X"))
        add(shape("X.X.X", "XXXXX", "XXXXX", "XXXXX", "XXXXX"))
        add(shape("XXXX", ">XXX", "XXXX", ">XXX", "XXXX"))
        add(shape(">XXXX", "XXXXX", ">XXXX", "XXXXX", ">XXXX"))
        add(shape(">XXXX", "XXXXX", ">XXXX", "XXXXX", ">XXXX", "XXXXX"))
        add(shape(">.XX", ">XXX", "XXXX", ">XXX", ">.XX"))
        add(shape(".XXX.", "XXXXX", ".XXX."))
        add(shape("XXXXX", ".XXX.", "XXXXX"))
        add(shape("XXXXX", "X.X.X", "XXXXX"))
        add(shape("..X..", "XXXXX", "XXXXX", "..X.."))
        add(shape("XXXXX", "..X..", "XXXXX"))
        add(shape("X.X.X", "XXXXX", "X.X.X"))
        add(shape("XXXXX", "XXXXX", "..X..", "..X.."))
        add(shape(".XXX.", "XXXXX", "XXXXX", "XXXXX", "XXXXX"))
        add(shape("XXXXX", ".XXX.", "..X.."))
        add(shape("..X..", ".XXX.", "XXXXX"))
        add(shape("XX.XX", "XXXXX", "XX.XX"))
        add(shape("XXXXX", "XX.XX", "XXXXX"))
        add(shape(".X.X.", "XXXXX", "XXXXX", ".X.X."))
        add(shape("XXXXX", "XXXXX", "XX.XX", "XX.XX"))
        add(shape("X...X", "XXXXX", "XXXXX", "X...X"))
        add(shape("XXXXX", "X...X", "XXXXX", "X...X", "XXXXX"))
        add(shape(".XXX.", "XXXXX", "X.X.X", "XXXXX", ".XXX."))
        add(shape("XXXXX", "XXXXX", "XXXXX", "XX.XX", "X...X"))
        add(shape("..X..", "XXXXX", "XXXXX", "XXXXX", "..X.."))
        add(shape(".XXX.", "XXXXX", ".XXX.", "XXXXX", ".XXX."))
        add(shape("XXXXX", ".XXX.", "XXXXX", ".XXX.", "XXXXX"))
        add(shape("XXXXX", "XXXXX", "XXXXX", "XXXXX", "XX.XX", "X...X"))
        add(shape("X...X", "XX.XX", "XXXXX", "XXXXX", "XXXXX", "XXXXX"))
        add(shape("XXXXX", "X...X", "X...X", "XXXXX"))
        add(shape("XXXXX", "XXXXX", "X...X", "X...X", "XXXXX", "XXXXX"))
    }

    private val variants = listOf(Variant(Roof.STEPPED, 9), Variant(Roof.RIDGE, 9))

    /** The hand-made levels, from the smallest and lowest pyramid to the biggest and tallest. */
    val layouts: List<List<Slot>> by lazy {
        val seen = HashSet<Set<Slot>>()
        shapes.flatMap { shape -> variants.mapNotNull { build(shape.rows, it) } }
            .filter { s -> s.size in 8..80 && s.maxOf { it.z } >= 1 && seen.add(s.toSet()) }
            .sortedBy { difficulty(it) } // stable: equal ones keep the order of the lists above
    }

    val craftedCount: Int get() = layouts.size

    private fun difficulty(slots: List<Slot>): Int = slots.size + 2 * slots.maxOf { it.z }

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

    private fun build(rows: List<String>, variant: Variant): List<Slot>? {
        val layers = ArrayList<List<Slot>>()
        layers += parse(rows)
        val footprint = layers.first().mapTo(HashSet()) { key(it.x, it.y) }
        while (layers.size < variant.maxLayers) {
            val next = narrow(layers.last(), variant.roof, footprint)
            if (next.isEmpty()) break
            layers += next
        }
        // Drop top layers until the layout can be played through (an even number of tiles, at least two
        // free at the start, no order that strands a tile).
        while (layers.isNotEmpty()) {
            val slots = evenOut(layers.flatten())
            if (slots.isNotEmpty() && Dealer.removalPairs(slots, Random(1)) != null) return normalise(slots)
            layers.removeAt(layers.lastIndex)
        }
        return null
    }

    /** One tile too many: drop the top tile closest to the middle. */
    private fun evenOut(slots: List<Slot>): List<Slot> {
        if (slots.size % 2 == 0) return slots
        val top = slots.maxOf { it.z }
        val cx = (slots.minOf { it.x } + slots.maxOf { it.x }) / 2.0
        val cy = (slots.minOf { it.y } + slots.maxOf { it.y }) / 2.0
        val drop = slots.filter { it.z == top }.minBy { abs(it.x - cx) + abs(it.y - cy) }
        return slots - drop
    }

    private fun parse(rows: List<String>): List<Slot> = rows.flatMapIndexed { r, row ->
        val shift = if (row.startsWith(">")) 1 else 0
        row.removePrefix(">").mapIndexedNotNull { c, ch ->
            if (ch == 'X') Slot(2 * c + shift, 2 * r, 0) else null
        }
    }

    private fun narrow(below: List<Slot>, roof: Roof, footprint: Set<Long>): List<Slot> {
        val order = when (roof) {
            Roof.STEPPED -> listOf(Shrink.RING, Shrink.ROW_ENDS, Shrink.COLUMN_ENDS)
            Roof.RIDGE -> listOf(Shrink.ROW_ENDS, Shrink.COLUMN_ENDS, Shrink.RING)
        }
        val belowAt = below.mapTo(HashSet()) { key(it.x, it.y) }
        for (shrink in order) {
            // Left and right of a new tile there is either the layer just below or nothing at all: side by
            // side, stacks never differ by more than one layer, so a raised tile does not reach into the
            // pictures next to it. (Above and below, the face has room enough around the picture.)
            val next = shrink(below, shrink).filter { c ->
                listOf(-2, 2).all { dx ->
                    val n = key(c.x + dx, c.y)
                    n in belowAt || n !in footprint
                }
            }
            if (next.isNotEmpty()) return next
        }
        return emptyList()
    }

    /** The tiles of the next layer: straight above those of [below] that it reaches around far enough. */
    private fun shrink(below: List<Slot>, shrink: Shrink): List<Slot> {
        val covered = HashSet<Long>()
        for (s in below) for (hx in s.x..s.x + 1) for (hy in s.y..s.y + 1) covered += key(hx, hy)
        return below.filter { c ->
            (c.x - shrink.marginX..c.x + 1 + shrink.marginX).all { hx ->
                (c.y - shrink.marginY..c.y + 1 + shrink.marginY).all { hy -> key(hx, hy) in covered }
            }
        }.map { Slot(it.x, it.y, it.z + 1) }
    }

    private fun key(x: Int, y: Int): Long = (x.toLong() shl 32) or (y.toLong() and 0xffffffffL)

    private fun normalise(slots: List<Slot>): List<Slot> {
        val minX = slots.minOf { it.x }
        val minY = slots.minOf { it.y }
        return slots.map { Slot(it.x - minX, it.y - minY, it.z) }
            .sortedWith(compareBy({ it.z }, { it.y }, { it.x }))
    }
}
