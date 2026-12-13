package hu.ulpifex.mahjong.game

import kotlin.random.Random

/**
 * Puts faces on tiles so that the board can always be cleared, whichever two equal free tiles the player
 * takes together.
 *
 * The trick: we clear the board once ourselves, in rounds. Each round takes tiles that are free at that
 * moment, and every face goes to the tiles of one round only. Now look at any position in a game: the
 * earliest round that still has tiles on the board lies free (whatever lay on it belonged to earlier
 * rounds, which are gone), and each of its faces has an even number of tiles left (pairs are always taken
 * from the same face, and that face is nowhere else). So two equal free tiles are always there.
 */
object Dealer {
    /** Both tile sets have this many different pictures. */
    const val FACE_COUNT = 24

    /** Whether the tiles of [slots] can be taken away two by two at all. */
    fun canBeCleared(slots: List<Slot>): Boolean =
        slots.size % 2 == 0 && placeFaces(slots, List(slots.size / 2) { 2 }, Random(1)) != null

    /**
     * A new deal for a level, with [faceCount] different pictures chosen at random (more if the layout
     * needs them).
     */
    fun deal(slots: List<Slot>, faceCount: Int, random: Random): List<Tile> {
        val pairs = slots.size / 2
        val fewest = faceCount.coerceIn(1, maxOf(pairs, 1))
        for (count in fewest..maxOf(fewest, minOf(FACE_COUNT, pairs))) {
            val placed = placeFaces(slots, shareOut(pairs, count), random) ?: continue
            val faces = (0 until FACE_COUNT).shuffled(random)
            return slots.mapIndexed { i, slot -> Tile(i, slot, faces[placed[i]]) }
        }
        error("This layout cannot be dealt")
    }

    /** How many tiles each of [faceCount] faces gets when [pairs] pairs are shared out as evenly as possible. */
    private fun shareOut(pairs: Int, faceCount: Int): List<Int> =
        List(faceCount) { 2 * (pairs / faceCount + if (it < pairs % faceCount) 1 else 0) }

    /**
     * Gives every tile one of the faces 0 until [sizes].size, face i to exactly sizes[i] tiles, in rounds as
     * described above. Returns null if no way was found.
     */
    private fun placeFaces(slots: List<Slot>, sizes: List<Int>, random: Random, attempts: Int = 300): IntArray? {
        repeat(attempts) {
            val faceOf = IntArray(slots.size)
            val remaining = slots.indices.toMutableList()
            // Bigger faces first, so that none is left over at the end without room for it.
            val waiting = sizes.indices.shuffled(random).sortedByDescending { sizes[it] }.toMutableList()
            while (remaining.isNotEmpty()) {
                val present = remaining.map { slots[it] }
                val free = remaining.filterTo(ArrayList()) { Rules.isFree(slots[it], present) }
                var room = free.size
                val round = ArrayList<Int>()
                for (face in waiting) {
                    if (sizes[face] <= room) {
                        round += face
                        room -= sizes[face]
                    }
                }
                if (round.isEmpty()) break
                for (face in round) {
                    repeat(sizes[face]) {
                        val tile = pickHighFirst(free, slots, random)
                        free.remove(tile)
                        remaining.remove(tile)
                        faceOf[tile] = face
                    }
                }
                waiting.removeAll(round)
            }
            if (remaining.isEmpty()) return faceOf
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

    class Shuffled(val tiles: List<Tile>, val relocated: Boolean)

    /**
     * Mixes the faces of the remaining tiles, again so that any two equal free tiles can be taken.
     * If the tiles left lie so that this does not work (for example two tiles on top of each other),
     * they are moved to a new, flat arrangement: then [Shuffled.relocated] is true.
     */
    fun reshuffle(tiles: List<Tile>, random: Random): Shuffled {
        if (tiles.size < 2) return Shuffled(tiles, relocated = false)
        val counts = evenCounts(tiles.map { it.face })
        val faces = counts.keys.toList()
        val sizes = faces.map { counts.getValue(it) }
        var slots = tiles.map { it.slot }
        var relocated = false
        var placed = placeFaces(slots, sizes, random)
        if (placed == null) {
            slots = flatArrangement(tiles.size, Bounds.of(slots))
            relocated = true
            placed = placeFaces(slots, sizes, random, attempts = 2000)
        }
        if (placed == null) {
            // Never seen in practice: fall back to giving each pair a round of its own.
            val pairFaces = faces.flatMap { face -> List(counts.getValue(face) / 2) { face } }
            val byPair = requireNotNull(placeFaces(slots, pairFaces.map { 2 }, random, attempts = 2000))
            return Shuffled(tiles.mapIndexed { i, t -> t.copy(slot = slots[i], face = pairFaces[byPair[i]]) }, relocated)
        }
        return Shuffled(tiles.mapIndexed { i, t -> t.copy(slot = slots[i], face = faces[placed[i]]) }, relocated)
    }

    /** How many tiles each face has, every count even. A lone face (only after a damaged save) is merged into another. */
    private fun evenCounts(faces: List<Int>): Map<Int, Int> {
        val counts = faces.groupingBy { it }.eachCount().toMutableMap()
        val odd = counts.filterValues { it % 2 != 0 }.keys.toList()
        for (i in 0 until odd.size - 1 step 2) {
            counts[odd[i]] = counts.getValue(odd[i]) + 1
            counts[odd[i + 1]] = counts.getValue(odd[i + 1]) - 1
        }
        return counts.filterValues { it > 0 }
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
