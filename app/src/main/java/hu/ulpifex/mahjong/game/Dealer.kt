package hu.ulpifex.mahjong.game

import kotlin.random.Random

/**
 * Puts faces on tiles so that the board can always be cleared.
 *
 * The trick: we play the board once ourselves, always taking two tiles that are free at that moment,
 * and give each such pair the same face. Taking the pairs in that order clears the board, so the deal
 * is solvable whatever faces the pairs get.
 */
object Dealer {
    /** Both tile sets have this many different pictures. */
    const val FACE_COUNT = 24

    /**
     * Splits [slots] into pairs that can be taken one after the other under the normal rules,
     * or returns null if no such order was found (or none exists).
     */
    fun removalPairs(slots: List<Slot>, random: Random, attempts: Int = 300): List<Pair<Int, Int>>? {
        if (slots.size % 2 != 0) return null
        if (slots.isEmpty()) return emptyList()
        repeat(attempts) {
            val remaining = slots.indices.toMutableList()
            val pairs = ArrayList<Pair<Int, Int>>(slots.size / 2)
            while (remaining.isNotEmpty()) {
                val present = remaining.map { slots[it] }
                val free = remaining.filter { Rules.isFree(slots[it], present, easy = false) }
                if (free.size < 2) break
                val a = pickHighFirst(free, slots, random)
                val b = pickHighFirst(free - a, slots, random)
                pairs += a to b
                remaining.remove(a)
                remaining.remove(b)
            }
            if (remaining.isEmpty()) return pairs
        }
        return null
    }

    /** Tiles on higher layers are taken first more often: that keeps tall stacks from being left over. */
    private fun pickHighFirst(candidates: List<Int>, slots: List<Slot>, random: Random): Int {
        val weights = candidates.map { 1 + 3 * slots[it].z }
        var roll = random.nextInt(weights.sum())
        for (i in candidates.indices) {
            roll -= weights[i]
            if (roll < 0) return candidates[i]
        }
        return candidates.last()
    }

    /** A new, solvable deal for a level: [faceCount] different pictures, chosen at random. */
    fun deal(slots: List<Slot>, faceCount: Int, random: Random): List<Tile> {
        val pairs = requireNotNull(removalPairs(slots, random, attempts = 2000)) {
            "This layout cannot be dealt"
        }
        val faces = (0 until FACE_COUNT).shuffled(random).take(faceCount.coerceIn(1, FACE_COUNT))
        val pairFaces = List(pairs.size) { faces[it % faces.size] }.shuffled(random)
        val faceOf = IntArray(slots.size)
        pairs.forEachIndexed { i, (a, b) ->
            faceOf[a] = pairFaces[i]
            faceOf[b] = pairFaces[i]
        }
        return slots.mapIndexed { i, slot -> Tile(i, slot, faceOf[i]) }
    }

    class Shuffled(val tiles: List<Tile>, val relocated: Boolean)

    /**
     * Mixes the faces of the remaining tiles so that the board can be cleared again.
     * If the tiles left lie so that no order can clear them (for example two tiles on top of each other),
     * they are moved to a new, flat arrangement: then [Shuffled.relocated] is true.
     */
    fun reshuffle(tiles: List<Tile>, random: Random): Shuffled {
        if (tiles.size < 2) return Shuffled(tiles, relocated = false)
        var slots = tiles.map { it.slot }
        var pairs = removalPairs(slots, random)
        var relocated = false
        if (pairs == null) {
            slots = flatArrangement(tiles.size, Bounds.of(slots))
            pairs = requireNotNull(removalPairs(slots, random, attempts = 2000))
            relocated = true
        }
        val facePairs = pairUpFaces(tiles.map { it.face }).shuffled(random)
        val faceOf = IntArray(tiles.size)
        pairs.forEachIndexed { i, (a, b) ->
            faceOf[a] = facePairs[i]
            faceOf[b] = facePairs[i]
        }
        return Shuffled(
            tiles.mapIndexed { i, tile -> tile.copy(slot = slots[i], face = faceOf[i]) },
            relocated,
        )
    }

    /** One entry per pair of equal faces. A lone face (only after a damaged save) is paired with another one. */
    private fun pairUpFaces(faces: List<Int>): List<Int> {
        val result = ArrayList<Int>()
        val leftovers = ArrayList<Int>()
        faces.groupingBy { it }.eachCount().forEach { (face, count) ->
            repeat(count / 2) { result += face }
            if (count % 2 != 0) leftovers += face
        }
        leftovers.chunked(2).forEach { result += it.first() }
        return result
    }

    /**
     * Up to five tiles in a row and six rows, centred on where the board was; anything more goes on a
     * second layer. Any even number of tiles laid out like this can be cleared.
     */
    fun flatArrangement(count: Int, around: Bounds): List<Slot> {
        val columns = minOf(5, count)
        val perLayer = columns * 6
        val bottom = minOf(count, perLayer)
        val rows = (bottom + columns - 1) / columns
        val left = ((around.minX + around.maxX + 2) / 2 - columns).coerceAtLeast(0)
        val top = ((around.minY + around.maxY + 2) / 2 - rows).coerceAtLeast(0)
        return List(count) { i ->
            val layer = i / perLayer
            val index = i % perLayer
            Slot(left + 2 * (index % columns), top + 2 * (index / columns), layer)
        }
    }
}
