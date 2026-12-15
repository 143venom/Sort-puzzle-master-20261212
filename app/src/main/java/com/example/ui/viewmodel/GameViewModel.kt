package com.example.ui.viewmodel

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.data.ProgressRepository
import com.example.engine.CatalogData
import com.example.engine.LevelGenerator
import com.example.engine.PuzzleRules
import com.example.engine.PuzzleSolver
import com.example.model.AvatarOption
import com.example.model.BallItem
import com.example.model.BallSkin
import com.example.model.BoosterType
import com.example.model.FrameOption
import com.example.model.GameMode
import com.example.model.GameMove
import com.example.model.GameSettings
import com.example.model.LevelSpec
import com.example.model.ParticleSkin
import com.example.model.PlayerProgress
import com.example.model.RankTitle
import com.example.model.ThemePack
import com.example.model.TubeSkin
import com.example.model.TubeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SessionStatus {
    PLAYING,
    PAUSED,
    VICTORY,
    DEFEAT
}

data class BallFlightState(
    val id: Long,
    val ball: BallItem,
    val fromIndex: Int,
    val toIndex: Int
)

data class VictorySummary(
    val levelNumber: Int,
    val mode: GameMode,
    val moves: Int,
    val bestMoves: Int,
    val elapsedSeconds: Int,
    val starsEarned: Int,
    val coinsEarned: Int,
    val gemsEarned: Int,
    val xpEarned: Int,
    val rankedUpTo: RankTitle?,
    val newlyUnlockedAchievements: List<String>,
    val doubleBonusClaimed: Boolean = false
)

data class GameplayUiState(
    val levelSpec: LevelSpec = LevelGenerator.generateCampaignLevel(1),
    val tubes: List<TubeState> = emptyList(),
    val selectedTubeIndex: Int? = null,
    val moveHistory: List<GameMove> = emptyList(),
    val movesCount: Int = 0,
    val elapsedSeconds: Int = 0,
    val chainStreak: Int = 0,
    val usedUndoInLevel: Boolean = false,
    val doubleRewardActive: Boolean = false,
    val extraTubesUsed: Int = 0,
    val bonusTubeGranted: Boolean = false,
    val hintPair: Pair<Int, Int>? = null,
    val invalidShakeTubeIndex: Int? = null,
    val invalidShakeTick: Int = 0,
    val flyingBall: BallFlightState? = null,
    val lastCompletedTubeIndex: Int? = null,
    val completedTubeBurstTick: Int = 0,
    val dropBurstTubeIndex: Int? = null,
    val dropBurstTick: Int = 0,
    val status: SessionStatus = SessionStatus.PLAYING,
    val victorySummary: VictorySummary? = null,
    val toastMessage: String? = null,
    val boosterConfirmPrompt: BoosterType? = null
)

class GameViewModel(
    private val context: Context,
    private val repository: ProgressRepository,
    val soundEngine: SoundEngine
) : ViewModel() {

    val progress: StateFlow<PlayerProgress> = repository.progressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProgress())

    private val _gameplay = MutableStateFlow(GameplayUiState())
    val gameplay: StateFlow<GameplayUiState> = _gameplay.asStateFlow()

    private val _uiBanner = MutableStateFlow<String?>(null)
    val uiBanner: StateFlow<String?> = _uiBanner.asStateFlow()

    private var timerJob: Job? = null
    private var flightJob: Job? = null
    private var flightCounter = 1L

    init {
        soundEngine.initAsync()
        viewModelScope.launch {
            progress.collect { p ->
                soundEngine.updateSettings(p.settings)
            }
        }
        startCampaignLevel(1, trackPlay = false)
    }

    fun startCurrentCampaignLevel() {
        startCampaignLevel(progress.value.currentLevel)
    }

    fun startCampaignLevel(levelNumber: Int, trackPlay: Boolean = true) {
        val spec = LevelGenerator.generateCampaignLevel(levelNumber)
        beginSession(spec, trackPlay)
    }

    fun startDailyChallenge() {
        val spec = LevelGenerator.generateDailyChallenge(todayDateKey())
        beginSession(spec, trackPlay = true)
    }

    fun startWeeklyEvent() {
        val spec = LevelGenerator.generateWeeklyEvent(weekKey())
        beginSession(spec, trackPlay = true)
    }

    fun startBossChallenge(bossIndex: Int) {
        val spec = LevelGenerator.generateBossChallenge(bossIndex)
        beginSession(spec, trackPlay = true)
    }

    private fun beginSession(spec: LevelSpec, trackPlay: Boolean) {
        flightJob?.cancel()
        flightJob = null
        _gameplay.value = GameplayUiState(
            levelSpec = spec,
            tubes = spec.tubes,
            status = SessionStatus.PLAYING
        )
        startTimer()
        if (trackPlay) {
            updateProgress { p ->
                p.copy(stats = p.stats.copy(gamesPlayed = p.stats.gamesPlayed + 1))
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _gameplay.value
                if (state.status == SessionStatus.PLAYING) {
                    _gameplay.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    fun pauseGame() {
        soundEngine.play(SoundEffect.CLICK)
        _gameplay.update { it.copy(status = SessionStatus.PAUSED) }
    }

    fun resumeGame() {
        soundEngine.play(SoundEffect.CLICK)
        _gameplay.update { it.copy(status = SessionStatus.PLAYING) }
    }

    fun restartLevel() {
        soundEngine.play(SoundEffect.CLICK)
        val spec = _gameplay.value.levelSpec
        beginSession(spec, trackPlay = true)
    }

    fun onTubeTapped(index: Int) {
        val state = _gameplay.value
        if (state.status != SessionStatus.PLAYING || state.flyingBall != null) return
        val tappedTube = state.tubes.getOrNull(index) ?: return

        // Handle tapping a locked tube directly with a key
        if (tappedTube.isLocked) {
            val currentKeys = progress.value.keys
            if (currentKeys > 0) {
                unlockTube(index, consumeKey = true)
            } else {
                triggerInvalidTube(index, "Locked! Complete a tube or use an Unlock Key.")
            }
            return
        }

        val selected = state.selectedTubeIndex
        if (selected == null) {
            if (tappedTube.isEmpty) {
                triggerInvalidTube(index, null)
                return
            }
            if (tappedTube.isCompleted) {
                triggerInvalidTube(index, "Tube already completed!")
                return
            }
            val top = tappedTube.topBall ?: return
            if (top.isFrozen) {
                triggerInvalidTube(index, "Ball is frozen! Complete a tube or make moves to thaw.")
                return
            }
            if (top.isMystery) {
                // Reveal mystery top ball on tap
                revealTubeTopMystery(index)
                return
            }
            soundEngine.play(SoundEffect.BALL_SELECT)
            vibrateLight()
            _gameplay.update { it.copy(selectedTubeIndex = index, hintPair = null) }
        } else if (selected == index) {
            soundEngine.play(SoundEffect.CLICK)
            _gameplay.update { it.copy(selectedTubeIndex = null) }
        } else {
            val fromTube = state.tubes[selected]
            if (PuzzleRules.canMove(fromTube, tappedTube)) {
                executeMove(selected, index)
            } else {
                // If user taps another valid non-empty source tube when target is incompatible and non-empty?
                // Keep puzzle rules crisp: show invalid move shake & clear selection.
                triggerInvalidTube(index, if (tappedTube.isFull) "Tube is full!" else "Colors must match!")
                _gameplay.update { it.copy(selectedTubeIndex = null) }
            }
        }
    }

    private fun revealTubeTopMystery(tubeIndex: Int) {
        val state = _gameplay.value
        val tube = state.tubes[tubeIndex]
        val top = tube.topBall ?: return
        if (!top.isMystery) return
        val updatedBalls = tube.balls.dropLast(1) + top.copy(isMystery = false)
        val updatedTubes = state.tubes.toMutableList().apply {
            this[tubeIndex] = tube.copy(balls = updatedBalls)
        }
        soundEngine.play(SoundEffect.MYSTERY_REVEAL)
        _gameplay.update { it.copy(tubes = updatedTubes, selectedTubeIndex = tubeIndex) }
        updateProgress { p -> p.copy(stats = p.stats.copy(mysteryRevealed = p.stats.mysteryRevealed + 1)) }
    }

    private fun executeMove(fromIndex: Int, toIndex: Int) {
        val state = _gameplay.value
        val fromTube = state.tubes[fromIndex]
        val toTube = state.tubes[toIndex]
        val movingBall = fromTube.topBall ?: return

        soundEngine.play(SoundEffect.BALL_MOVE)
        val flightId = flightCounter++
        _gameplay.update {
            it.copy(
                selectedTubeIndex = null,
                hintPair = null,
                flyingBall = BallFlightState(flightId, movingBall, fromIndex, toIndex)
            )
        }

        flightJob?.cancel()
        flightJob = viewModelScope.launch {
            val animDelay = if (progress.value.settings.reducedMotion) 40L else 210L
            delay(animDelay)
            finalizeMove(flightId, fromIndex, toIndex, movingBall)
        }
    }

    private fun finalizeMove(flightId: Long, fromIndex: Int, toIndex: Int, movingBall: BallItem) {
        val state = _gameplay.value
        if (state.flyingBall?.id != flightId) return
        if (state.status == SessionStatus.VICTORY || state.status == SessionStatus.DEFEAT) return
        val tubes = state.tubes.toMutableList()
        val fromTube = tubes.getOrNull(fromIndex) ?: return
        val toTube = tubes.getOrNull(toIndex) ?: return

        val remainingFrom = fromTube.balls.dropLast(1).toMutableList()
        var revealedId: Long? = null
        if (remainingFrom.isNotEmpty() && remainingFrom.last().isMystery) {
            val topHidden = remainingFrom.last()
            remainingFrom[remainingFrom.lastIndex] = topHidden.copy(isMystery = false)
            revealedId = topHidden.id
        }

        val updatedFrom = fromTube.copy(balls = remainingFrom)
        val updatedTo = toTube.copy(balls = toTube.balls + movingBall)
        tubes[fromIndex] = updatedFrom
        tubes[toIndex] = updatedTo

        val justCompletedTube = updatedTo.isCompleted && !toTube.isCompleted
        var unlockedTubeIdx: Int? = null
        val thawedIds = mutableListOf<Long>()
        val nextMoveCount = state.movesCount + 1

        // Unlock a locked tube if a tube was completed!
        if (justCompletedTube) {
            val lockedIdx = tubes.indexOfFirst { it.isLocked }
            if (lockedIdx != -1) {
                tubes[lockedIdx] = tubes[lockedIdx].copy(isLocked = false)
                unlockedTubeIdx = lockedIdx
            }
        }

        // Thaw frozen balls after completing a tube or every 4 moves
        if (justCompletedTube || nextMoveCount % 4 == 0) {
            for (i in tubes.indices) {
                val t = tubes[i]
                if (t.balls.any { it.isFrozen }) {
                    val newBalls = t.balls.map { b ->
                        if (b.isFrozen) {
                            thawedIds.add(b.id)
                            b.copy(isFrozen = false)
                        } else b
                    }
                    tubes[i] = t.copy(balls = newBalls)
                }
            }
        }

        // Check bonus tube mechanic
        var addedBonus = false
        val bonusTarget = state.levelSpec.bonusTubeOnCompleteCount
        val completedCount = tubes.count { it.isCompleted }
        if (!state.bonusTubeGranted && bonusTarget != null && completedCount >= bonusTarget) {
            tubes.add(
                TubeState(
                    id = tubes.size,
                    capacity = state.levelSpec.capacity,
                    balls = emptyList(),
                    isBonusTube = true
                )
            )
            addedBonus = true
        }

        // Chain streak calculation
        val nextChain = if (!toTube.isEmpty) state.chainStreak + 1 else state.chainStreak

        // Play audio feedback
        soundEngine.play(SoundEffect.BALL_DROP)
        if (revealedId != null) soundEngine.play(SoundEffect.MYSTERY_REVEAL)
        if (unlockedTubeIdx != null) soundEngine.play(SoundEffect.UNLOCK)
        if (justCompletedTube) {
            soundEngine.play(SoundEffect.TUBE_COMPLETE)
            vibrateMedium()
        } else {
            vibrateLight()
        }

        val moveRecord = GameMove(
            fromIndex = fromIndex,
            toIndex = toIndex,
            movedBall = movingBall,
            revealedBallId = revealedId,
            unlockedTubeIndex = unlockedTubeIdx,
            thawedBallIds = thawedIds,
            addedBonusTube = addedBonus
        )

        val solved = PuzzleRules.isLevelSolved(tubes)
        val moveLimit = state.levelSpec.moveLimit
        val outOfMoves = !solved && moveLimit != null && nextMoveCount >= moveLimit
        val deadlocked = !solved && !outOfMoves && !PuzzleRules.hasAnyValidMove(tubes)

        val toast = when {
            addedBonus -> "Bonus Empty Tube Unlocked!"
            unlockedTubeIdx != null -> "Locked Tube Unlocked!"
            thawedIds.isNotEmpty() -> "Frozen Balls Thawed!"
            deadlocked -> "No moves left — try Undo, Shuffle, or +Tube!"
            nextChain >= 4 && !solved -> "Chain x$nextChain!"
            else -> null
        }

        _gameplay.update {
            it.copy(
                tubes = tubes,
                moveHistory = it.moveHistory + moveRecord,
                movesCount = nextMoveCount,
                chainStreak = nextChain,
                bonusTubeGranted = it.bonusTubeGranted || addedBonus,
                flyingBall = null,
                dropBurstTubeIndex = toIndex,
                dropBurstTick = it.dropBurstTick + 1,
                lastCompletedTubeIndex = if (justCompletedTube) toIndex else it.lastCompletedTubeIndex,
                completedTubeBurstTick = if (justCompletedTube) it.completedTubeBurstTick + 1 else it.completedTubeBurstTick,
                toastMessage = toast,
                status = when {
                    solved -> SessionStatus.VICTORY
                    outOfMoves -> SessionStatus.DEFEAT
                    state.status == SessionStatus.PAUSED -> SessionStatus.PAUSED
                    else -> SessionStatus.PLAYING
                }
            )
        }

        updateProgress { p ->
            p.copy(
                stats = p.stats.copy(
                    totalMoves = p.stats.totalMoves + 1,
                    tubesCompleted = p.stats.tubesCompleted + if (justCompletedTube) 1 else 0,
                    mysteryRevealed = p.stats.mysteryRevealed + if (revealedId != null) 1 else 0
                )
            )
        }

        if (solved) {
            handleLevelVictory()
        } else if (outOfMoves) {
            soundEngine.play(SoundEffect.INVALID_MOVE)
        }
    }

    private fun handleLevelVictory() {
        val state = _gameplay.value
        val spec = state.levelSpec
        val moves = state.movesCount.coerceAtLeast(1)
        val par = spec.parMoves
        val stars = when {
            moves <= par + 3 -> 3
            moves <= par + 10 -> 2
            else -> 1
        }
        val mult = if (state.doubleRewardActive) 2 else 1
        val baseCoins = (45 + (spec.levelNumber.coerceAtMost(200) / 3) + stars * 15 + if (spec.isBoss) 80 else 0) * mult
        val baseGems = ((if (stars == 3) 4 else 2) + (if (spec.isBoss) 8 else 0)) * mult
        val xpGain = 40 + stars * 20 + (if (spec.isBoss) 60 else 0)

        val prevProgress = progress.value
        val prevBest = prevProgress.bestMovesPerLevel[spec.levelNumber]
        val bestMoves = if (prevBest == null || moves < prevBest) moves else prevBest

        soundEngine.play(SoundEffect.VICTORY)
        soundEngine.play(SoundEffect.CHEST_OPEN)

        viewModelScope.launch {
            var rankedUpTo: RankTitle? = null
            var unlockedNow: List<String> = emptyList()

            repository.editProgress { p ->
                val prevRank = p.rankTitle
                val newXp = p.xp + xpGain
                val newRank = RankTitle.forXp(newXp)
                if (newRank.ordinal > prevRank.ordinal) {
                    rankedUpTo = newRank
                }

                val updatedStarsMap = p.completedLevelStars.toMutableMap()
                val prevStars = updatedStarsMap[spec.levelNumber] ?: 0
                if (spec.mode == GameMode.CAMPAIGN || spec.mode == GameMode.BOSS_CHALLENGE) {
                    updatedStarsMap[spec.levelNumber] = maxOf(prevStars, stars)
                }
                val updatedBestMoves = p.bestMovesPerLevel.toMutableMap()
                if (spec.mode == GameMode.CAMPAIGN || spec.mode == GameMode.BOSS_CHALLENGE) {
                    val existingBest = updatedBestMoves[spec.levelNumber]
                    updatedBestMoves[spec.levelNumber] = if (existingBest == null || moves < existingBest) moves else existingBest
                }
                val updatedBestTimes = p.bestTimesPerLevel.toMutableMap()
                val prevBestTime = updatedBestTimes[spec.levelNumber]
                if (prevBestTime == null || state.elapsedSeconds < prevBestTime) {
                    updatedBestTimes[spec.levelNumber] = state.elapsedSeconds
                }

                val nextCampaignLevel = if (
                    (spec.mode == GameMode.CAMPAIGN && spec.levelNumber >= p.currentLevel) ||
                    (spec.mode == GameMode.BOSS_CHALLENGE && spec.levelNumber == p.currentLevel)
                ) {
                    (p.currentLevel + 1).coerceAtMost(5000)
                } else p.currentLevel

                val nextDailySet = if (spec.mode == GameMode.DAILY_CHALLENGE) {
                    p.completedDailyChallenges + todayDateKey()
                } else p.completedDailyChallenges

                val nextWeeklySet = if (spec.mode == GameMode.WEEKLY_EVENT) {
                    p.completedWeeklyEvents + weekKey()
                } else p.completedWeeklyEvents

                val fastest = p.stats.fastestWinSeconds
                val newFastest = if (fastest == null || state.elapsedSeconds < fastest) state.elapsedSeconds else fastest

                val interim = p.copy(
                    currentLevel = nextCampaignLevel,
                    completedLevelStars = updatedStarsMap,
                    bestMovesPerLevel = updatedBestMoves,
                    bestTimesPerLevel = updatedBestTimes,
                    xp = newXp,
                    coins = p.coins + baseCoins,
                    gems = p.gems + baseGems,
                    completedDailyChallenges = nextDailySet,
                    completedWeeklyEvents = nextWeeklySet,
                    stats = p.stats.copy(
                        gamesWon = p.stats.gamesWon + 1,
                        perfectWins = p.stats.perfectWins + if (stars == 3) 1 else 0,
                        noUndoWins = p.stats.noUndoWins + if (!state.usedUndoInLevel) 1 else 0,
                        bossWins = p.stats.bossWins + if (spec.isBoss) 1 else 0,
                        fastestWinSeconds = newFastest
                    )
                )

                val newlyUnlocked = CatalogData.achievements
                    .filter { def -> def.id !in interim.unlockedAchievements && CatalogData.achievementProgress(def, interim) >= def.target }
                    .map { it.id }
                unlockedNow = newlyUnlocked
                interim.copy(unlockedAchievements = interim.unlockedAchievements + newlyUnlocked)
            }

            if (rankedUpTo != null) soundEngine.play(SoundEffect.LEVEL_UP)
            if (unlockedNow.isNotEmpty()) soundEngine.play(SoundEffect.ACHIEVEMENT)

            _gameplay.update {
                if (it.status != SessionStatus.VICTORY) return@update it
                it.copy(
                    victorySummary = VictorySummary(
                        levelNumber = spec.levelNumber,
                        mode = spec.mode,
                        moves = moves,
                        bestMoves = bestMoves,
                        elapsedSeconds = state.elapsedSeconds,
                        starsEarned = stars,
                        coinsEarned = baseCoins,
                        gemsEarned = baseGems,
                        xpEarned = xpGain,
                        rankedUpTo = rankedUpTo,
                        newlyUnlockedAchievements = unlockedNow
                    )
                )
            }
        }
    }

    fun claimRewardedDoubleBonus() {
        val summary = _gameplay.value.victorySummary ?: return
        if (summary.doubleBonusClaimed) return
        soundEngine.play(SoundEffect.COIN)
        soundEngine.play(SoundEffect.GEM)
        updateProgress { p ->
            p.copy(
                coins = p.coins + summary.coinsEarned,
                gems = p.gems + summary.gemsEarned
            )
        }
        _gameplay.update {
            it.copy(
                victorySummary = summary.copy(
                    coinsEarned = summary.coinsEarned * 2,
                    gemsEarned = summary.gemsEarned * 2,
                    doubleBonusClaimed = true
                )
            )
        }
    }

    fun continueAfterDefeatWithCoins() {
        if (_gameplay.value.status != SessionStatus.DEFEAT) return
        val cost = 80
        val p = progress.value
        if (p.coins < cost) {
            showBanner("Need $cost Coins to continue!")
            return
        }
        soundEngine.play(SoundEffect.BOOSTER)
        updateProgress { it.copy(coins = (it.coins - cost).coerceAtLeast(0)) }
        _gameplay.update { state ->
            val currentLimit = state.levelSpec.moveLimit ?: state.movesCount
            state.copy(
                levelSpec = state.levelSpec.copy(moveLimit = currentLimit + 8),
                status = SessionStatus.PLAYING,
                toastMessage = "+8 Extra Moves Added!"
            )
        }
    }

    fun requestBooster(type: BoosterType) {
        val state = _gameplay.value
        if (state.status != SessionStatus.PLAYING || state.flyingBall != null) return
        val count = progress.value.boosters[type] ?: 0
        if (count > 0) {
            activateBooster(type, paidWithCoins = false)
        } else {
            _gameplay.update { it.copy(boosterConfirmPrompt = type) }
        }
    }

    fun dismissBoosterConfirm() {
        _gameplay.update { it.copy(boosterConfirmPrompt = null) }
    }

    fun confirmBoosterPurchaseAndUse() {
        val type = _gameplay.value.boosterConfirmPrompt ?: return
        _gameplay.update { it.copy(boosterConfirmPrompt = null) }
        if (progress.value.coins < type.coinPrice) {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            _gameplay.update { it.copy(toastMessage = "Not enough Coins (${type.coinPrice} needed)!") }
            return
        }
        activateBooster(type, paidWithCoins = true)
    }

    private fun activateBooster(type: BoosterType, paidWithCoins: Boolean) {
        val state = _gameplay.value
        var applied = false
        when (type) {
            BoosterType.UNDO -> {
                val last = state.moveHistory.lastOrNull()
                if (last == null) {
                    _gameplay.update { it.copy(toastMessage = "Nothing to undo!") }
                    return
                }
                val tubes = state.tubes.toMutableList()
                if (last.addedBonusTube) {
                    val bonusIdx = tubes.indexOfLast { it.isBonusTube }
                    if (bonusIdx != -1) {
                        tubes.removeAt(bonusIdx)
                    }
                }
                val toTube = tubes[last.toIndex]
                val fromTube = tubes[last.fromIndex]
                val restoredFromBalls = fromTube.balls.map {
                    if (it.id == last.revealedBallId) it.copy(isMystery = true) else it
                } + last.movedBall
                tubes[last.toIndex] = toTube.copy(balls = toTube.balls.dropLast(1))
                tubes[last.fromIndex] = fromTube.copy(balls = restoredFromBalls)

                if (last.unlockedTubeIndex != null && last.unlockedTubeIndex in tubes.indices) {
                    tubes[last.unlockedTubeIndex] = tubes[last.unlockedTubeIndex].copy(isLocked = true)
                }
                if (last.thawedBallIds.isNotEmpty()) {
                    for (i in tubes.indices) {
                        tubes[i] = tubes[i].copy(balls = tubes[i].balls.map { b ->
                            if (b.id in last.thawedBallIds) b.copy(isFrozen = true) else b
                        })
                    }
                }
                _gameplay.update {
                    it.copy(
                        tubes = tubes,
                        moveHistory = it.moveHistory.dropLast(1),
                        movesCount = (it.movesCount - 1).coerceAtLeast(0),
                        usedUndoInLevel = true,
                        bonusTubeGranted = if (last.addedBonusTube) false else it.bonusTubeGranted,
                        selectedTubeIndex = null,
                        hintPair = null,
                        chainStreak = 0
                    )
                }
                soundEngine.play(SoundEffect.BOOSTER)
                applied = true
            }
            BoosterType.HINT -> {
                if (!PuzzleRules.hasAnyValidMove(state.tubes)) {
                    _gameplay.update { it.copy(toastMessage = "No valid moves — try Undo, Shuffle, or +Tube!") }
                    return
                }
                val snapshotMoves = state.movesCount
                val snapshotLevel = state.levelSpec.levelNumber
                soundEngine.play(SoundEffect.HINT)
                viewModelScope.launch {
                    val hint = withContext(Dispatchers.Default) {
                        PuzzleSolver.findHintMove(state.tubes)
                    }
                    val current = _gameplay.value
                    if (current.status == SessionStatus.PLAYING &&
                        current.movesCount == snapshotMoves &&
                        current.levelSpec.levelNumber == snapshotLevel &&
                        current.flyingBall == null
                    ) {
                        if (hint != null) {
                            _gameplay.update {
                                it.copy(
                                    hintPair = hint,
                                    selectedTubeIndex = hint.first,
                                    toastMessage = "Move Tube ${hint.first + 1} → Tube ${hint.second + 1}"
                                )
                            }
                        } else {
                            _gameplay.update { it.copy(toastMessage = "Try Shuffle or Extra Tube!") }
                        }
                    }
                }
                applied = true
            }
            BoosterType.SHUFFLE -> {
                val reshuffled = LevelGenerator.reshuffleUnsortedBalls(state.tubes)
                if (reshuffled != null) {
                    soundEngine.play(SoundEffect.BOOSTER)
                    _gameplay.update {
                        it.copy(
                            tubes = reshuffled,
                            moveHistory = emptyList(),
                            selectedTubeIndex = null,
                            hintPair = null,
                            chainStreak = 0,
                            toastMessage = "Board Safely Reshuffled!"
                        )
                    }
                    applied = true
                } else {
                    _gameplay.update { it.copy(toastMessage = "No unsorted balls to shuffle!") }
                    return
                }
            }
            BoosterType.EXTRA_TUBE -> {
                if (state.extraTubesUsed >= 2) {
                    _gameplay.update { it.copy(toastMessage = "Max 2 Extra Tubes per puzzle!") }
                    return
                }
                soundEngine.play(SoundEffect.BOOSTER)
                val newTube = TubeState(id = state.tubes.size, capacity = state.levelSpec.capacity)
                _gameplay.update {
                    it.copy(
                        tubes = it.tubes + newTube,
                        extraTubesUsed = it.extraTubesUsed + 1,
                        toastMessage = "Extra Glass Tube Added!"
                    )
                }
                applied = true
            }
            BoosterType.UNLOCK_KEY -> {
                val lockedIdx = state.tubes.indexOfFirst { it.isLocked }
                if (lockedIdx == -1) {
                    _gameplay.update { it.copy(toastMessage = "No locked tubes in this puzzle!") }
                    return
                }
                unlockTube(lockedIdx, consumeKey = false)
                applied = true
            }
            BoosterType.COLOR_REVEAL -> {
                val hasMystery = state.tubes.any { t -> t.balls.any { it.isMystery } }
                if (!hasMystery) {
                    _gameplay.update { it.copy(toastMessage = "All balls are already visible!") }
                    return
                }
                var revealed = 0
                val updated = state.tubes.map { t ->
                    t.copy(balls = t.balls.map { b ->
                        if (b.isMystery) {
                            revealed++
                            b.copy(isMystery = false)
                        } else b
                    })
                }
                soundEngine.play(SoundEffect.MYSTERY_REVEAL)
                _gameplay.update { it.copy(tubes = updated, toastMessage = "$revealed Mystery Balls Revealed!") }
                updateProgress { p -> p.copy(stats = p.stats.copy(mysteryRevealed = p.stats.mysteryRevealed + revealed)) }
                applied = true
            }
            BoosterType.DOUBLE_REWARD -> {
                if (state.doubleRewardActive) {
                    _gameplay.update { it.copy(toastMessage = "2x Reward already active!") }
                    return
                }
                soundEngine.play(SoundEffect.COIN)
                _gameplay.update { it.copy(doubleRewardActive = true, toastMessage = "2x Rewards Active for This Level!") }
                applied = true
            }
        }

        if (applied) {
            updateProgress { p ->
                if (paidWithCoins) {
                    p.copy(coins = (p.coins - type.coinPrice).coerceAtLeast(0))
                } else {
                    val map = p.boosters.toMutableMap()
                    map[type] = ((map[type] ?: 1) - 1).coerceAtLeast(0)
                    p.copy(boosters = map)
                }
            }
        }
    }

    private fun unlockTube(index: Int, consumeKey: Boolean) {
        val state = _gameplay.value
        val tubes = state.tubes.toMutableList()
        if (!tubes[index].isLocked) return
        tubes[index] = tubes[index].copy(isLocked = false)
        soundEngine.play(SoundEffect.UNLOCK)
        _gameplay.update { it.copy(tubes = tubes, toastMessage = "Tube ${index + 1} Unlocked!") }
        if (consumeKey) {
            updateProgress { p -> p.copy(keys = (p.keys - 1).coerceAtLeast(0)) }
        }
    }

    private fun triggerInvalidTube(index: Int, message: String?) {
        soundEngine.play(SoundEffect.INVALID_MOVE)
        vibrateMedium()
        _gameplay.update {
            it.copy(
                invalidShakeTubeIndex = index,
                invalidShakeTick = it.invalidShakeTick + 1,
                toastMessage = message
            )
        }
    }

    fun clearGameplayToast() {
        _gameplay.update { it.copy(toastMessage = null) }
    }

    // --- Color Lab & Cosmetics ---
    fun selectOrBuyBallSkin(skin: BallSkin) {
        val p = progress.value
        if (skin.id in p.ownedBallSkins) {
            soundEngine.play(SoundEffect.CLICK)
            updateProgress { it.copy(selectedBallSkin = skin.id) }
        } else if (p.coins >= skin.coinPrice) {
            soundEngine.play(SoundEffect.UNLOCK)
            updateProgress {
                it.copy(
                    coins = it.coins - skin.coinPrice,
                    ownedBallSkins = it.ownedBallSkins + skin.id,
                    selectedBallSkin = skin.id
                )
            }
            showBanner("Unlocked & Equipped ${skin.title}!")
        } else {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner("Need ${skin.coinPrice} Coins for ${skin.title}!")
        }
    }

    fun selectOrBuyTubeSkin(skin: TubeSkin) {
        val p = progress.value
        if (skin.id in p.ownedTubeSkins) {
            soundEngine.play(SoundEffect.CLICK)
            updateProgress { it.copy(selectedTubeSkin = skin.id) }
        } else if (p.coins >= skin.coinPrice) {
            soundEngine.play(SoundEffect.UNLOCK)
            updateProgress {
                it.copy(
                    coins = it.coins - skin.coinPrice,
                    ownedTubeSkins = it.ownedTubeSkins + skin.id,
                    selectedTubeSkin = skin.id
                )
            }
            showBanner("Unlocked & Equipped ${skin.title}!")
        } else {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner("Need ${skin.coinPrice} Coins for ${skin.title}!")
        }
    }

    fun selectOrBuyTheme(theme: ThemePack) {
        val p = progress.value
        if (theme.id in p.ownedThemes) {
            soundEngine.play(SoundEffect.CLICK)
            updateProgress { it.copy(selectedTheme = theme.id) }
        } else if (p.gems >= theme.gemPrice) {
            soundEngine.play(SoundEffect.UNLOCK)
            updateProgress {
                it.copy(
                    gems = it.gems - theme.gemPrice,
                    ownedThemes = it.ownedThemes + theme.id,
                    selectedTheme = theme.id
                )
            }
            showBanner("Theme ${theme.title} Activated!")
        } else {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner("Need ${theme.gemPrice} Gems for ${theme.title}!")
        }
    }

    fun selectOrBuyParticleSkin(skin: ParticleSkin) {
        val p = progress.value
        if (skin.id in p.ownedParticleSkins) {
            soundEngine.play(SoundEffect.CLICK)
            updateProgress { it.copy(selectedParticleSkin = skin.id) }
        } else if (p.gems >= skin.gemPrice) {
            soundEngine.play(SoundEffect.UNLOCK)
            updateProgress {
                it.copy(
                    gems = it.gems - skin.gemPrice,
                    ownedParticleSkins = it.ownedParticleSkins + skin.id,
                    selectedParticleSkin = skin.id
                )
            }
            showBanner("Unlocked ${skin.title}!")
        } else {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner("Need ${skin.gemPrice} Gems for ${skin.title}!")
        }
    }

    // --- Shop & Bundles ---
    fun buyBoosterPack(type: BoosterType, qty: Int, totalCoinCost: Int) {
        val p = progress.value
        if (p.coins < totalCoinCost) {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner("Not enough Coins!")
            return
        }
        soundEngine.play(SoundEffect.COIN)
        updateProgress { cur ->
            val map = cur.boosters.toMutableMap()
            map[type] = (map[type] ?: 0) + qty
            cur.copy(coins = cur.coins - totalCoinCost, boosters = map)
        }
        showBanner("Purchased +$qty ${type.title}!")
    }

    fun buyAllBoostersBundle(totalCoinCost: Int) {
        val p = progress.value
        if (p.coins < totalCoinCost) {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner("Not enough Coins!")
            return
        }
        soundEngine.play(SoundEffect.CHEST_OPEN)
        soundEngine.play(SoundEffect.COIN)
        updateProgress { cur ->
            val map = cur.boosters.toMutableMap()
            BoosterType.entries.forEach { b ->
                map[b] = (map[b] ?: 0) + 1
            }
            cur.copy(coins = cur.coins - totalCoinCost, boosters = map)
        }
        showBanner("Master Bundle Unlocked: +1 of All 7 Boosters!")
    }

    fun buyStarterCrateWithGems(gemCost: Int, coinsGain: Int, keysGain: Int) {
        val p = progress.value
        if (p.gems < gemCost) {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner("Not enough Gems!")
            return
        }
        soundEngine.play(SoundEffect.CHEST_OPEN)
        updateProgress {
            it.copy(
                gems = it.gems - gemCost,
                coins = it.coins + coinsGain,
                keys = it.keys + keysGain
            )
        }
        showBanner("Crate Opened: +$coinsGain Coins, +$keysGain Keys!")
    }

    fun watchDemoRewardedAdForBonus() {
        soundEngine.play(SoundEffect.GEM)
        updateProgress { it.copy(coins = it.coins + 120, gems = it.gems + 5) }
        showBanner("Bonus Claimed: +120 Coins & +5 Gems!")
    }

    // --- Daily Rewards & Achievements ---
    fun canClaimDailyRewardToday(): Boolean {
        return progress.value.lastDailyClaimDate != todayDateKey()
    }

    fun claimDailyLoginReward() {
        val p = progress.value
        val today = todayDateKey()
        if (p.lastDailyClaimDate == today) {
            showBanner("Today's reward already claimed!")
            return
        }
        val dayIdx = p.claimedRewardDayIndex % CatalogData.dailyRewardsCalendar.size
        val reward = CatalogData.dailyRewardsCalendar[dayIdx]
        soundEngine.play(SoundEffect.CHEST_OPEN)
        soundEngine.play(SoundEffect.COIN)
        updateProgress { cur ->
            cur.copy(
                coins = cur.coins + reward.coins,
                gems = cur.gems + reward.gems,
                keys = cur.keys + reward.keys,
                streakCount = if (cur.lastDailyClaimDate.isEmpty()) 1 else cur.streakCount + 1,
                lastDailyClaimDate = today,
                claimedRewardDayIndex = cur.claimedRewardDayIndex + 1
            )
        }
        showBanner("Day ${reward.day} Claimed: +${reward.coins} Coins, +${reward.gems} Gems!")
    }

    fun claimAchievementReward(id: String) {
        val def = CatalogData.achievements.firstOrNull { it.id == id } ?: return
        val p = progress.value
        val prog = CatalogData.achievementProgress(def, p)
        if (prog < def.target || id in p.claimedAchievements) return
        soundEngine.play(SoundEffect.ACHIEVEMENT)
        updateProgress { cur ->
            cur.copy(
                coins = cur.coins + def.coinReward,
                gems = cur.gems + def.gemReward,
                unlockedAchievements = cur.unlockedAchievements + id,
                claimedAchievements = cur.claimedAchievements + id
            )
        }
        showBanner("Claimed ${def.title}: +${def.coinReward} Coins, +${def.gemReward} Gems!")
    }

    // --- Profile & Settings ---
    fun updatePlayerName(name: String) {
        val cleaned = name.trim().take(18)
        if (cleaned.isNotEmpty()) {
            updateProgress { it.copy(playerName = cleaned) }
        }
    }

    fun selectOrBuyAvatar(avatar: AvatarOption) {
        val p = progress.value
        if (avatar.id in p.ownedAvatars) {
            soundEngine.play(SoundEffect.CLICK)
            updateProgress { it.copy(selectedAvatar = avatar.id) }
        } else if (p.gems >= avatar.gemPrice) {
            soundEngine.play(SoundEffect.UNLOCK)
            updateProgress {
                it.copy(
                    gems = it.gems - avatar.gemPrice,
                    ownedAvatars = it.ownedAvatars + avatar.id,
                    selectedAvatar = avatar.id
                )
            }
            showBanner("Unlocked ${avatar.label}!")
        } else {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner("Need ${avatar.gemPrice} Gems!")
        }
    }

    fun selectOrBuyFrame(frame: FrameOption) {
        val p = progress.value
        if (frame.id in p.ownedFrames) {
            soundEngine.play(SoundEffect.CLICK)
            updateProgress { it.copy(selectedFrame = frame.id) }
        } else if (p.gems >= frame.gemPrice) {
            soundEngine.play(SoundEffect.UNLOCK)
            updateProgress {
                it.copy(
                    gems = it.gems - frame.gemPrice,
                    ownedFrames = it.ownedFrames + frame.id,
                    selectedFrame = frame.id
                )
            }
            showBanner("Unlocked ${frame.title} Frame!")
        } else {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner("Need ${frame.gemPrice} Gems!")
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        updateProgress { it.copy(settings = transform(it.settings)) }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            repository.resetProgress()
            startCampaignLevel(1, trackPlay = false)
            showBanner("Progress Reset Complete")
        }
    }

    fun clearBanner() {
        _uiBanner.value = null
    }

    private fun showBanner(msg: String) {
        _uiBanner.value = msg
    }

    private fun updateProgress(transform: (PlayerProgress) -> PlayerProgress) {
        viewModelScope.launch {
            repository.editProgress(transform)
        }
    }

    private fun vibrateLight() {
        if (!progress.value.settings.hapticsEnabled) return
        triggerVibration(16L)
    }

    private fun vibrateMedium() {
        if (!progress.value.settings.hapticsEnabled) return
        triggerVibration(35L)
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration(ms: Long) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(ms)
                }
            }
        }
    }

    fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun weekKey(): String = SimpleDateFormat("yyyy-'W'ww", Locale.US).format(Date())

    override fun onCleared() {
        timerJob?.cancel()
        flightJob?.cancel()
        soundEngine.release()
        super.onCleared()
    }
}

class GameViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appContext = context.applicationContext
        return GameViewModel(
            context = appContext,
            repository = ProgressRepository(appContext),
            soundEngine = SoundEngine(appContext)
        ) as T
    }
}
