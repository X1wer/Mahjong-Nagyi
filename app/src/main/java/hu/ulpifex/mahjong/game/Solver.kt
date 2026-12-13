package hu.ulpifex.mahjong.game

import java.util.BitSet

/**
 * Looks ahead for the hint: can the tiles left still all be taken, and which pair keeps it that way?
 * Only traps (see [Dealer]) give real choices, so the search is short; it gives up after a set number of
 * positions all the same and then just suggests the highest pair.
 */
object Solver {
    sealed interface Advice {
        data class Take(val a: Tile, val b: Tile) : Advice

        /** The tiles left can no longer all be taken, whatever comes next. */
        data object Lost : Advice

        /** No two equal tiles lie free right now. */
        data object NoPairs : Advice
    }

    fun advise(tiles: List<Tile>, budget: Int = 20_000): Advice {
        val board = Board(tiles)
        // A pyramid is taken from the top, so the highest pair comes first.
        val pairs = board.availablePairs().sortedByDescending { (a, b) -> a.slot.z + b.slot.z }
        if (pairs.isEmpty()) return Advice.NoPairs
        val search = Search(tiles, budget)
        val index = tiles.withIndex().associate { (i, t) -> t.id to i }
        val all = BitSet(tiles.size).apply { set(0, tiles.size) }
        return try {
            if (!search.clearable(all)) return Advice.Lost
            val safe = pairs.firstOrNull { (a, b) ->
                search.clearable((all.clone() as BitSet).apply { clear(index.getValue(a.id)); clear(index.getValue(b.id)) })
            }
            if (safe == null) Advice.Lost else Advice.Take(safe.first, safe.second)
        } catch (_: Search.TooLong) {
            Advice.Take(pairs.first().first, pairs.first().second)
        }
    }

    /** Whether all of [tiles] can be taken (true too if the search takes too long). */
    fun clearable(tiles: List<Tile>, budget: Int = 20_000): Boolean = try {
        Search(tiles, budget).clearable(BitSet(tiles.size).apply { set(0, tiles.size) })
    } catch (_: Search.TooLong) {
        true
    }

    private class Search(tiles: List<Tile>, private val budget: Int) {
        class TooLong : RuntimeException()

        private val faces = tiles.map { it.face }.toIntArray()
        private val over = Stacking(tiles.map { it.slot }).over
        private val dead = HashSet<BitSet>()
        private var visited = 0

        /** [start] holds the indices of the tiles still on the board. */
        fun clearable(start: BitSet): Boolean {
            val left = start.clone() as BitSet
            takeSettledFaces(left)
            if (left.isEmpty) return true
            if (left in dead) return false
            if (++visited > budget) throw TooLong()
            val free = ArrayList<Int>()
            left.each { if (isFree(it, left)) free += it }
            for (i in free.indices) for (j in i + 1 until free.size) {
                val a = free[i]
                val b = free[j]
                if (faces[a] != faces[b]) continue
                left.clear(a)
                left.clear(b)
                val ok = clearable(left)
                left.set(a)
                left.set(b)
                if (ok) return true
            }
            dead += left
            return false
        }

        /**
         * Takes away every face whose tiles left all lie free. That is never wrong: they can only go with each
         * other, and taking a tile away never stops another from being free.
         */
        private fun takeSettledFaces(left: BitSet) {
            do {
                val total = HashMap<Int, Int>()
                val loose = HashMap<Int, Int>()
                left.each { i ->
                    total.merge(faces[i], 1, Int::plus)
                    if (isFree(i, left)) loose.merge(faces[i], 1, Int::plus)
                }
                val settled = total.filter { (face, n) -> n % 2 == 0 && loose[face] == n }.keys
                if (settled.isEmpty()) return
                val gone = ArrayList<Int>()
                left.each { if (faces[it] in settled) gone += it }
                for (i in gone) left.clear(i)
            } while (true)
        }

        private fun isFree(i: Int, left: BitSet): Boolean = over[i].none { left[it] }

        private inline fun BitSet.each(action: (Int) -> Unit) {
            var i = nextSetBit(0)
            while (i >= 0) {
                action(i)
                i = nextSetBit(i + 1)
            }
        }
    }
}
