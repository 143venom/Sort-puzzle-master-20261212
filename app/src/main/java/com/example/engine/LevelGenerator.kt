package com.example.engine

import com.example.model.BallColor
import com.example.model.BallItem
import com.example.model.DifficultyTier
import com.example.model.GameMode
import com.example.model.LevelSpec
import com.example.model.TubeState
import kotlin.random.Random

object LevelGenerator {

    fun generateCampaignLevel(levelNumber: Int): LevelSpec {
        val lvl = levelNumber.coerceAtLeast(1)
        val tier = DifficultyTier.forLevel(lvl)
        val seed = lvl * 7919L + 104729L
        val rng = Random(seed)

        val isBoss = lvl >= 25 && lvl % 25 == 0
        val colorCount = when {
            lvl <= 4 -> 3
            lvl <= 12 -> 4
            lvl <= 30 -> 5
            lvl <= 75 -> 6
            lvl <= 150 -> 7
            lvl <= 350 -> 8
            lvl <= 800 -> 9
            lvl <= 1500 -> 10
            lvl <= 3000 -> 11
            else -> 12
        }.coerceAtMost(BallColor.entries.size)

        val capacity = when {
            lvl >= 650 && lvl % 9 == 0 -> 5
            else -> 4
        }

        val hasLockedTube = lvl >= 151 && (lvl % 6 == 0 || isBoss)
        val hasMysteryBalls = lvl >= 51 && (lvl % 4 == 0 || isBoss)
        val hasFrozenBalls = lvl >= 601 && (lvl % 7 == 0 || isBoss)
        val hasBonusTube = lvl >= 1050 && (lvl % 8 == 0)

        // 1 empty tube for earliest intro levels (1-2), 2 empty tubes for all deeper levels
        // so every generated level is guaranteed deeply mixed AND comfortably solvable.
        val emptyUnlocked = if (lvl <= 2) 1 else 2
        val lockedEmptyCount = if (hasLockedTube) 1 else 0

        val palette = BallColor.entries.shuffled(rng).take(colorCount)
        val generatedTubes = buildSolvableTubes(
            colors = palette,
            capacity = capacity,
            emptyUnlockedCount = emptyUnlocked,
            lockedEmptyCount = lockedEmptyCount,
            rng = rng,
            scrambleFactor = (colorCount * capacity * 4).coerceIn(18, 95)
        )

        var nextBallId = lvl * 1000L + 1L
        val decoratedTubes = generatedTubes.mapIndexed { tubeIdx, colors ->
            val isLocked = tubeIdx >= colorCount + emptyUnlocked
            val items = colors.mapIndexed { slotIdx, color ->
                val isMystery = hasMysteryBalls && slotIdx < colors.size - 1 && (slotIdx == 0 || rng.nextFloat() < 0.35f)
                val isFrozen = !isMystery && hasFrozenBalls && colors.size >= 3 && slotIdx == 0 && tubeIdx % 3 == 0
                BallItem(
                    id = nextBallId++,
                    color = color,
                    isMystery = isMystery,
                    isFrozen = isFrozen
                )
            }
            TubeState(
                id = tubeIdx,
                capacity = capacity,
                balls = items,
                isLocked = isLocked
            )
        }

        val parMoves = (colorCount * (capacity + 2) + (lvl % 5)).coerceAtLeast(colorCount * 3)
        val hasMoveLimit = lvl >= 301 && (lvl % 5 == 0 || isBoss)
        val moveLimit = if (hasMoveLimit) (parMoves * 1.60f).toInt().coerceAtLeast(parMoves + 16) else null

        val tags = buildList {
            if (isBoss) add("Boss Puzzle")
            if (hasMysteryBalls) add("Mystery Balls")
            if (hasLockedTube) add("Locked Tube")
            if (hasMoveLimit) add("Move Limit")
            if (hasFrozenBalls) add("Frozen Balls")
            if (hasBonusTube) add("Bonus Tube")
        }

        val title = if (isBoss) "Boss Stage $lvl" else tier.title

        return LevelSpec(
            levelNumber = lvl,
            mode = if (isBoss) GameMode.BOSS_CHALLENGE else GameMode.CAMPAIGN,
            tier = tier,
            tubes = decoratedTubes,
            capacity = capacity,
            moveLimit = moveLimit,
            isBoss = isBoss,
            hasColorMixer = false,
            bonusTubeOnCompleteCount = if (hasBonusTube) 2 else null,
            parMoves = parMoves,
            title = title,
            mechanicsTags = tags
        )
    }

    fun generateDailyChallenge(dateKey: String): LevelSpec {
        val hash = dateKey.hashCode().toLong()
        val rng = Random(hash * 31337L + 991L)
        val colorCount = 7
        val capacity = 4
        val palette = BallColor.entries.shuffled(rng).take(colorCount)
        val raw = buildSolvableTubes(palette, capacity, emptyUnlockedCount = 2, lockedEmptyCount = 0, rng = rng, scrambleFactor = 56)
        var ballId = 9_000_000L
        val tubes = raw.mapIndexed { idx, colors ->
            TubeState(
                id = idx,
                capacity = capacity,
                balls = colors.mapIndexed { sIdx, c ->
                    BallItem(
                        id = ballId++,
                        color = c,
                        isMystery = sIdx < colors.size - 1 && sIdx == 0 && idx % 2 == 0
                    )
                }
            )
        }
        return LevelSpec(
            levelNumber = 1,
            mode = GameMode.DAILY_CHALLENGE,
            tier = DifficultyTier.PUZZLE_ENTHUSIAST,
            tubes = tubes,
            capacity = capacity,
            moveLimit = 52,
            parMoves = 34,
            title = "Daily Cosmic Trial",
            mechanicsTags = listOf("Daily Puzzle", "Mystery Balls", "Move Limit")
        )
    }

    fun generateWeeklyEvent(weekKey: String): LevelSpec {
        val rng = Random(weekKey.hashCode().toLong() * 19937L + 777L)
        val colorCount = 8
        val capacity = 4
        val palette = BallColor.entries.shuffled(rng).take(colorCount)
        val raw = buildSolvableTubes(palette, capacity, emptyUnlockedCount = 2, lockedEmptyCount = 1, rng = rng, scrambleFactor = 68)
        var ballId = 9_500_000L
        val tubes = raw.mapIndexed { idx, colors ->
            val locked = idx == raw.lastIndex
            TubeState(
                id = idx,
                capacity = capacity,
                balls = colors.mapIndexed { sIdx, c ->
                    val isMystery = sIdx < colors.size - 1 && sIdx < 2 && idx % 3 == 1
                    val isFrozen = !isMystery && colors.size >= 3 && sIdx == 0 && idx % 4 == 0
                    BallItem(
                        id = ballId++,
                        color = c,
                        isMystery = isMystery,
                        isFrozen = isFrozen
                    )
                },
                isLocked = locked
            )
        }
        return LevelSpec(
            levelNumber = 1,
            mode = GameMode.WEEKLY_EVENT,
            tier = DifficultyTier.SORTING_WIZARD,
            tubes = tubes,
            capacity = capacity,
            isBoss = true,
            bonusTubeOnCompleteCount = 2,
            parMoves = 42,
            title = "Weekend Nebula Blitz",
            mechanicsTags = listOf("Weekly Event", "Locked Tube", "Frozen Balls")
        )
    }

    fun generateBossChallenge(bossTierIndex: Int): LevelSpec {
        val mappedLevel = CatalogData.bossChallenges
            .firstOrNull { it.index == bossTierIndex }?.mappedCampaignLevel
            ?: ((bossTierIndex.coerceAtLeast(1)) * 25)
        return generateCampaignLevel(mappedLevel).copy(
            mode = GameMode.BOSS_CHALLENGE,
            isBoss = true,
            title = "Boss Arena #$bossTierIndex"
        )
    }

    /**
     * Generates a reshuffled, solver-verified configuration from remaining unsorted balls.
     */
    fun reshuffleUnsortedBalls(tubes: List<TubeState>, seed: Long = System.currentTimeMillis()): List<TubeState>? {
        val rng = Random(seed)
        val lockedIndices = tubes.indices.filter { tubes[it].isLocked }.toSet()
        val solvedIndices = tubes.indices.filter { tubes[it].isCompleted }.toSet()
        val activeIndices = tubes.indices.filter { it !in lockedIndices && it !in solvedIndices }
        if (activeIndices.size < 2) return null

        val pool = activeIndices.flatMap { tubes[it].balls.map { b -> b.copy(isMystery = false, isFrozen = false) } }
            .toMutableList()
        if (pool.isEmpty()) return null

        // Attempt 1: Fast random redistribution verified by A* solver
        repeat(24) {
            val shuffledPool = pool.shuffled(rng)
            val candidate = tubes.toMutableList()
            val buckets = activeIndices.associateWith { mutableListOf<BallItem>() }
            var slotIdx = 0
            val fillSpan = (activeIndices.size - 1).coerceAtLeast(1)

            for (ball in shuffledPool) {
                var attempts = 0
                while (attempts < activeIndices.size) {
                    val targetTubeIdx = activeIndices[(slotIdx + attempts) % fillSpan]
                    val list = buckets[targetTubeIdx]!!
                    if (list.size < candidate[targetTubeIdx].capacity) {
                        list.add(ball)
                        slotIdx++
                        break
                    }
                    attempts++
                }
                if (attempts >= activeIndices.size) {
                    val fallback = activeIndices.first { buckets[it]!!.size < candidate[it].capacity }
                    buckets[fallback]!!.add(ball)
                }
            }

            activeIndices.forEach { idx ->
                candidate[idx] = candidate[idx].copy(balls = buckets[idx]!!)
            }

            if (!PuzzleRules.isLevelSolved(candidate) &&
                PuzzleRules.hasAnyValidMove(candidate) &&
                PuzzleSolver.isSolvable(candidate, maxVisited = 2000)
            ) {
                return candidate
            }
        }

        // Attempt 2: Guaranteed-solvable grouped reverse-scramble fallback across activeIndices
        val groupedByColor = pool.groupBy { it.color }.values.toList()
        val candidate = tubes.toMutableList()
        val buckets = activeIndices.associateWith { mutableListOf<BallItem>() }
        var idxCursor = 0
        for (colorGroup in groupedByColor) {
            var remaining = colorGroup
            while (remaining.isNotEmpty() && idxCursor < activeIndices.size) {
                val targetTubeIdx = activeIndices[idxCursor++]
                val cap = candidate[targetTubeIdx].capacity
                buckets[targetTubeIdx]!!.addAll(remaining.take(cap))
                remaining = remaining.drop(cap)
            }
            while (remaining.isNotEmpty()) {
                val openIdx = activeIndices.firstOrNull { buckets[it]!!.size < candidate[it].capacity } ?: break
                val space = candidate[openIdx].capacity - buckets[openIdx]!!.size
                buckets[openIdx]!!.addAll(remaining.take(space))
                remaining = remaining.drop(space)
            }
        }

        if (buckets.values.sumOf { it.size } != pool.size) return null

        val activeBuckets = activeIndices.map { buckets[it]!! }
        val activeCaps = activeIndices.map { candidate[it].capacity }
        reverseScrambleBuckets(activeBuckets, activeCaps, scrambleFactor = (pool.size * 2).coerceAtLeast(12), rng = rng)

        activeIndices.forEachIndexed { localIdx, tubeIdx ->
            candidate[tubeIdx] = candidate[tubeIdx].copy(balls = activeBuckets[localIdx])
        }

        if (PuzzleRules.isLevelSolved(candidate) && activeBuckets.size >= 2) {
            val emptyLocal = activeBuckets.indexOfFirst { it.isEmpty() }
            if (emptyLocal != -1) {
                val srcLocal = activeBuckets.indices.firstOrNull { it != emptyLocal && activeBuckets[it].isNotEmpty() }
                if (srcLocal != null) {
                    activeBuckets[emptyLocal].add(activeBuckets[srcLocal].removeAt(activeBuckets[srcLocal].lastIndex))
                    activeIndices.forEachIndexed { localIdx, tubeIdx ->
                        candidate[tubeIdx] = candidate[tubeIdx].copy(balls = activeBuckets[localIdx])
                    }
                }
            }
        }

        return if (!PuzzleRules.isLevelSolved(candidate) && PuzzleRules.hasAnyValidMove(candidate)) {
            candidate
        } else {
            null
        }
    }

    /**
     * Builds a guaranteed solvable initial ball arrangement by:
     * 1. Trying fast well-mixed distributions validated by PuzzleSolver (with zero initially solved tubes),
     * 2. Falling back deterministically to reversible reverse-moves from a solved state.
     */
    private fun buildSolvableTubes(
        colors: List<BallColor>,
        capacity: Int,
        emptyUnlockedCount: Int,
        lockedEmptyCount: Int,
        rng: Random,
        scrambleFactor: Int
    ): List<List<BallColor>> {
        val totalUnlocked = colors.size + emptyUnlockedCount
        val totalTubes = totalUnlocked + lockedEmptyCount

        // Attempt 1: Clean mixed distribution verified by A* solver
        if (emptyUnlockedCount >= 2 || colors.size <= 4) {
            repeat(20) {
                val allBalls = colors.flatMap { c -> List(capacity) { c } }.shuffled(rng)
                val tubes = MutableList(totalTubes) { mutableListOf<BallColor>() }
                var idx = 0
                for (t in 0 until colors.size) {
                    for (s in 0 until capacity) {
                        tubes[t].add(allBalls[idx++])
                    }
                }
                val hasPreSolved = (0 until colors.size).any { t -> tubes[t].distinct().size == 1 }
                if (!hasPreSolved) {
                    val tubeStates = tubes.mapIndexed { i, list ->
                        TubeState(
                            id = i,
                            capacity = capacity,
                            balls = list.mapIndexed { bIdx, c -> BallItem((i * 100 + bIdx).toLong(), c) },
                            isLocked = i >= totalUnlocked
                        )
                    }
                    if (PuzzleRules.hasAnyValidMove(tubeStates) && PuzzleSolver.isSolvable(tubeStates, maxVisited = 2200)) {
                        return tubes
                    }
                }
            }
        }

        // Attempt 2 (Mathematical 100% Solvable Fallback): Reversible reverse-moves from solved state
        val tubes = MutableList(totalTubes) { idx ->
            if (idx < colors.size) MutableList(capacity) { colors[idx] } else mutableListOf()
        }

        val unlockedCaps = List(totalUnlocked) { capacity }
        reverseScrambleBuckets(tubes.subList(0, totalUnlocked), unlockedCaps, scrambleFactor, rng)

        // Guarantee board is never trivially already solved
        val allSameOrEmpty = (0 until totalUnlocked).all { t ->
            tubes[t].isEmpty() || (tubes[t].size == capacity && tubes[t].distinct().size == 1)
        }
        if (allSameOrEmpty && totalUnlocked >= 2) {
            val emptyIdx = (0 until totalUnlocked).firstOrNull { tubes[it].isEmpty() }
            if (emptyIdx != null) {
                val src0 = (0 until totalUnlocked).first { tubes[it].isNotEmpty() }
                tubes[emptyIdx].add(tubes[src0].removeAt(tubes[src0].lastIndex))
                val src1 = (0 until totalUnlocked).firstOrNull { it != src0 && it != emptyIdx && tubes[it].isNotEmpty() }
                if (src1 != null) {
                    tubes[emptyIdx].add(tubes[src1].removeAt(tubes[src1].lastIndex))
                }
            }
        }
        return tubes
    }

    private fun <T> reverseScrambleBuckets(
        buckets: List<MutableList<T>>,
        capacities: List<Int>,
        scrambleFactor: Int,
        rng: Random
    ) {
        var lastFrom = -1
        var lastTo = -1
        repeat(scrambleFactor) {
            // In reverse, popping top of X and pushing to Y is invertible in forward play
            // whenever (X.size == 1 || X[top-1] == X[top]) and Y.size < capacity.
            val validSources = buckets.indices.filter { x ->
                val list = buckets[x]
                list.isNotEmpty() && (list.size == 1 || list[list.size - 1] == list[list.size - 2])
            }
            if (validSources.isEmpty()) return@repeat

            val candidates = mutableListOf<Pair<Int, Int>>()
            for (src in validSources) {
                for (dst in buckets.indices) {
                    if (src == dst || buckets[dst].size >= capacities[dst]) continue
                    if (src == lastTo && dst == lastFrom) continue
                    candidates.add(src to dst)
                }
            }
            if (candidates.isEmpty()) return@repeat

            val preferred = candidates.filter { (s, d) ->
                buckets[d].isEmpty() || buckets[d].last() != buckets[s].last()
            }.ifEmpty { candidates }

            val (src, dst) = preferred[rng.nextInt(preferred.size)]
            val moved = buckets[src].removeAt(buckets[src].lastIndex)
            buckets[dst].add(moved)
            lastFrom = src
            lastTo = dst
        }
    }
}
