package hu.ulpifex.mahjong.game

import kotlin.random.Random

/**
 * Puts faces on tiles.
 *
 * We clear the board once ourselves, one group of tiles at a time, each group lying free at its turn, and
 * give every group a face of its own. Such a board can be cleared whichever two equal free tiles the player
 * takes together: in any position, the earliest group that still has tiles on the board lies free (whatever
 * lay on it belonged to earlier groups, which are gone), and its face has an even number of tiles left, so
 * two equal free tiles are always there.
 *
 * A trap breaks this on purpose. Its face gets two groups, A1 A2 and right after them B1 B2, where A2 is the
 * last tile lying on B2. While A1, A2 and B1 lie free, taking A1 with B1 leaves A2 lying on B2, and those two
 * can never be taken. Every other choice is fine, so whoever takes the tile lying on an equal one first never
 * falls in. A trap is only set where A1 and B1 cannot lie free without A2, so all three are always in sight.
 */
object Dealer {
    /** Both tile sets have this many different pictures. */
    const val FACE_COUNT = 24

    /**
     * How a level is dealt: [faces] different pictures (more only if the layout needs them), [traps] of them
     * traps. [hide] goes from 0 to 1: how often the partner of a tile comes free only when that pair is next,
     * so that fewer pairs are in sight at once.
     */
    data class Plan(val faces: Int, val traps: Int = 0, val hide: Double = 0.0)

    /** Whether the tiles of [slots] can be taken away two by two at all. */
    fun canBeCleared(slots: List<Slot>): Boolean =
        slots.size % 2 == 0 &&
            arrange(Stacking(slots), List(slots.size / 2) { 2 }, 0, 0.0, Random(1), 300) != null

    /** A new deal for a level, with the pictures chosen at random. */
    fun deal(slots: List<Slot>, plan: Plan, random: Random): List<Tile> {
        val stacking = Stacking(slots)
        val pairs = slots.size / 2
        // If the plan does not work out, fewer traps, more faces and at last no hiding make it easier to deal.
        for (hide in listOf(plan.hide, 0.0).distinct()) {
            for (traps in plan.traps.coerceIn(0, (pairs - 1) / 2) downTo 0) {
                val plain = pairs - 2 * traps
                val fewest = (plan.faces - traps).coerceIn(1, plain)
                for (count in fewest..maxOf(fewest, minOf(FACE_COUNT - traps, plain))) {
                    val faceOf = arrange(stacking, shareOut(plain, count), traps, hide, random, 200) ?: continue
                    val faces = (0 until FACE_COUNT).shuffled(random)
                    return slots.mapIndexed { i, slot -> Tile(i, slot, faces[faceOf[i]]) }
                }
            }
        }
        error("This layout cannot be dealt")
    }

    /** How many tiles each of [faceCount] faces gets when [pairs] pairs are shared out as evenly as possible. */
    private fun shareOut(pairs: Int, faceCount: Int): List<Int> =
        List(faceCount) { 2 * (pairs / faceCount + if (it < pairs % faceCount) 1 else 0) }

    /**
     * Gives every tile a face as described above: face i (for i below sizes.size) to one group of sizes[i]
     * tiles, and the [traps] faces after those to traps. Returns null if no way was found.
     */
    private fun arrange(
        stacking: Stacking, sizes: List<Int>, traps: Int, hide: Double, random: Random, attempts: Int,
    ): IntArray? {
        repeat(attempts) { arrangeOnce(stacking, sizes, traps, hide, random)?.let { return it } }
        return null
    }

    private fun arrangeOnce(stacking: Stacking, sizes: List<Int>, traps: Int, hide: Double, random: Random): IntArray? {
        val n = stacking.size
        val lying = IntArray(n) { stacking.over[it].size } // how many tiles still lie on each tile
        val since = IntArray(n) // the turn each tile came free
        val faceOf = IntArray(n) { -1 }
        val free = (0 until n).filterTo(ArrayList()) { lying[it] == 0 }
        // Bigger faces first, while there is room for them.
        val waiting = sizes.indices.shuffled(random).sortedByDescending { sizes[it] }.toMutableList()
        var trapsLeft = traps
        var turn = 0
        var left = n

        fun take(tile: Int, face: Int) {
            faceOf[tile] = face
            free.remove(tile)
            left--
            for (t in stacking.under[tile]) {
                if (--lying[t] == 0) {
                    free += t
                    since[t] = turn + 1
                }
            }
        }

        while (left > 0) {
            if (trapsLeft > 0 && random.nextInt(left / 2) < 2 * trapsLeft) {
                val trap = findTrap(stacking, free, lying, random)
                if (trap != null) {
                    val face = sizes.size + traps - trapsLeft
                    take(trap[0], face)
                    take(trap[1], face)
                    turn++
                    take(trap[2], face)
                    take(trap[3], face)
                    turn++
                    trapsLeft--
                    continue
                }
            }
            val next = waiting.firstOrNull { sizes[it] <= free.size } ?: return null
            waiting.remove(next)
            // The whole group is chosen before any of it is taken: it has to lie free all at once.
            val group = ArrayList<Int>()
            repeat(sizes[next]) { k ->
                val choice = free.filter { it !in group }
                group += when {
                    random.nextDouble() >= hide -> pickHighFirst(choice, stacking.slots, random)
                    // The tile that has just come free, with the one that has been waiting longest: their pair
                    // was not in sight before.
                    k == 0 -> choice.filter { since[it] == choice.maxOf { t -> since[t] } }.random(random)
                    else -> choice.filter { since[it] == choice.minOf { t -> since[t] } }.random(random)
                }
            }
            for (tile in group) take(tile, next)
            turn++
        }
        return if (waiting.isEmpty() && trapsLeft == 0) faceOf else null
    }

    /**
     * Tiles for a trap, as A1 A2 B1 B2 (see above), or null if there are none. B2 lies under A2 and under
     * nothing else any more; A1, A2 and B1 are free. Whatever lay on A2 at the start also lay on A1 or B1, and
     * whatever lay on B2 (but A2) also lay on one of the three: so whenever A1 and B1 lie free, A2 does too,
     * with only A2 on B2, which lets the player see the fourth equal tile peeping out.
     */
    private fun findTrap(stacking: Stacking, free: List<Int>, lying: IntArray, random: Random): IntArray? {
        if (free.size < 3) return null
        val over = stacking.over
        for (a2 in free.shuffled(random)) {
            val b2 = stacking.under[a2].filter { lying[it] == 1 }.randomOrNull(random) ?: continue
            val others = free.filter { it != a2 }
            val options = ArrayList<IntArray>()
            for (i in others.indices) for (j in i + 1 until others.size) {
                val a1 = others[i]
                val b1 = others[j]
                val inSight = over[a2].all { it in over[a1] || it in over[b1] } &&
                    over[b2].all { it == a2 || it in over[a1] || it in over[b1] || it in over[a2] }
                if (inSight) options += intArrayOf(a1, a2, b1, b2)
            }
            options.randomOrNull(random)?.let { return it }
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
     * Mixes the faces of the remaining tiles so that any two equal free tiles can be taken: no traps after a
     * shuffle. If the tiles left lie so that this does not work (for example two tiles on top of each other),
     * they are moved to a new, flat arrangement: then [Shuffled.relocated] is true.
     */
    fun reshuffle(tiles: List<Tile>, random: Random): Shuffled {
        if (tiles.size < 2) return Shuffled(tiles, relocated = false)
        val counts = evenCounts(tiles.map { it.face })
        val faces = counts.keys.toList()
        val sizes = faces.map { counts.getValue(it) }
        var slots = tiles.map { it.slot }
        var relocated = false
        var placed = arrange(Stacking(slots), sizes, 0, 0.0, random, 300)
        if (placed == null) {
            slots = flatArrangement(tiles.size, Bounds.of(slots))
            relocated = true
            placed = arrange(Stacking(slots), sizes, 0, 0.0, random, 2000)
        }
        if (placed == null) {
            // Never seen in practice: fall back to giving each pair a turn of its own.
            val pairFaces = faces.flatMap { face -> List(counts.getValue(face) / 2) { face } }
            val byPair = requireNotNull(arrange(Stacking(slots), pairFaces.map { 2 }, 0, 0.0, random, 2000))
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
