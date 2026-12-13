package hu.ulpifex.mahjong.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class RulesTest {
    private fun row(vararg xs: Int, y: Int = 0, z: Int = 0) = xs.map { Slot(it, y, z) }

    @Test
    fun `in a row only the two ends are free`() {
        val slots = row(0, 2, 4)
        assertTrue(Rules.isFree(slots[0], slots, easy = false))
        assertFalse(Rules.isFree(slots[1], slots, easy = false))
        assertTrue(Rules.isFree(slots[2], slots, easy = false))
    }

    @Test
    fun `easy rule ignores the sides`() {
        val slots = row(0, 2, 4)
        assertTrue(Rules.isFree(slots[1], slots, easy = true))
    }

    @Test
    fun `a covered tile is never free`() {
        val bottom = Slot(0, 0, 0)
        val top = Slot(1, 1, 1) // half a tile off, still on it
        val slots = listOf(bottom, top)
        assertFalse(Rules.isFree(bottom, slots, easy = false))
        assertFalse(Rules.isFree(bottom, slots, easy = true))
        assertTrue(Rules.isFree(top, slots, easy = false))
    }

    @Test
    fun `a tile half a row lower still blocks the side`() {
        val slots = listOf(Slot(0, 0, 0), Slot(2, 1, 0), Slot(4, 0, 0))
        assertFalse(Rules.isFree(slots[1], slots, easy = false))
    }

    @Test
    fun `tiles in other rows do not block`() {
        val slots = listOf(Slot(0, 0, 0), Slot(2, 2, 0), Slot(4, 0, 0))
        assertTrue(Rules.isFree(slots[1], slots, easy = false))
    }
}

class LevelsTest {
    @Test
    fun `there are plenty of levels`() {
        assertTrue("only ${Levels.craftedCount} levels", Levels.craftedCount >= 100)
    }

    @Test
    fun `every layout is valid and fits a phone`() {
        Levels.layouts.forEachIndexed { i, slots ->
            val level = i + 1
            assertTrue("level $level has ${slots.size} tiles", slots.size % 2 == 0 && slots.size in 6..80)
            val b = Bounds.of(slots)
            assertTrue("level $level too wide", b.maxX + 2 - b.minX <= Levels.MAX_WIDTH)
            assertTrue("level $level too tall", b.maxY + 2 - b.minY <= Levels.MAX_HEIGHT)
            for (a in slots.indices) for (c in a + 1 until slots.size) {
                val s = slots[a]
                val t = slots[c]
                assertFalse("level $level: $s and $t overlap", s.z == t.z && Rules.overlaps(s, t))
            }
            assertEquals("level $level has duplicate slots", slots.size, slots.toSet().size)
        }
    }

    @Test
    fun `levels grow slowly`() {
        assertTrue(Levels.layouts.take(5).all { it.size <= 12 })
        assertTrue(Levels.layouts.takeLast(5).all { it.size >= 40 })
    }

    @Test
    fun `every level is a pyramid of shifted layers`() {
        Levels.layouts.forEachIndexed { i, slots ->
            val level = i + 1
            val maxZ = slots.maxOf { it.z }
            assertTrue("level $level is flat", maxZ >= 1)
            val set = slots.toSet()
            fun covers(s: Slot, hx: Int, hy: Int) = hx in s.x..s.x + 1 && hy in s.y..s.y + 1
            for (s in slots) if (s.z > 0) {
                for (hx in s.x..s.x + 1) for (hy in s.y..s.y + 1) {
                    assertTrue("level $level: $s floats", slots.any { it.z == s.z - 1 && covers(it, hx, hy) })
                }
                // Shifted half a tile, so it rests on several tiles and covers part of each.
                assertFalse("level $level: $s sits straight", Slot(s.x, s.y, s.z - 1) in set)
                assertTrue("level $level: $s rests on one tile", slots.count { it.z == s.z - 1 && Rules.overlaps(it, s) } >= 2)
            }
            for (z in 1..maxZ) {
                assertTrue("level $level: layer $z is not smaller", slots.count { it.z == z } < slots.count { it.z == z - 1 })
            }
            // Next to each other, stacks differ by at most one layer, so a raised tile does not reach into the
            // picture beside it.
            val height = HashMap<Pair<Int, Int>, Int>()
            for (s in slots) for (hx in s.x..s.x + 1) for (hy in s.y..s.y + 1) height.merge(hx to hy, s.z + 1, ::maxOf)
            for ((cell, h) in height) for ((dx, dy) in listOf(1 to 0, 0 to 1)) {
                val other = height[cell.first + dx to cell.second + dy] ?: continue
                assertTrue("level $level: steep step at $cell", abs(h - other) <= 1)
            }
        }
    }

    @Test
    fun `endless levels after the hand-made ones`() {
        val n = Levels.craftedCount
        for (level in n + 1..n + 100) {
            val slots = Levels.layoutFor(level)
            assertTrue(slots.isNotEmpty())
        }
    }

    @Test
    fun `print the level list`() {
        Levels.layouts.forEachIndexed { i, s ->
            val b = Bounds.of(s)
            println(
                "level ${i + 1}: ${s.size} tiles, ${b.maxZ + 1} layers, " +
                    "${b.columns}x${b.rows}, ${Levels.faceCountFor(i + 1, s.size)} faces"
            )
        }
    }
}

class DealerTest {
    @Test
    fun `every level can be dealt and solved`() {
        val random = Random(7)
        for (level in 1..Levels.craftedCount) {
            val slots = Levels.layoutFor(level)
            repeat(3) {
                val tiles = runCatching { Dealer.deal(slots, Levels.faceCountFor(level, slots.size), random) }
                    .getOrElse { throw AssertionError("level $level: $slots", it) }
                assertEquals(slots.size, tiles.size)
                tiles.groupingBy { it.face }.eachCount().forEach { (face, count) ->
                    assertTrue("level $level face $face appears $count times", count % 2 == 0)
                }
                val solution = Solver(tiles, easy = false).solve(maxNodes = 200_000)
                assertNotNull("level $level was dealt unsolvable", solution)
                assertTrue(replay(tiles, solution!!))
            }
        }
    }

    @Test
    fun `reshuffle keeps the faces and the places and stays solvable`() {
        val random = Random(11)
        val slots = Levels.layoutFor(60)
        val tiles = Dealer.deal(slots, 12, random).drop(0)
        // Take a few pairs first, like a player would.
        var current = tiles
        repeat(5) {
            val pair = Board(current).availablePairs(easy = false).first()
            current = current.filter { it.id != pair.first.id && it.id != pair.second.id }
        }
        val shuffled = Dealer.reshuffle(current, random)
        assertFalse(shuffled.relocated)
        assertEquals(current.map { it.slot }, shuffled.tiles.map { it.slot })
        assertEquals(current.map { it.face }.sorted(), shuffled.tiles.map { it.face }.sorted())
        assertNotNull(Solver(shuffled.tiles, easy = false).solve(maxNodes = 200_000))
    }

    @Test
    fun `two tiles on top of each other are moved apart`() {
        val stuck = listOf(Tile(0, Slot(0, 0, 0), 3), Tile(1, Slot(0, 0, 1), 3))
        assertTrue(Board(stuck).availablePairs(easy = false).isEmpty())
        val shuffled = Dealer.reshuffle(stuck, Random(1))
        assertTrue(shuffled.relocated)
        assertEquals(1, Board(shuffled.tiles).availablePairs(easy = false).size)
    }

    @Test
    fun `relocating many tiles still gives a solvable board`() {
        for (count in listOf(2, 10, 30, 32, 44, 70)) {
            val slots = Dealer.flatArrangement(count, Bounds(0, 0, 8, 10, 3))
            assertEquals(count, slots.toSet().size)
            assertNotNull("count $count", Dealer.removalPairs(slots, Random(count)))
        }
    }

    private fun replay(tiles: List<Tile>, pairs: List<Pair<Int, Int>>): Boolean {
        var current = tiles
        for ((a, b) in pairs) {
            val board = Board(current)
            val ta = current.first { it.id == a }
            val tb = current.first { it.id == b }
            if (ta.face != tb.face || !board.isFree(ta, false) || !board.isFree(tb, false)) return false
            current = current.filter { it.id != a && it.id != b }
        }
        return current.isEmpty()
    }
}

class SolverTest {
    @Test
    fun `hint points at a pair that can be taken`() {
        val random = Random(3)
        for (level in listOf(1, 20, 50, 90)) {
            val tiles = Dealer.deal(Levels.layoutFor(level), 10, random)
            val (a, b) = Solver(tiles, easy = false).hint()!!
            val board = Board(tiles)
            val ta = tiles.first { it.id == a }
            val tb = tiles.first { it.id == b }
            assertEquals(ta.face, tb.face)
            assertTrue(board.isFree(ta, false) && board.isFree(tb, false))
        }
    }

    @Test
    fun `no hint when nothing matches`() {
        val tiles = listOf(Tile(0, Slot(0, 0, 0), 1), Tile(1, Slot(4, 0, 0), 2))
        assertEquals(null, Solver(tiles, easy = false).hint())
    }
}

class SaveFormatTest {
    @Test
    fun `round trip`() {
        val tiles = Dealer.deal(Levels.layoutFor(30), 8, Random(5))
        val game = SavedGame(30, tiles.size, tiles.drop(2))
        assertEquals(game, SaveFormat.decode(SaveFormat.encode(game)))
    }

    @Test
    fun `damaged text is ignored`() {
        assertEquals(null, SaveFormat.decode("garbage"))
        assertEquals(null, SaveFormat.decode("1|3|10|1,2,3"))
        assertEquals(null, SaveFormat.decode("2|3|10|1,0,0,0,4"))
    }
}
