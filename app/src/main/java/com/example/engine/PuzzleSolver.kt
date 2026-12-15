package com.example.engine

import com.example.model.BallColor
import com.example.model.TubeState
import java.util.PriorityQueue

object PuzzleRules {
    fun canMove(from: TubeState, to: TubeState): Boolean {
        if (from.id == to.id) return false
        if (from.isLocked || to.isLocked) return false
        if (from.isCompleted) return false
        val ball = from.topBall ?: return false
        if (ball.isFrozen || ball.isMystery) return false
        if (to.isFull) return false
        val targetTop = to.topBall ?: return true
        if (targetTop.isMystery) return false
        return targetTop.color == ball.color
    }

    fun isLevelSolved(tubes: List<TubeState>): Boolean {
        val nonEmpty = tubes.filter { !it.isEmpty }
        if (nonEmpty.isEmpty()) return false
        return nonEmpty.all { it.isCompleted }
    }

    fun hasAnyValidMove(tubes: List<TubeState>): Boolean {
        for (i in tubes.indices) {
            for (j in tubes.indices) {
                if (i != j && canMove(tubes[i], tubes[j])) return true
            }
        }
        return false
    }
}

object PuzzleSolver {

    private data class SearchNode(
        val state: Array<IntArray>,
        val capacities: IntArray,
        val g: Int,
        val h: Int,
        val firstFrom: Int,
        val firstTo: Int
    ) : Comparable<SearchNode> {
        override fun compareTo(other: SearchNode): Int = (g + h).compareTo(other.g + other.h)
    }

    /**
     * Finds a guaranteed winning (or strong progress) hint move from the current board.
     * Returns Pair(fromIndex, toIndex) or null if no legal move exists.
     */
    fun findHintMove(tubes: List<TubeState>, maxVisited: Int = 3500): Pair<Int, Int>? {
        val legalMoves = mutableListOf<Pair<Int, Int>>()
        for (i in tubes.indices) {
            for (j in tubes.indices) {
                if (i != j && PuzzleRules.canMove(tubes[i], tubes[j])) {
                    legalMoves.add(i to j)
                }
            }
        }
        if (legalMoves.isEmpty()) return null

        // Skip redundant moves (moving entire monochrome stack to an empty tube)
        val nonTrivialMoves = legalMoves.filter { (fromIdx, toIdx) ->
            val from = tubes[fromIdx]
            val to = tubes[toIdx]
            val allSameInFrom = from.balls.all { it.color == from.balls.first().color }
            !(allSameInFrom && to.isEmpty)
        }.ifEmpty { legalMoves }

        // Try A* search ignoring mystery/frozen locks for speed on current visible unlocked tubes
        val unlockedIndices = tubes.indices.filter { !tubes[it].isLocked }
        if (unlockedIndices.size < 2) return nonTrivialMoves.firstOrNull()

        val colorToInt = BallColor.entries.withIndex().associate { it.value to it.index + 1 }
        val initial = Array(tubes.size) { idx ->
            val t = tubes[idx]
            if (t.isLocked) IntArray(0)
            else IntArray(t.balls.size) { bIdx -> colorToInt[t.balls[bIdx].color] ?: 0 }
        }
        val caps = IntArray(tubes.size) { idx -> if (tubes[idx].isLocked) 0 else tubes[idx].capacity }

        val pq = PriorityQueue<SearchNode>()
        val visited = HashSet<String>(maxVisited)
        val rootKey = canonicalKey(initial)
        visited.add(rootKey)

        for ((f, t) in nonTrivialMoves) {
            if (tubes[f].balls.any { it.isFrozen } && tubes[f].topBall?.isFrozen == true) continue
            val next = applyRawMove(initial, f, t)
            if (isRawSolved(next, caps)) return f to t
            val key = canonicalKey(next)
            if (visited.add(key)) {
                pq.add(SearchNode(next, caps, 1, heuristic(next, caps), f, t))
            }
        }

        var expanded = 0
        var bestProgressNode: SearchNode? = null

        while (pq.isNotEmpty() && expanded < maxVisited) {
            val cur = pq.poll() ?: break
            expanded++
            if (bestProgressNode == null || cur.h < bestProgressNode.h) {
                bestProgressNode = cur
            }
            if (isRawSolved(cur.state, caps)) {
                return cur.firstFrom to cur.firstTo
            }

            for (i in cur.state.indices) {
                val src = cur.state[i]
                if (src.isEmpty()) continue
                if (caps[i] == 0) continue
                val topColor = src.last()
                val srcMonochrome = src.all { it == topColor }
                if (src.size == caps[i] && srcMonochrome) continue // Don't break a solved tube

                var usedEmptyTarget = false
                for (j in cur.state.indices) {
                    if (i == j || caps[j] == 0) continue
                    val dst = cur.state[j]
                    if (dst.size >= caps[j]) continue
                    if (dst.isEmpty()) {
                        if (srcMonochrome || usedEmptyTarget) continue
                        usedEmptyTarget = true
                    } else if (dst.last() != topColor) {
                        continue
                    }

                    val next = applyRawMove(cur.state, i, j)
                    if (isRawSolved(next, caps)) {
                        return cur.firstFrom to cur.firstTo
                    }
                    val key = canonicalKey(next)
                    if (visited.add(key)) {
                        pq.add(SearchNode(next, caps, cur.g + 1, heuristic(next, caps), cur.firstFrom, cur.firstTo))
                    }
                }
            }
        }

        if (bestProgressNode != null) {
            return bestProgressNode.firstFrom to bestProgressNode.firstTo
        }
        return scoreBestImmediateMove(tubes, nonTrivialMoves)
    }

    fun isSolvable(tubes: List<TubeState>, maxVisited: Int = 3000): Boolean {
        if (PuzzleRules.isLevelSolved(tubes)) return true
        val colorToInt = BallColor.entries.withIndex().associate { it.value to it.index + 1 }
        val initial = Array(tubes.size) { idx ->
            val t = tubes[idx]
            if (t.isLocked) IntArray(0)
            else IntArray(t.balls.size) { bIdx -> colorToInt[t.balls[bIdx].color] ?: 0 }
        }
        val caps = IntArray(tubes.size) { idx -> if (tubes[idx].isLocked) 0 else tubes[idx].capacity }
        val pq = PriorityQueue<SearchNode>()
        val visited = HashSet<String>(maxVisited)
        visited.add(canonicalKey(initial))
        pq.add(SearchNode(initial, caps, 0, heuristic(initial, caps), -1, -1))

        var expanded = 0
        while (pq.isNotEmpty() && expanded < maxVisited) {
            val cur = pq.poll() ?: break
            if (isRawSolved(cur.state, caps)) return true
            expanded++
            for (i in cur.state.indices) {
                val src = cur.state[i]
                if (src.isEmpty() || caps[i] == 0) continue
                val topColor = src.last()
                val srcMonochrome = src.all { it == topColor }
                if (src.size == caps[i] && srcMonochrome) continue

                var usedEmptyTarget = false
                for (j in cur.state.indices) {
                    if (i == j || caps[j] == 0) continue
                    val dst = cur.state[j]
                    if (dst.size >= caps[j]) continue
                    if (dst.isEmpty()) {
                        if (srcMonochrome || usedEmptyTarget) continue
                        usedEmptyTarget = true
                    } else if (dst.last() != topColor) {
                        continue
                    }

                    val next = applyRawMove(cur.state, i, j)
                    if (isRawSolved(next, caps)) return true
                    val key = canonicalKey(next)
                    if (visited.add(key)) {
                        pq.add(SearchNode(next, caps, cur.g + 1, heuristic(next, caps), i, j))
                    }
                }
            }
        }
        return false
    }

    private fun scoreBestImmediateMove(tubes: List<TubeState>, moves: List<Pair<Int, Int>>): Pair<Int, Int>? {
        return moves.maxByOrNull { (fromIdx, toIdx) ->
            val from = tubes[fromIdx]
            val to = tubes[toIdx]
            var score = 0
            if (!to.isEmpty) score += 20
            val sameRun = to.balls.takeLastWhile { it.color == from.topBall?.color }.size
            score += sameRun * 15
            if (from.balls.size >= 2 && from.balls[from.balls.size - 2].color != from.topBall?.color) score += 10
            if (to.isEmpty && from.balls.all { it.color == from.balls.first().color }) score -= 100
            score
        }
    }

    private fun applyRawMove(state: Array<IntArray>, from: Int, to: Int): Array<IntArray> {
        val copy = Array(state.size) { idx -> state[idx] }
        val src = state[from]
        val dst = state[to]
        val ball = src.last()
        copy[from] = src.copyOf(src.size - 1)
        val newDst = IntArray(dst.size + 1)
        System.arraycopy(dst, 0, newDst, 0, dst.size)
        newDst[dst.size] = ball
        copy[to] = newDst
        return copy
    }

    private fun isRawSolved(state: Array<IntArray>, caps: IntArray): Boolean {
        for (i in state.indices) {
            val t = state[i]
            if (t.isEmpty()) continue
            if (t.size != caps[i]) return false
            val first = t[0]
            for (k in 1 until t.size) {
                if (t[k] != first) return false
            }
        }
        return true
    }

    private fun heuristic(state: Array<IntArray>, caps: IntArray): Int {
        var score = 0
        for (i in state.indices) {
            val t = state[i]
            if (t.isEmpty()) continue
            var transitions = 0
            for (k in 1 until t.size) {
                if (t[k] != t[k - 1]) transitions++
            }
            score += transitions * 3
            if (transitions == 0 && t.size < caps[i]) {
                score += 1
            }
        }
        return score
    }

    private fun canonicalKey(state: Array<IntArray>): String {
        val parts = Array(state.size) { i ->
            state[i].joinToString(",")
        }
        parts.sort()
        return parts.joinToString("|")
    }
}
