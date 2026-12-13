package hu.ulpifex.mahjong.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class RulesTest {
    @Test
    fun `tiles side by side are all free`() {
        val slots = listOf(Slot(0, 0, 0), Slot(2, 0, 0), Slot(4, 0, 0), Slot(2, 1, 0))
        for (s in slots) assertTrue("$s", Rules.isFree(s, slots))
    }

    @Test
    fun `a covered tile is never free`() {
        val bottom = Slot(0, 0, 0)
        val top = Slot(1, 1, 1) // half a tile off, still partly on it
        val slots = listOf(bottom, top)
        assertFalse(Rules.isFree(bottom, slots))
        assertTrue(Rules.isFree(top, slots))
    }

    @Test
    fun `a higher tile beside it does not cover it`() {
        val slots = listOf(Slot(0, 0, 0), Slot(2, 0, 1))
        assertTrue(Rules.isFree(slots[0], slots))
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
    fun `levels grow from small to big`() {
        assertTrue(Levels.layouts.take(5).all { it.size <= 16 })
        assertTrue(Levels.layouts.takeLast(5).all { it.size >= 40 })
    }

    @Test
    fun `traps come in slowly after the safe levels`() {
        val traps = (1..Levels.craftedCount).map { Levels.planFor(it, 40).traps }
        assertTrue(traps.take(Levels.SAFE_LEVELS).all { it == 0 })
        assertEquals(1, traps[Levels.SAFE_LEVELS])
        assertTrue(traps.zipWithNext().all { (a, b) -> b >= a })
        assertEquals(24, Levels.planFor(1, 74).faces)
        assertEquals(4, Levels.planFor(1, 8).faces)
    }

    @Test
    fun `every level is a pyramid of shifted layers`() {
        Levels.layouts.forEachIndexed { i, slots ->
            val level = i + 1
            val maxZ = slots.maxOf { it.z }
            assertTrue("level $level is too low", maxZ + 1 >= Levels.MIN_LAYERS)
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
                    "${b.columns}x${b.rows}, ${Levels.planFor(i + 1, s.size)}"
            )
        }
    }
}

class DealerTest {
    @Test
    fun `the safe levels can be played through whichever pairs are taken`() {
        val random = Random(7)
        for (level in 1..Levels.SAFE_LEVELS) {
            val tiles = dealLevel(level, random)
            repeat(30) { assertTrue("level $level got stuck", playsThrough(tiles, random)) }
        }
    }

    @Test
    fun `every level is dealt as planned and can be cleared`() {
        val random = Random(8)
        for (level in 1..Levels.craftedCount) {
            val slots = Levels.layoutFor(level)
            val plan = Levels.planFor(level, slots.size)
            val tiles = dealLevel(level, random)
            assertEquals(slots, tiles.map { it.slot })
            val counts = tiles.groupingBy { it.face }.eachCount()
            counts.forEach { (face, count) -> assertTrue("level $level face $face appears $count times", count % 2 == 0) }
            // A trap's face is on four tiles, so a trap means one picture less.
            assertEquals("level $level faces", minOf(plan.faces, slots.size / 2 - plan.traps), counts.size)
            assertEquals("level $level traps", plan.traps, trapFaces(tiles).size)
            assertTrue("level $level cannot be cleared with hints", playsWithHints(tiles))
        }
    }

    @Test
    fun `equal tiles lie on each other only in traps`() {
        val random = Random(9)
        for (level in 1..Levels.craftedCount) {
            val tiles = dealLevel(level, random)
            for (face in trapFaces(tiles)) {
                // A trap: four tiles, one of them lying on another.
                assertEquals("level $level", 4, tiles.count { it.face == face })
            }
            if (level <= Levels.SAFE_LEVELS) assertTrue("level $level", trapFaces(tiles).isEmpty())
        }
    }

    @Test
    fun `a trap is always in sight`() {
        val random = Random(12)
        for (level in Levels.SAFE_LEVELS + 1..Levels.craftedCount) {
            val tiles = dealLevel(level, random)
            val over = Stacking(tiles.map { it.slot }).over
            for (face in trapFaces(tiles)) {
                val four = tiles.indices.filter { tiles[it].face == face }
                val upper = four.single { u -> four.any { l -> u in over[l] } }
                val lower = four.single { l -> upper in over[l] }
                val (x, y) = four - upper - lower
                // Whenever the other two lie free, so does the upper one, and only it lies on the lower one.
                assertTrue("level $level", over[upper].all { it in over[x] || it in over[y] })
                assertTrue(
                    "level $level",
                    over[lower].all { it == upper || it in over[x] || it in over[y] || it in over[upper] },
                )
            }
        }
    }

    @Test
    fun `pairing the wrong two of a trap is a dead end`() {
        val random = Random(10)
        var caught = 0
        for (level in Levels.SAFE_LEVELS + 1..Levels.craftedCount step 7) {
            val tiles = dealLevel(level, random)
            // Someone who just takes any pair falls into a trap sometimes, and the hint knows it.
            repeat(10) {
                var current = tiles
                while (current.isNotEmpty() && Solver.clearable(current)) {
                    val (a, b) = Board(current).availablePairs().random(random)
                    current = current.filter { it.id != a.id && it.id != b.id }
                }
                if (current.isNotEmpty()) {
                    caught++
                    val advice = Solver.advise(current)
                    assertTrue("$advice", advice == Solver.Advice.Lost || advice == Solver.Advice.NoPairs)
                }
            }
        }
        assertTrue("nobody fell into a trap", caught > 20)
    }

    @Test
    fun `a careless deal can get stuck and the hint avoids it`() {
        // Four suns, one lying on another: taking the two side ones first leaves a sun on a sun.
        val tiles = listOf(
            Tile(0, Slot(0, 0, 0), 1), Tile(1, Slot(0, 0, 1), 1), Tile(2, Slot(4, 0, 0), 1), Tile(3, Slot(8, 0, 0), 1),
        )
        val random = Random(1)
        assertTrue((1..20).any { !playsThrough(tiles, random) })
        val advice = Solver.advise(tiles) as Solver.Advice.Take
        assertTrue("the upper sun goes first", 1 in listOf(advice.a.id, advice.b.id))
        assertEquals(Solver.Advice.Lost, Solver.advise(tiles.filter { it.id == 0 || it.id == 1 } + Tile(9, Slot(4, 0, 0), 2) + Tile(8, Slot(8, 0, 0), 2)))
        assertFalse(Solver.clearable(tiles.filter { it.id == 0 || it.id == 1 }))
    }

    @Test
    fun `few pictures still deal`() {
        val random = Random(5)
        for (level in listOf(1, 5, 30, 100, Levels.craftedCount)) {
            val slots = Levels.layoutFor(level)
            val tiles = Dealer.deal(slots, Dealer.Plan(faces = 3), random)
            repeat(20) { assertTrue("level $level got stuck", playsThrough(tiles, random)) }
        }
    }

    @Test
    fun `reshuffle keeps the faces and the places and can be played through`() {
        val random = Random(11)
        val slots = Levels.layoutFor(60)
        var current = Dealer.deal(slots, Levels.planFor(60, slots.size), random)
        // Take a few pairs first, like a player would.
        repeat(5) {
            val pair = Board(current).availablePairs().random(random)
            current = current.filter { it.id != pair.first.id && it.id != pair.second.id }
        }
        val shuffled = Dealer.reshuffle(current, random)
        assertFalse(shuffled.relocated)
        assertEquals(current.map { it.slot }, shuffled.tiles.map { it.slot })
        assertEquals(current.map { it.face }.sorted(), shuffled.tiles.map { it.face }.sorted())
        repeat(20) { assertTrue(playsThrough(shuffled.tiles, random)) }
    }

    @Test
    fun `two tiles on top of each other are moved apart`() {
        val stuck = listOf(Tile(0, Slot(0, 0, 0), 3), Tile(1, Slot(0, 0, 1), 3))
        assertTrue(Board(stuck).availablePairs().isEmpty())
        val shuffled = Dealer.reshuffle(stuck, Random(1))
        assertTrue(shuffled.relocated)
        assertEquals(1, Board(shuffled.tiles).availablePairs().size)
    }

    @Test
    fun `relocated tiles can always be cleared`() {
        for (count in listOf(2, 10, 30, 32, 44, 70)) {
            val slots = Dealer.flatArrangement(count, Bounds(0, 0, 8, 10, 3))
            assertEquals(count, slots.toSet().size)
            assertTrue("count $count", Dealer.canBeCleared(slots))
        }
    }

    @Test
    fun `the hint is a pair that can be taken`() {
        val tiles = dealLevel(50, Random(3))
        val advice = Solver.advise(tiles) as Solver.Advice.Take
        assertEquals(advice.a.face, advice.b.face)
        assertTrue(Board(tiles).isFree(advice.a) && Board(tiles).isFree(advice.b))
        assertEquals(Solver.Advice.NoPairs, Solver.advise(listOf(Tile(0, Slot(0, 0, 0), 1), Tile(1, Slot(4, 0, 0), 2))))
    }

    private fun dealLevel(level: Int, random: Random): List<Tile> {
        val slots = Levels.layoutFor(level)
        return runCatching { Dealer.deal(slots, Levels.planFor(level, slots.size), random) }
            .getOrElse { throw AssertionError("level $level: $slots", it) }
    }

    /** Faces with one tile lying on another of the same face. */
    private fun trapFaces(tiles: List<Tile>): Set<Int> = tiles.flatMap { a ->
        tiles.filter { b -> a.face == b.face && b.slot.z > a.slot.z && Rules.overlaps(a.slot, b.slot) }.map { a.face }
    }.toSet()

    /** Plays like someone who takes any two equal free tiles; false if that ever gets stuck. */
    private fun playsThrough(tiles: List<Tile>, random: Random): Boolean {
        var current = tiles
        while (current.isNotEmpty()) {
            val pairs = Board(current).availablePairs()
            if (pairs.isEmpty()) return false
            val (a, b) = pairs.random(random)
            current = current.filter { it.id != a.id && it.id != b.id }
        }
        return true
    }

    /** Plays by always taking the pair the hint shows; false if that ever gets stuck. */
    private fun playsWithHints(tiles: List<Tile>): Boolean {
        var current = tiles
        while (current.isNotEmpty()) {
            val advice = Solver.advise(current) as? Solver.Advice.Take ?: return false
            current = current.filter { it.id != advice.a.id && it.id != advice.b.id }
        }
        return true
    }
}

class SaveFormatTest {
    @Test
    fun `round trip`() {
        val tiles = Dealer.deal(Levels.layoutFor(30), Dealer.Plan(faces = 8), Random(5))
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
