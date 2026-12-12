package hu.ulpifex.mahjong.game

/**
 * Looks for an order that clears the board, so the hint can point at a pair that does not lead
 * into a dead end. The search has a node budget; when it runs out the hint falls back to any pair.
 */
class Solver(private val tiles: List<Tile>, private val easy: Boolean) {
    private val n = tiles.size
    private val faces = IntArray(n) { tiles[it].face }
    private val heights = IntArray(n) { tiles[it].slot.z }
    private val coverers: Array<IntArray>
    private val lefts: Array<IntArray>
    private val rights: Array<IntArray>

    init {
        val slots = tiles.map { it.slot }
        coverers = Array(n) { i ->
            slots.indices.filter { j -> slots[j].z > slots[i].z && Rules.overlaps(slots[i], slots[j]) }.toIntArray()
        }
        lefts = Array(n) { i -> sideNeighbours(slots, i, -2) }
        rights = Array(n) { i -> sideNeighbours(slots, i, 2) }
    }

    private fun sideNeighbours(slots: List<Slot>, i: Int, dx: Int): IntArray =
        slots.indices.filter { j ->
            slots[j].z == slots[i].z && slots[j].x == slots[i].x + dx && kotlin.math.abs(slots[j].y - slots[i].y) < 2
        }.toIntArray()

    private val present = BooleanArray(n) { true }
    private val faceLeft = HashMap<Int, Int>().apply { faces.forEach { merge(it, 1, Int::plus) } }
    private val failed = HashSet<State>()
    private var nodes = 0
    private var budget = 0

    private data class State(val low: Long, val high: Long)

    private class OutOfBudget : RuntimeException()

    private fun isFree(i: Int): Boolean {
        if (coverers[i].any { present[it] }) return false
        if (easy) return true
        return lefts[i].none { present[it] } || rights[i].none { present[it] }
    }

    /** Tile ids of the pairs that clear the board in order, or null if none was found within [maxNodes]. */
    fun solve(maxNodes: Int = 60_000): List<Pair<Int, Int>>? {
        if (n > 128) return null
        budget = maxNodes
        nodes = 0
        val path = ArrayList<Pair<Int, Int>>()
        return try {
            if (search(path)) path.map { (a, b) -> tiles[a].id to tiles[b].id } else null
        } catch (_: OutOfBudget) {
            null
        }
    }

    /**
     * The pair the hint shows: the first step of a solution if one is found, otherwise the free pair
     * highest up. Null only when no pair can be taken at all.
     */
    fun hint(maxNodes: Int = 60_000): Pair<Int, Int>? {
        solve(maxNodes)?.firstOrNull()?.let { return it }
        return Board(tiles).availablePairs(easy)
            .maxByOrNull { (a, b) -> a.slot.z + b.slot.z }
            ?.let { (a, b) -> a.id to b.id }
    }

    private fun search(path: MutableList<Pair<Int, Int>>): Boolean {
        if (path.size * 2 == n) return true
        if (++nodes > budget) throw OutOfBudget()
        val state = currentState()
        if (state in failed) return false

        val free = (0 until n).filter { present[it] && isFree(it) }
        val byFace = free.groupBy { faces[it] }

        // If every remaining copy of a face is free, taking two of them can never hurt: try only that.
        val safe = byFace.entries.firstOrNull { (face, list) -> list.size >= 2 && list.size == faceLeft[face] }
        val moves: List<Pair<Int, Int>> = if (safe != null) {
            listOf(safe.value[0] to safe.value[1])
        } else {
            byFace.values.flatMap { list ->
                buildList { for (i in list.indices) for (j in i + 1 until list.size) add(list[i] to list[j]) }
            }.sortedByDescending { (a, b) -> heights[a] + heights[b] }
        }

        for ((a, b) in moves) {
            take(a, b)
            path += a to b
            if (search(path)) return true
            path.removeAt(path.lastIndex)
            putBack(a, b)
        }
        failed += state
        return false
    }

    private fun take(a: Int, b: Int) {
        present[a] = false
        present[b] = false
        faceLeft.merge(faces[a], -2, Int::plus)
    }

    private fun putBack(a: Int, b: Int) {
        present[a] = true
        present[b] = true
        faceLeft.merge(faces[a], 2, Int::plus)
    }

    private fun currentState(): State {
        var low = 0L
        var high = 0L
        for (i in 0 until n) {
            if (present[i]) {
                if (i < 64) low = low or (1L shl i) else high = high or (1L shl (i - 64))
            }
        }
        return State(low, high)
    }
}
