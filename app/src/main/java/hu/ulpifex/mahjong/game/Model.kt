package hu.ulpifex.mahjong.game

import kotlin.math.abs

/**
 * A place for one tile. [x] and [y] count half tiles, so a tile covers [x, x+2) × [y, y+2);
 * [z] is the layer, 0 being the table.
 */
data class Slot(val x: Int, val y: Int, val z: Int)

data class Tile(val id: Int, val slot: Slot, val face: Int)

object Rules {
    fun overlaps(a: Slot, b: Slot): Boolean = abs(a.x - b.x) < 2 && abs(a.y - b.y) < 2

    /** A tile can be taken when no other tile lies on it, not even partly. Its neighbours do not matter. */
    fun isFree(slot: Slot, all: Collection<Slot>): Boolean = all.none { it.z > slot.z && overlaps(it, slot) }
}

class Board(val tiles: List<Tile>) {
    private val slots = tiles.map { it.slot }

    fun isFree(tile: Tile): Boolean = Rules.isFree(tile.slot, slots)

    fun freeIds(): Set<Int> = tiles.filter { isFree(it) }.mapTo(HashSet()) { it.id }

    /** Every pair of equal faces that can be taken right now. */
    fun availablePairs(): List<Pair<Tile, Tile>> {
        val free = tiles.filter { isFree(it) }
        val result = ArrayList<Pair<Tile, Tile>>()
        for (i in free.indices) {
            for (j in i + 1 until free.size) {
                if (free[i].face == free[j].face) result += free[i] to free[j]
            }
        }
        return result
    }

}

/** Which tile lies on which, worked out once for a set of slots (by index in the list). */
class Stacking(val slots: List<Slot>) {
    val size: Int get() = slots.size

    /** For each tile, the tiles lying on it, even partly. */
    val over: Array<IntArray>

    /** For each tile, the tiles it lies on. */
    val under: Array<IntArray>

    init {
        val o = Array(slots.size) { ArrayList<Int>() }
        val u = Array(slots.size) { ArrayList<Int>() }
        for (i in slots.indices) for (j in slots.indices) {
            if (slots[j].z > slots[i].z && Rules.overlaps(slots[i], slots[j])) {
                o[i] += j
                u[j] += i
            }
        }
        over = Array(slots.size) { o[it].toIntArray() }
        under = Array(slots.size) { u[it].toIntArray() }
    }
}

/** The rectangle (in half tiles) and the height a set of slots needs. */
data class Bounds(val minX: Int, val minY: Int, val maxX: Int, val maxY: Int, val maxZ: Int) {
    /** Width in whole tiles. */
    val columns: Float get() = (maxX + 2 - minX) / 2f

    /** Height in whole tiles. */
    val rows: Float get() = (maxY + 2 - minY) / 2f

    companion object {
        fun of(slots: Collection<Slot>): Bounds {
            if (slots.isEmpty()) return Bounds(0, 0, 0, 0, 0)
            return Bounds(
                minX = slots.minOf { it.x },
                minY = slots.minOf { it.y },
                maxX = slots.maxOf { it.x },
                maxY = slots.maxOf { it.y },
                maxZ = slots.maxOf { it.z },
            )
        }
    }
}
