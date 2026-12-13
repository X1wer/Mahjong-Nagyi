package hu.ulpifex.mahjong.game

import kotlin.math.abs

/**
 * How each layer is shifted against the one below. It is always half a tile, so every raised tile rests on
 * several tiles below and covers part of each, as in a real Mahjong pyramid.
 */
enum class Roof {
    /** Half a tile to the right and half a tile down: each tile rests on four, the layers shrink all round. */
    PYRAMID,

    /** Half a tile to the right only: each tile rests on two, every row rises like a roof. */
    RIDGE,
}

private class Variant(val roof: Roof, val maxLayers: Int)

private class Shape(val rows: List<String>)

private fun shape(vararg rows: String) = Shape(rows.toList())

private fun rectangle(columns: Int, rows: Int) = Shape(List(rows) { "X".repeat(columns) })

object Levels {
    /** At most five tiles across and six down, so the tiles stay big on a phone. */
    const val MAX_WIDTH = 10
    const val MAX_HEIGHT = 12

    /** More tiles than this would take too long for one sitting. */
    const val MAX_TILES = 80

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

    private val variants = listOf(
        Variant(Roof.PYRAMID, 9), Variant(Roof.RIDGE, 9), Variant(Roof.PYRAMID, 3), Variant(Roof.RIDGE, 3),
    )

    /** Every level has at least this many layers. */
    const val MIN_LAYERS = 3

    /** Up to this level no pairing can lead into a dead end; after it, traps come in slowly (see [Dealer]). */
    const val SAFE_LEVELS = 15

    /** The hand-made levels, from the smallest and lowest pyramid to the biggest and tallest. */
    val layouts: List<List<Slot>> by lazy {
        val seen = HashSet<Set<Slot>>()
        shapes.flatMap { shape -> variants.mapNotNull { build(shape.rows, it) } }
            .filter { s -> s.size >= 8 && s.maxOf { it.z } + 1 >= MIN_LAYERS && seen.add(s.toSet()) }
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

    /**
     * How a level is dealt. As many different pictures as possible from the start, so most pictures are on
     * two tiles only; pairs hidden better and better; after [SAFE_LEVELS], one trap more every 15 levels.
     */
    fun planFor(level: Int, tileCount: Int): Dealer.Plan {
        val pairs = tileCount / 2
        val traps = if (level <= SAFE_LEVELS) 0 else minOf(1 + (level - SAFE_LEVELS - 1) / 15, 6, maxOf(1, pairs / 5))
        val hide = (0.5 + 0.05 * (level - 1)).coerceAtMost(1.0)
        return Dealer.Plan(faces = minOf(Dealer.FACE_COUNT, pairs), traps = traps, hide = hide)
    }

    private fun build(rows: List<String>, variant: Variant): List<Slot>? {
        val layers = ArrayList<List<Slot>>()
        layers += parse(rows)
        val footprint = HashSet<Long>()
        val height = HashMap<Long, Int>() // half-tile cell -> how many layers lie on it
        for (s in layers.first()) for (c in cells(s)) {
            footprint += c
            height[c] = 1
        }
        while (layers.size < variant.maxLayers) {
            val next = raise(layers.last(), variant.roof, footprint, height)
            if (next.isEmpty()) break
            layers += next
            for (s in next) for (c in cells(s)) height[c] = s.z + 1
        }
        while (layers.sumOf { it.size } > MAX_TILES) layers.removeAt(layers.lastIndex)
        // Drop top layers until the layout can be played through (an even number of tiles, at least two
        // free at the start, no order that strands a tile).
        while (layers.isNotEmpty()) {
            val slots = evenOut(layers.flatten())
            if (slots.isNotEmpty() && Dealer.canBeCleared(slots)) return normalise(slots)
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

    /**
     * The next layer on [below]: every tile shifted half a tile (see [Roof]), kept where it rests fully on the
     * layer below and where the stacks around it are at most one layer lower (or there is nothing at all),
     * so a raised tile never reaches into the picture next to it.
     */
    private fun raise(below: List<Slot>, roof: Roof, footprint: Set<Long>, height: Map<Long, Int>): List<Slot> {
        val z = below.first().z + 1
        val dy = if (roof == Roof.PYRAMID) 1 else 0
        val next = ArrayList<Slot>()
        for (b in below.sortedWith(compareBy({ it.y }, { it.x }))) {
            val c = Slot(b.x + 1, b.y + dy, z)
            if (!cells(c).all { (height[it] ?: 0) >= z }) continue
            if (!border(c).all { it !in footprint || (height[it] ?: 0) >= z }) continue
            if (next.any { Rules.overlaps(it, c) }) continue
            next += c
        }
        return next
    }

    /** The four half-tile cells a tile lies on. */
    private fun cells(s: Slot): List<Long> =
        listOf(key(s.x, s.y), key(s.x + 1, s.y), key(s.x, s.y + 1), key(s.x + 1, s.y + 1))

    /** The half-tile cells right next to a tile: left, right, above and below it. */
    private fun border(s: Slot): List<Long> = listOf(
        key(s.x - 1, s.y), key(s.x - 1, s.y + 1), key(s.x + 2, s.y), key(s.x + 2, s.y + 1),
        key(s.x, s.y - 1), key(s.x + 1, s.y - 1), key(s.x, s.y + 2), key(s.x + 1, s.y + 2),
    )

    private fun key(x: Int, y: Int): Long = (x.toLong() shl 32) or (y.toLong() and 0xffffffffL)

    private fun normalise(slots: List<Slot>): List<Slot> {
        val minX = slots.minOf { it.x }
        val minY = slots.minOf { it.y }
        return slots.map { Slot(it.x - minX, it.y - minY, it.z) }
            .sortedWith(compareBy({ it.z }, { it.y }, { it.x }))
    }
}
