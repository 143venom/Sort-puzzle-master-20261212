package com.example

import com.example.engine.LevelGenerator
import com.example.engine.PuzzleRules
import com.example.engine.PuzzleSolver
import com.example.model.BallColor
import com.example.model.BallItem
import com.example.model.DifficultyTier
import com.example.model.TubeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleEngineTest {

    @Test
    fun puzzleRules_validatesAllConstraintsIncludingCompletedFrozenMysteryAndCapacity5() {
        val tubeA = TubeState(0, 4, listOf(BallItem(1, BallColor.RUBY), BallItem(2, BallColor.SAPPHIRE)))
        val tubeEmpty = TubeState(1, 4, emptyList())
        val tubeSame = TubeState(2, 4, listOf(BallItem(3, BallColor.SAPPHIRE)))
        val tubeDiff = TubeState(3, 4, listOf(BallItem(4, BallColor.GOLD)))
        val tubeCompleted = TubeState(
            4,
            4,
            listOf(
                BallItem(5, BallColor.SAPPHIRE),
                BallItem(6, BallColor.SAPPHIRE),
                BallItem(7, BallColor.SAPPHIRE),
                BallItem(8, BallColor.SAPPHIRE)
            )
        )
        val tubeMixedFull = TubeState(
            5,
            4,
            listOf(
                BallItem(9, BallColor.GOLD),
                BallItem(10, BallColor.SAPPHIRE),
                BallItem(11, BallColor.SAPPHIRE),
                BallItem(12, BallColor.SAPPHIRE)
            )
        )
        val tubeLocked = TubeState(6, 4, emptyList(), isLocked = true)
        val tubeFrozenTop = TubeState(7, 4, listOf(BallItem(13, BallColor.SAPPHIRE, isFrozen = true)))
        val tubeMysteryTop = TubeState(8, 4, listOf(BallItem(14, BallColor.SAPPHIRE, isMystery = true)))

        // Basic matching & empty targets
        assertTrue(PuzzleRules.canMove(tubeA, tubeEmpty))
        assertTrue(PuzzleRules.canMove(tubeA, tubeSame))
        assertFalse(PuzzleRules.canMove(tubeA, tubeA))
        assertFalse(PuzzleRules.canMove(tubeA, tubeDiff))
        assertFalse(PuzzleRules.canMove(tubeA, tubeMixedFull))
        assertFalse(PuzzleRules.canMove(tubeA, tubeLocked))
        assertFalse(PuzzleRules.canMove(tubeEmpty, tubeA))

        // Completed tubes must never accept or emit balls
        assertTrue(tubeCompleted.isCompleted)
        assertFalse(PuzzleRules.canMove(tubeA, tubeCompleted))
        assertFalse(PuzzleRules.canMove(tubeCompleted, tubeEmpty))
        assertFalse(PuzzleRules.canMove(tubeCompleted, tubeSame))

        // Frozen & mystery top balls cannot be moved directly or matched onto mystery top
        assertFalse(PuzzleRules.canMove(tubeFrozenTop, tubeEmpty))
        assertFalse(PuzzleRules.canMove(tubeMysteryTop, tubeEmpty))
        assertFalse(PuzzleRules.canMove(tubeA, tubeMysteryTop))
        assertFalse(PuzzleRules.canMove(tubeLocked, tubeEmpty))

        // Capacity-5 tubes require 5 matching balls to count as completed
        val cap5Partial = TubeState(
            9,
            5,
            listOf(
                BallItem(15, BallColor.EMERALD),
                BallItem(16, BallColor.EMERALD),
                BallItem(17, BallColor.EMERALD),
                BallItem(18, BallColor.EMERALD)
            )
        )
        val cap5Empty = TubeState(10, 5, emptyList())
        assertFalse(cap5Partial.isFull)
        assertFalse(cap5Partial.isCompleted)
        assertTrue(PuzzleRules.canMove(cap5Partial, cap5Empty))

        val cap5Complete = cap5Partial.copy(
            balls = cap5Partial.balls + BallItem(19, BallColor.EMERALD)
        )
        assertTrue(cap5Complete.isFull)
        assertTrue(cap5Complete.isCompleted)
        assertFalse(PuzzleRules.canMove(cap5Complete, cap5Empty))
    }

    @Test
    fun generatedLevels_acrossAllTiersAndBosses_preserveBallCountsAndNeverTrapMysteryOrFrozenTop() {
        val sampleLevels = listOf(
            1, 2, 3, 4, 5, 10, 12, 25, 30, 50, 51, 52, 75, 100, 150, 151, 155, 156,
            300, 305, 350, 600, 601, 602, 650, 657, 800, 1000, 1001, 1010, 1050, 1056,
            1200, 1500, 1800, 2000, 2500, 3000, 3500, 4000, 4500, 4999, 5000
        )
        sampleLevels.forEach { lvl ->
            val spec = LevelGenerator.generateCampaignLevel(lvl)
            assertEquals(lvl, spec.levelNumber)
            assertFalse("Level $lvl should not start solved", PuzzleRules.isLevelSolved(spec.tubes))
            assertTrue("Level $lvl should have at least one legal move", PuzzleRules.hasAnyValidMove(spec.tubes))
            assertNotNull("Level $lvl should yield a hint move", PuzzleSolver.findHintMove(spec.tubes))

            // Verify every color has exactly `capacity` balls
            val colorCounts = spec.tubes.flatMap { it.balls }.groupingBy { it.color }.eachCount()
            assertTrue("Level $lvl must have colors", colorCounts.isNotEmpty())
            colorCounts.forEach { (color, count) ->
                assertEquals("Level $lvl color $color count mismatch", spec.capacity, count)
            }

            // Verify no tube starts with a mystery or frozen ball on top, and locked tubes start empty
            spec.tubes.forEach { tube ->
                if (tube.isLocked) {
                    assertTrue("Locked tube in level $lvl must start empty", tube.isEmpty)
                }
                val top = tube.topBall
                if (top != null) {
                    assertFalse("Level $lvl top ball must not be mystery", top.isMystery)
                    assertFalse("Level $lvl top ball must not be frozen", top.isFrozen)
                }
            }

            // Verify moveLimit (if present) is strictly generous over parMoves
            spec.moveLimit?.let { limit ->
                assertTrue("Level $lvl moveLimit ($limit) must exceed parMoves (${spec.parMoves})", limit >= spec.parMoves + 16)
            }
        }
    }

    @Test
    fun dailyWeeklyAndBossChallenges_areValidAndNonTrivial() {
        val dailySpecs = listOf("2026-01-01", "2026-06-15", "2026-12-11")
        dailySpecs.forEach { key ->
            val daily = LevelGenerator.generateDailyChallenge(key)
            assertFalse(PuzzleRules.isLevelSolved(daily.tubes))
            assertTrue(PuzzleRules.hasAnyValidMove(daily.tubes))
            assertTrue(PuzzleSolver.isSolvable(daily.tubes, maxVisited = 6000))
            daily.tubes.forEach { t ->
                t.topBall?.let {
                    assertFalse(it.isMystery)
                    assertFalse(it.isFrozen)
                }
            }
        }

        val weeklySpecs = listOf("2026-W01", "2026-W25", "2026-W50")
        weeklySpecs.forEach { key ->
            val weekly = LevelGenerator.generateWeeklyEvent(key)
            assertFalse(PuzzleRules.isLevelSolved(weekly.tubes))
            assertTrue(PuzzleRules.hasAnyValidMove(weekly.tubes))
            assertTrue(PuzzleSolver.isSolvable(weekly.tubes, maxVisited = 6000))
            weekly.tubes.forEach { t ->
                if (t.isLocked) assertTrue(t.isEmpty)
                t.topBall?.let {
                    assertFalse(it.isMystery)
                    assertFalse(it.isFrozen)
                }
            }
        }

        for (bossIdx in 1..10) {
            val boss = LevelGenerator.generateBossChallenge(bossIdx)
            assertTrue(boss.isBoss)
            assertFalse(PuzzleRules.isLevelSolved(boss.tubes))
            assertTrue(PuzzleRules.hasAnyValidMove(boss.tubes))
        }
    }

    @Test
    fun earlyAndMidLevels_canBePlayedToCompletionStepByStepViaHints() {
        val testLevels = listOf(1, 2, 3, 4, 5, 8, 12, 25, 52, 156)
        for (lvl in testLevels) {
            val spec = LevelGenerator.generateCampaignLevel(lvl)
            assertTrue("Level $lvl must be verified solvable", PuzzleSolver.isSolvable(spec.tubes, maxVisited = 8000))

            // Simulate actual step-by-step gameplay with mystery reveal, frozen thaw & locked tube unlock
            val tubes = spec.tubes.map { it.copy(balls = it.balls.toList()) }.toMutableList()
            var moves = 0
            val maxSimMoves = 140
            while (!PuzzleRules.isLevelSolved(tubes) && moves < maxSimMoves) {
                val hint = PuzzleSolver.findHintMove(tubes, maxVisited = 5000)
                assertNotNull("Level $lvl stuck after $moves moves", hint)
                val (fromIdx, toIdx) = hint!!
                assertTrue("Hint move must satisfy PuzzleRules.canMove", PuzzleRules.canMove(tubes[fromIdx], tubes[toIdx]))

                val movingBalls = PuzzleRules.movableBalls(tubes[fromIdx], tubes[toIdx])
                assertTrue("movableBalls must not be empty", movingBalls.isNotEmpty())
                val remainingFrom = tubes[fromIdx].balls.dropLast(movingBalls.size).toMutableList()
                if (remainingFrom.isNotEmpty() && remainingFrom.last().isMystery) {
                    remainingFrom[remainingFrom.lastIndex] = remainingFrom.last().copy(isMystery = false)
                }
                val prevToCompleted = tubes[toIdx].isCompleted
                tubes[fromIdx] = tubes[fromIdx].copy(balls = remainingFrom)
                tubes[toIdx] = tubes[toIdx].copy(balls = tubes[toIdx].balls + movingBalls)
                moves++

                val justCompleted = tubes[toIdx].isCompleted && !prevToCompleted
                if (justCompleted) {
                    val lockedIdx = tubes.indexOfFirst { it.isLocked }
                    if (lockedIdx != -1) {
                        tubes[lockedIdx] = tubes[lockedIdx].copy(isLocked = false)
                    }
                }
                if (justCompleted || moves % 4 == 0) {
                    for (i in tubes.indices) {
                        if (tubes[i].balls.any { it.isFrozen }) {
                            tubes[i] = tubes[i].copy(balls = tubes[i].balls.map { it.copy(isFrozen = false) })
                        }
                    }
                }
            }
            assertTrue("Level $lvl did not finish within $maxSimMoves simulated moves", PuzzleRules.isLevelSolved(tubes))
        }
    }

    @Test
    fun highDifficultyLevels_andCapacity5Levels_areSolvable() {
        val highLevels = listOf(180, 350, 650, 657, 1056, 2000, 3500, 5000)
        highLevels.forEach { lvl ->
            val spec = LevelGenerator.generateCampaignLevel(lvl)
            assertTrue(
                "High level $lvl (colors=${spec.tubes.count { !it.isEmpty }}, cap=${spec.capacity}) must be solvable",
                PuzzleSolver.isSolvable(spec.tubes, maxVisited = 12000)
            )
        }
    }

    @Test
    fun reshuffleUnsortedBalls_preservesLockedCompletedAndBallCountsAndRemainsSolvable() {
        // Partial board with 1 completed tube, 1 locked empty tube, and mixed unsorted tubes
        val initial = listOf(
            TubeState(0, 4, List(4) { BallItem(it.toLong(), BallColor.RUBY) }), // completed
            TubeState(1, 4, listOf(BallItem(10, BallColor.GOLD), BallItem(11, BallColor.SAPPHIRE), BallItem(12, BallColor.GOLD), BallItem(13, BallColor.SAPPHIRE))),
            TubeState(2, 4, listOf(BallItem(14, BallColor.SAPPHIRE), BallItem(15, BallColor.GOLD), BallItem(16, BallColor.SAPPHIRE), BallItem(17, BallColor.GOLD))),
            TubeState(3, 4, emptyList()),
            TubeState(4, 4, emptyList(), isLocked = true)
        )

        val reshuffled = LevelGenerator.reshuffleUnsortedBalls(initial, seed = 99L)
        assertNotNull(reshuffled)
        val result = reshuffled!!
        assertTrue("Completed tube 0 must stay intact", result[0].isCompleted)
        assertTrue("Locked tube 4 must stay locked & empty", result[4].isLocked && result[4].isEmpty)

        val origCounts = initial.flatMap { it.balls }.groupingBy { it.color }.eachCount()
        val newCounts = result.flatMap { it.balls }.groupingBy { it.color }.eachCount()
        assertEquals(origCounts, newCounts)
        assertFalse(PuzzleRules.isLevelSolved(result))
        assertTrue(PuzzleSolver.isSolvable(result, maxVisited = 4000))

        // Reshuffling a fully solved board has no unsorted balls -> returns null
        val fullySolved = listOf(
            TubeState(0, 4, List(4) { BallItem(it.toLong(), BallColor.RUBY) }),
            TubeState(1, 4, emptyList())
        )
        assertNull(LevelGenerator.reshuffleUnsortedBalls(fullySolved))
    }

    @Test
    fun multiBallPour_movesContiguousMatchingTopBallsAndRespectsCapacityAndLocks() {
        val twoSapphiresOnRuby = TubeState(
            0, 4,
            listOf(
                BallItem(1, BallColor.RUBY),
                BallItem(2, BallColor.SAPPHIRE),
                BallItem(3, BallColor.SAPPHIRE)
            )
        )
        val threeSapphiresOneMystery = TubeState(
            1, 4,
            listOf(
                BallItem(4, BallColor.SAPPHIRE, isMystery = true),
                BallItem(5, BallColor.SAPPHIRE),
                BallItem(6, BallColor.SAPPHIRE)
            )
        )
        val emptyTarget = TubeState(2, 4, emptyList())
        val oneSlotLeftTarget = TubeState(
            3, 4,
            listOf(
                BallItem(7, BallColor.GOLD),
                BallItem(8, BallColor.SAPPHIRE),
                BallItem(9, BallColor.SAPPHIRE)
            )
        )

        // Two contiguous sapphires pour together into empty tube in bottom-to-top order
        val movedToEmpty = PuzzleRules.movableBalls(twoSapphiresOnRuby, emptyTarget)
        assertEquals(listOf(2L, 3L), movedToEmpty.map { it.id })

        // Destination with 1 free slot caps the pour to just the topmost matching ball
        val movedToOneSlot = PuzzleRules.movableBalls(twoSapphiresOnRuby, oneSlotLeftTarget)
        assertEquals(listOf(3L), movedToOneSlot.map { it.id })

        // Mystery or frozen balls underneath stop the contiguous run
        val runWithMysteryBottom = PuzzleRules.contiguousTopRun(threeSapphiresOneMystery)
        assertEquals(listOf(5L, 6L), runWithMysteryBottom.map { it.id })
    }

    @Test
    fun difficultyTiers_coverUpTo5000() {
        assertEquals(DifficultyTier.NOVICE, DifficultyTier.forLevel(1))
        assertEquals(DifficultyTier.NOVICE, DifficultyTier.forLevel(50))
        assertEquals(DifficultyTier.SKILLED_BEGINNER, DifficultyTier.forLevel(51))
        assertEquals(DifficultyTier.LEGENDARY_SORTER, DifficultyTier.forLevel(5000))
    }
}
