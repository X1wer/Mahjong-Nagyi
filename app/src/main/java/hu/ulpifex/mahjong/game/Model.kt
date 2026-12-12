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

    /**
     * A tile can be taken when nothing lies on it and its left or right side is open.
     * With [easy] only the first condition counts.
     */
    fun isFree(slot: Slot, all: Collection<Slot>, easy: Boolean): Boolean {
        var left = false
        var right = false
        for (other in all) {
            if (other.z > slot.z && overlaps(other, slot)) return false
            if (other.z == slot.z && abs(other.y - slot.y) < 2) {
                if (other.x == slot.x - 2) left = true
                if (other.x == slot.x + 2) right = true
            }
        }
        return easy || !left || !right
    }
}

class Board(val tiles: List<Tile>) {
    private val slots = tiles.map { it.slot }

    fun isFree(tile: Tile, easy: Boolean): Boolean = Rules.isFree(tile.slot, slots, easy)

    fun freeIds(easy: Boolean): Set<Int> =
        tiles.filter { isFree(it, easy) }.mapTo(HashSet()) { it.id }

    /** Every pair of equal faces that can be taken right now. */
    fun availablePairs(easy: Boolean): List<Pair<Tile, Tile>> {
        val free = tiles.filter { isFree(it, easy) }
        val result = ArrayList<Pair<Tile, Tile>>()
        for (i in free.indices) {
            for (j in i + 1 until free.size) {
                if (free[i].face == free[j].face) result += free[i] to free[j]
            }
        }
        return result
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
