package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ads.AdMediationManager
import com.example.ads.AdNetwork
import com.example.ads.ConsentManager
import com.example.ads.FirebaseAdConfigRepository
import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.billing.IapStoreUiState
import com.example.billing.PlayBillingManager
import com.example.data.ProgressRepository
import com.example.engine.CatalogData
import com.example.engine.EconomyEngine
import com.example.engine.EconomyOutcome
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

data class BatchBallFlightState(
    val id: Long,
    val balls: List<BallItem>,
    val fromIndex: Int,
    val toIndex: Int,
    val durationMs: Int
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
    val freeUndosRemaining: Int = 1,
    val usedUndoInLevel: Boolean = false,
    val doubleRewardActive: Boolean = false,
    val extraTubesUsed: Int = 0,
    val bonusTubeGranted: Boolean = false,
    val hintPair: Pair<Int, Int>? = null,
    val invalidShakeTubeIndex: Int? = null,
    val invalidShakeTick: Int = 0,
    val flyingBatch: BatchBallFlightState? = null,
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
    val soundEngine: SoundEngine,
    val adConfigRepo: FirebaseAdConfigRepository,
    val consentManager: ConsentManager,
    val adMediationManager: AdMediationManager
) : ViewModel() {

    val progress: StateFlow<PlayerProgress> = repository.progressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProgress())

    val playBillingManager: PlayBillingManager = PlayBillingManager(
        context = context,
        onGrantEntitlement = { productId, token, qty, isRestore ->
            var outcome: EconomyOutcome? = null
            repository.editProgress { cur ->
                val res = EconomyEngine.grantIapProduct(cur, productId, token, qty, isRestore)
                outcome = res
                res.updated
            }
            outcome?.let { res ->
                if (res.succeeded) {
                    res.sounds.forEach { soundEngine.play(it) }
                    res.banner?.let { showBanner(it) }
                }
            }
        },
        onStatusNotice = { msg -> showBanner(msg) }
    )

    val iapStoreState: StateFlow<IapStoreUiState> = playBillingManager.storeState

    private val _gameplay = MutableStateFlow(GameplayUiState())
    val gameplay: StateFlow<GameplayUiState> = _gameplay.asStateFlow()

    private val _uiBanner = MutableStateFlow<String?>(null)
    val uiBanner: StateFlow<String?> = _uiBanner.asStateFlow()

    private var timerJob: Job? = null
    private var flightJob: Job? = null
    private var flightCounter = 1L
    private var boosterActionInFlight = false
    private var unlockKeyInFlight = false
    private var defeatContinueInFlight = false

    init {
        soundEngine.initAsync()
        adConfigRepo.startListening()
        playBillingManager.startConnection()
        viewModelScope.launch {
            progress.collect { p ->
                soundEngine.updateSettings(p.settings)
            }
        }
        viewModelScope.launch {
            adConfigRepo.config.collect { cfg ->
                adMediationManager.onConfigUpdated(cfg)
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

    fun startBossChallenge(bossIndex: Int): Boolean {
        val curProgress = progress.value
        if (!CatalogData.isBossUnlocked(bossIndex, curProgress)) {
            soundEngine.play(SoundEffect.INVALID_MOVE)
            showBanner(CatalogData.bossUnlockRequirementMessage(bossIndex, curProgress))
            return false
        }
        val spec = LevelGenerator.generateBossChallenge(bossIndex)
        beginSession(spec, trackPlay = true)
        return true
    }

    private fun beginSession(spec: LevelSpec, trackPlay: Boolean) {
        flightJob?.cancel()
        flightJob = null
        boosterActionInFlight = false
        unlockKeyInFlight = false
        defeatContinueInFlight = false
        _gameplay.value = GameplayUiState(
            levelSpec = spec,
            tubes = spec.tubes,
            freeUndosRemaining = 1,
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
        if (state.status != SessionStatus.PLAYING || state.flyingBatch != null) return
        val tappedTube = state.tubes.getOrNull(index) ?: return

        // Handle tapping a locked tube directly with a key
        if (tappedTube.isLocked) {
            unlockTubeWithKey(index)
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
        val movingBalls = PuzzleRules.movableBalls(fromTube, toTube)
        if (movingBalls.isEmpty()) return

        soundEngine.play(SoundEffect.BALL_MOVE)
        val flightId = flightCounter++
        val durationMs = if (progress.value.settings.reducedMotion) {
            40
        } else {
            195 + (movingBalls.size - 1) * 75
        }

        _gameplay.update {
            it.copy(
                selectedTubeIndex = null,
                hintPair = null,
                flyingBatch = BatchBallFlightState(flightId, movingBalls, fromIndex, toIndex, durationMs)
            )
        }

        flightJob?.cancel()
        flightJob = viewModelScope.launch {
            delay(durationMs.toLong())
            finalizeMove(flightId, fromIndex, toIndex, movingBalls)
        }
    }

    private fun finalizeMove(
        flightId: Long,
        fromIndex: Int,
        toIndex: Int,
        movingBalls: List<BallItem>
    ) {
        val state = _gameplay.value
        if (state.flyingBatch?.id != flightId) return
        if (state.status == SessionStatus.VICTORY || state.status == SessionStatus.DEFEAT) return
        val tubes = state.tubes.toMutableList()
        val fromTube = tubes.getOrNull(fromIndex) ?: return
        val toTube = tubes.getOrNull(toIndex) ?: return

        val remainingFrom = fromTube.balls.dropLast(movingBalls.size).toMutableList()
        var revealedId: Long? = null
        if (remainingFrom.isNotEmpty() && remainingFrom.last().isMystery) {
            val topHidden = remainingFrom.last()
            remainingFrom[remainingFrom.lastIndex] = topHidden.copy(isMystery = false)
            revealedId = topHidden.id
        }

        val updatedFrom = fromTube.copy(balls = remainingFrom)
        val updatedTo = toTube.copy(balls = toTube.balls + movingBalls)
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

        // Chain streak calculation (multi-ball pours & matching merges build combo)
        val nextChain = if (!toTube.isEmpty || movingBalls.size >= 2) {
            state.chainStreak + 1
        } else {
            0
        }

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
            movedBalls = movingBalls,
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
            nextChain >= 3 && !solved -> "Combo x$nextChain!"
            movingBalls.size >= 2 && !solved -> "Pour ×${movingBalls.size}!"
            else -> null
        }

        _gameplay.update {
            it.copy(
                tubes = tubes,
                moveHistory = it.moveHistory + moveRecord,
                movesCount = nextMoveCount,
                chainStreak = nextChain,
                bonusTubeGranted = it.bonusTubeGranted || addedBonus,
                flyingBatch = null,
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

        val today = todayDateKey()
        updateProgress { p ->
            val withQuests = if (justCompletedTube) {
                EconomyEngine.recordDailyQuestProgress(p, today, tubesDelta = 1)
            } else {
                EconomyEngine.recordDailyQuestProgress(p, today)
            }
            withQuests.copy(
                bestComboStreak = maxOf(withQuests.bestComboStreak, nextChain),
                stats = withQuests.stats.copy(
                    totalMoves = withQuests.stats.totalMoves + 1,
                    tubesCompleted = withQuests.stats.tubesCompleted + if (justCompletedTube) 1 else 0,
                    mysteryRevealed = withQuests.stats.mysteryRevealed + if (revealedId != null) 1 else 0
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
        adMediationManager.onLevelCompletedForInterstitialCadence()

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

                val today = todayDateKey()
                val questUpdated = EconomyEngine.recordDailyQuestProgress(
                    progress = p,
                    todayKey = today,
                    winsDelta = 1,
                    noUndoWinsDelta = if (!state.usedUndoInLevel) 1 else 0
                )

                val interim = questUpdated.copy(
                    currentLevel = nextCampaignLevel,
                    completedLevelStars = updatedStarsMap,
                    bestMovesPerLevel = updatedBestMoves,
                    bestTimesPerLevel = updatedBestTimes,
                    xp = newXp,
                    coins = questUpdated.coins + baseCoins,
                    gems = questUpdated.gems + baseGems,
                    completedDailyChallenges = nextDailySet,
                    completedWeeklyEvents = nextWeeklySet,
                    stats = questUpdated.stats.copy(
                        gamesWon = questUpdated.stats.gamesWon + 1,
                        perfectWins = questUpdated.stats.perfectWins + if (stars == 3) 1 else 0,
                        noUndoWins = questUpdated.stats.noUndoWins + if (!state.usedUndoInLevel) 1 else 0,
                        bossWins = questUpdated.stats.bossWins + if (spec.isBoss) 1 else 0,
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
        var coinsToAdd = 0
        var gemsToAdd = 0
        var claimedNow = false
        _gameplay.update { state ->
            val summary = state.victorySummary
            if (summary != null && !summary.doubleBonusClaimed) {
                coinsToAdd = summary.coinsEarned
                gemsToAdd = summary.gemsEarned
                claimedNow = true
                state.copy(
                    victorySummary = summary.copy(
                        coinsEarned = summary.coinsEarned * 2,
                        gemsEarned = summary.gemsEarned * 2,
                        doubleBonusClaimed = true
                    )
                )
            } else {
                claimedNow = false
                state
            }
        }
        if (!claimedNow) return
        soundEngine.play(SoundEffect.COIN)
        soundEngine.play(SoundEffect.GEM)
        updateProgress { p ->
            p.copy(
                coins = p.coins + coinsToAdd,
                gems = p.gems + gemsToAdd
            )
        }
    }

    fun continueAfterDefeatWithCoins() {
        if (defeatContinueInFlight || _gameplay.value.status != SessionStatus.DEFEAT) return
        defeatContinueInFlight = true
        viewModelScope.launch {
            try {
                var outcome: EconomyOutcome? = null
                repository.editProgress { cur ->
                    val res = EconomyEngine.continueAfterDefeat(cur)
                    outcome = res
                    res.updated
                }
                val result = outcome ?: return@launch
                result.sounds.forEach { soundEngine.play(it) }
                if (!result.succeeded) {
                    result.banner?.let { showBanner(it) }
                    return@launch
                }
                _gameplay.update { state ->
                    if (state.status != SessionStatus.DEFEAT) return@update state
                    val currentLimit = state.levelSpec.moveLimit ?: state.movesCount
                    state.copy(
                        levelSpec = state.levelSpec.copy(moveLimit = currentLimit + 8),
                        status = SessionStatus.PLAYING,
                        toastMessage = "+8 Extra Moves Added!"
                    )
                }
            } finally {
                defeatContinueInFlight = false
            }
        }
    }

    fun continueAfterDefeatFromRewardedAd(network: AdNetwork) {
        if (defeatContinueInFlight || _gameplay.value.status != SessionStatus.DEFEAT) return
        soundEngine.play(SoundEffect.BOOSTER)
        _gameplay.update { state ->
            if (state.status != SessionStatus.DEFEAT) return@update state
            val currentLimit = state.levelSpec.moveLimit ?: state.movesCount
            state.copy(
                levelSpec = state.levelSpec.copy(moveLimit = currentLimit + 8),
                status = SessionStatus.PLAYING,
                toastMessage = "+8 Free Moves (${network.displayName})!"
            )
        }
    }

    fun requestBooster(type: BoosterType) {
        val state = _gameplay.value
        if (boosterActionInFlight || state.status != SessionStatus.PLAYING || state.flyingBatch != null) return

        if (type == BoosterType.UNDO && state.freeUndosRemaining > 0) {
            if (state.moveHistory.isEmpty()) {
                _gameplay.update { it.copy(toastMessage = "Nothing to undo!") }
                return
            }
            activateBooster(type, paidWithCoins = false, viaFreeUndo = true)
            return
        }

        val count = progress.value.boosters[type] ?: 0
        if (count > 0) {
            activateBooster(type, paidWithCoins = false)
        } else {
            val precheckError = precheckBoosterMessage(type, state)
            if (precheckError != null) {
                soundEngine.play(SoundEffect.INVALID_MOVE)
                _gameplay.update { it.copy(toastMessage = precheckError) }
                return
            }
            _gameplay.update { it.copy(boosterConfirmPrompt = type) }
        }
    }

    fun dismissBoosterConfirm() {
        _gameplay.update { it.copy(boosterConfirmPrompt = null) }
    }

    fun confirmBoosterPurchaseAndUse() {
        val type = _gameplay.value.boosterConfirmPrompt ?: return
        _gameplay.update { it.copy(boosterConfirmPrompt = null) }
        if (boosterActionInFlight) return
        activateBooster(type, paidWithCoins = true)
    }

    fun activateBoosterFromRewardedAd(type: BoosterType, network: AdNetwork) {
        _gameplay.update { it.copy(boosterConfirmPrompt = null) }
        if (boosterActionInFlight) return
        activateBooster(type, paidWithCoins = false, viaRewardedAd = true, adNetworkName = network.displayName)
    }

    private fun precheckBoosterMessage(type: BoosterType, state: GameplayUiState): String? {
        return when (type) {
            BoosterType.UNDO -> if (state.moveHistory.isEmpty()) "Nothing to undo!" else null
            BoosterType.HINT -> if (!PuzzleRules.hasAnyValidMove(state.tubes)) "No valid moves — try Undo, Shuffle, or +Tube!" else null
            BoosterType.SHUFFLE -> if (LevelGenerator.reshuffleUnsortedBalls(state.tubes) == null) "No unsorted balls to shuffle!" else null
            BoosterType.EXTRA_TUBE -> if (state.extraTubesUsed >= 2) "Max 2 Extra Tubes per puzzle!" else null
            BoosterType.UNLOCK_KEY -> if (state.tubes.none { it.isLocked }) "No locked tubes in this puzzle!" else null
            BoosterType.COLOR_REVEAL -> if (state.tubes.none { t -> t.balls.any { it.isMystery } }) "All balls are already visible!" else null
            BoosterType.DOUBLE_REWARD -> if (state.doubleRewardActive) "2x Reward already active!" else null
        }
    }

    private fun activateBooster(
        type: BoosterType,
        paidWithCoins: Boolean,
        viaFreeUndo: Boolean = false,
        viaRewardedAd: Boolean = false,
        adNetworkName: String? = null
    ) {
        val state = _gameplay.value
        if (boosterActionInFlight || state.status != SessionStatus.PLAYING || state.flyingBatch != null) return

        // Pre-validate board eligibility before deducting any booster or coins
        var precomputedUndoTubes: List<TubeState>? = null
        var precomputedUndoRecord: GameMove? = null
        var precomputedShuffleTubes: List<TubeState>? = null
        var precomputedLockedIdx: Int? = null
        var precomputedRevealTubes: List<TubeState>? = null
        var precomputedRevealedCount = 0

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
                if (last.toIndex !in tubes.indices || last.fromIndex !in tubes.indices ||
                    tubes[last.toIndex].balls.size < last.movedBalls.size
                ) {
                    _gameplay.update { it.copy(toastMessage = "Cannot undo this move!") }
                    return
                }
                val toTube = tubes[last.toIndex]
                val fromTube = tubes[last.fromIndex]
                val restoredFromBalls = fromTube.balls.map {
                    if (it.id == last.revealedBallId) it.copy(isMystery = true) else it
                } + last.movedBalls
                tubes[last.toIndex] = toTube.copy(balls = toTube.balls.dropLast(last.movedBalls.size))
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
                precomputedUndoTubes = tubes
                precomputedUndoRecord = last
            }
            BoosterType.HINT -> {
                if (!PuzzleRules.hasAnyValidMove(state.tubes)) {
                    _gameplay.update { it.copy(toastMessage = "No valid moves — try Undo, Shuffle, or +Tube!") }
                    return
                }
            }
            BoosterType.SHUFFLE -> {
                val reshuffled = LevelGenerator.reshuffleUnsortedBalls(state.tubes)
                if (reshuffled == null) {
                    _gameplay.update { it.copy(toastMessage = "No unsorted balls to shuffle!") }
                    return
                }
                precomputedShuffleTubes = reshuffled
            }
            BoosterType.EXTRA_TUBE -> {
                if (state.extraTubesUsed >= 2) {
                    _gameplay.update { it.copy(toastMessage = "Max 2 Extra Tubes per puzzle!") }
                    return
                }
            }
            BoosterType.UNLOCK_KEY -> {
                val lockedIdx = state.tubes.indexOfFirst { it.isLocked }
                if (lockedIdx == -1) {
                    _gameplay.update { it.copy(toastMessage = "No locked tubes in this puzzle!") }
                    return
                }
                precomputedLockedIdx = lockedIdx
            }
            BoosterType.COLOR_REVEAL -> {
                var revealed = 0
                val updated = state.tubes.map { t ->
                    t.copy(balls = t.balls.map { b ->
                        if (b.isMystery) {
                            revealed++
                            b.copy(isMystery = false)
                        } else b
                    })
                }
                if (revealed == 0) {
                    _gameplay.update { it.copy(toastMessage = "All balls are already visible!") }
                    return
                }
                precomputedRevealTubes = updated
                precomputedRevealedCount = revealed
            }
            BoosterType.DOUBLE_REWARD -> {
                if (state.doubleRewardActive) {
                    _gameplay.update { it.copy(toastMessage = "2x Reward already active!") }
                    return
                }
            }
        }

        boosterActionInFlight = true
        val snapshotLevel = state.levelSpec.levelNumber
        val snapshotMoves = state.movesCount

        viewModelScope.launch {
            try {
                // For Hint, find a valid move first so we never charge if solver finds nothing
                val solvedHint: Pair<Int, Int>? = if (type == BoosterType.HINT) {
                    withContext(Dispatchers.Default) {
                        PuzzleSolver.findHintMove(state.tubes)
                    }
                } else null

                if (type == BoosterType.HINT && solvedHint == null) {
                    _gameplay.update { it.copy(toastMessage = "Try Shuffle or Extra Tube!") }
                    return@launch
                }

                // Abort before charging if board changed while hint solver ran
                val liveBeforeCharge = _gameplay.value
                if (liveBeforeCharge.status != SessionStatus.PLAYING ||
                    liveBeforeCharge.levelSpec.levelNumber != snapshotLevel ||
                    liveBeforeCharge.movesCount != snapshotMoves ||
                    liveBeforeCharge.flyingBatch != null
                ) {
                    return@launch
                }

                if (!viaFreeUndo && !viaRewardedAd) {
                    var outcome: EconomyOutcome? = null
                    repository.editProgress { cur ->
                        val res = EconomyEngine.consumeBoosterOrCoins(
                            progress = cur,
                            type = type,
                            paidWithCoins = paidWithCoins,
                            extraMysteryRevealed = precomputedRevealedCount
                        )
                        outcome = res
                        res.updated
                    }

                    val chargeResult = outcome ?: return@launch
                    if (!chargeResult.succeeded) {
                        chargeResult.sounds.forEach { soundEngine.play(it) }
                        _gameplay.update { it.copy(toastMessage = chargeResult.banner) }
                        return@launch
                    }
                } else if (viaRewardedAd && precomputedRevealedCount > 0) {
                    updateProgress { p ->
                        p.copy(stats = p.stats.copy(mysteryRevealed = p.stats.mysteryRevealed + precomputedRevealedCount))
                    }
                }

                when (type) {
                    BoosterType.UNDO -> {
                        val last = precomputedUndoRecord!!
                        val tubes = precomputedUndoTubes!!
                        soundEngine.play(SoundEffect.BOOSTER)
                        val undoToast = when {
                            viaFreeUndo -> "Free Undo Used! Next Undo uses Coins or Ad."
                            viaRewardedAd -> "Ad Reward: Undo Used!"
                            else -> null
                        }
                        _gameplay.update {
                            it.copy(
                                tubes = tubes,
                                moveHistory = it.moveHistory.dropLast(1),
                                movesCount = (it.movesCount - 1).coerceAtLeast(0),
                                freeUndosRemaining = if (viaFreeUndo) (it.freeUndosRemaining - 1).coerceAtLeast(0) else it.freeUndosRemaining,
                                usedUndoInLevel = true,
                                bonusTubeGranted = if (last.addedBonusTube) false else it.bonusTubeGranted,
                                selectedTubeIndex = null,
                                hintPair = null,
                                chainStreak = 0,
                                toastMessage = undoToast ?: it.toastMessage
                            )
                        }
                    }
                    BoosterType.HINT -> {
                        val hint = solvedHint!!
                        soundEngine.play(SoundEffect.HINT)
                        _gameplay.update {
                            it.copy(
                                hintPair = hint,
                                selectedTubeIndex = hint.first,
                                toastMessage = "Move Tube ${hint.first + 1} → Tube ${hint.second + 1}"
                            )
                        }
                    }
                    BoosterType.SHUFFLE -> {
                        val reshuffled = precomputedShuffleTubes!!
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
                    }
                    BoosterType.EXTRA_TUBE -> {
                        soundEngine.play(SoundEffect.BOOSTER)
                        _gameplay.update {
                            val newTube = TubeState(id = it.tubes.size, capacity = it.levelSpec.capacity)
                            it.copy(
                                tubes = it.tubes + newTube,
                                extraTubesUsed = it.extraTubesUsed + 1,
                                toastMessage = "Extra Glass Tube Added!"
                            )
                        }
                    }
                    BoosterType.UNLOCK_KEY -> {
                        val lockedIdx = precomputedLockedIdx!!
                        _gameplay.update { cur ->
                            val list = cur.tubes.toMutableList()
                            if (lockedIdx in list.indices && list[lockedIdx].isLocked) {
                                list[lockedIdx] = list[lockedIdx].copy(isLocked = false)
                                soundEngine.play(SoundEffect.UNLOCK)
                                cur.copy(tubes = list, toastMessage = "Tube ${lockedIdx + 1} Unlocked!")
                            } else cur
                        }
                    }
                    BoosterType.COLOR_REVEAL -> {
                        val updated = precomputedRevealTubes!!
                        soundEngine.play(SoundEffect.MYSTERY_REVEAL)
                        _gameplay.update { it.copy(tubes = updated, toastMessage = "$precomputedRevealedCount Mystery Balls Revealed!") }
                    }
                    BoosterType.DOUBLE_REWARD -> {
                        soundEngine.play(SoundEffect.COIN)
                        _gameplay.update { it.copy(doubleRewardActive = true, toastMessage = "2x Rewards Active for This Level!") }
                    }
                }
            } finally {
                boosterActionInFlight = false
            }
        }
    }

    private fun unlockTubeWithKey(index: Int) {
        if (unlockKeyInFlight) return
        val state = _gameplay.value
        val targetTube = state.tubes.getOrNull(index) ?: return
        if (!targetTube.isLocked) return

        unlockKeyInFlight = true
        viewModelScope.launch {
            try {
                var outcome: EconomyOutcome? = null
                repository.editProgress { cur ->
                    val res = EconomyEngine.consumeKeyForLockedTube(cur)
                    outcome = res
                    res.updated
                }
                val result = outcome ?: return@launch
                if (!result.succeeded) {
                    triggerInvalidTube(index, result.banner ?: "Locked! Complete a tube or use an Unlock Key.")
                    return@launch
                }
                soundEngine.play(SoundEffect.UNLOCK)
                _gameplay.update { cur ->
                    val list = cur.tubes.toMutableList()
                    if (index in list.indices && list[index].isLocked) {
                        list[index] = list[index].copy(isLocked = false)
                        cur.copy(tubes = list, toastMessage = "Tube ${index + 1} Unlocked!")
                    } else cur
                }
            } finally {
                unlockKeyInFlight = false
            }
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
    fun selectOrBuyBallSkin(skin: BallSkin) =
        runEconomyAction { EconomyEngine.selectOrBuyBallSkin(it, skin) }

    fun selectOrBuyTubeSkin(skin: TubeSkin) =
        runEconomyAction { EconomyEngine.selectOrBuyTubeSkin(it, skin) }

    fun selectOrBuyTheme(theme: ThemePack) =
        runEconomyAction { EconomyEngine.selectOrBuyTheme(it, theme) }

    fun selectOrBuyParticleSkin(skin: ParticleSkin) =
        runEconomyAction { EconomyEngine.selectOrBuyParticleSkin(it, skin) }

    // --- Shop & Bundles ---
    fun buyBoosterPack(type: BoosterType, qty: Int, totalCoinCost: Int) =
        runEconomyAction { EconomyEngine.buyBoosterPack(it, type, qty, totalCoinCost) }

    fun buyAllBoostersBundle(totalCoinCost: Int) =
        runEconomyAction { EconomyEngine.buyAllBoostersBundle(it, totalCoinCost) }

    fun buyStarterCrateWithGems(gemCost: Int, coinsGain: Int, keysGain: Int) =
        runEconomyAction { EconomyEngine.buyCrateWithGems(it, gemCost, coinsGain, keysGain) }

    fun buyGemsWithCoins(coinCost: Int, gemsGain: Int) =
        runEconomyAction { EconomyEngine.buyGemsWithCoins(it, coinCost, gemsGain) }

    fun buyKeysWithCoins(coinCost: Int, keysGain: Int) =
        runEconomyAction { EconomyEngine.buyKeysWithCoins(it, coinCost, keysGain) }

    fun remainingSupplyDropsToday(): Int =
        EconomyEngine.remainingSupplyDropsToday(progress.value, todayDateKey())

    fun watchDemoRewardedAdForBonus() =
        runEconomyAction { EconomyEngine.claimSupplyDrop(it, todayDateKey()) }

    // --- Google Play In-App Purchases ---
    fun launchIapPurchase(activity: Activity?, productId: String) {
        if (activity == null) {
            showBanner("Open Google Play from an active screen to complete checkout.")
            return
        }
        playBillingManager.launchPurchase(activity, productId)
    }

    fun restoreIapPurchases() {
        playBillingManager.startConnection()
        playBillingManager.refreshPurchases()
        showBanner("Checking Google Play purchases...")
    }

    // --- Daily Rewards, Quests & Achievements ---
    fun canClaimDailyRewardToday(): Boolean {
        return progress.value.lastDailyClaimDate != todayDateKey()
    }

    fun unclaimedDailyQuestsCount(): Int {
        val p = progress.value
        val today = todayDateKey()
        return CatalogData.dailyQuests.count { def ->
            CatalogData.dailyQuestProgress(def, p, today) >= def.target && def.id !in p.claimedDailyQuests
        }
    }

    fun claimDailyQuest(questId: String) =
        runEconomyAction { EconomyEngine.claimDailyQuestReward(it, questId, todayDateKey()) }

    fun claimDailyLoginReward() =
        runEconomyAction { EconomyEngine.claimDailyLoginReward(it, todayDateKey()) }

    fun claimAchievementReward(id: String) =
        runEconomyAction { EconomyEngine.claimAchievementReward(it, id) }

    // --- Profile & Settings ---
    fun updatePlayerName(name: String) {
        val cleaned = name.trim().take(18)
        if (cleaned.isNotEmpty()) {
            updateProgress { it.copy(playerName = cleaned) }
        }
    }

    fun selectOrBuyAvatar(avatar: AvatarOption) =
        runEconomyAction { EconomyEngine.selectOrBuyAvatar(it, avatar) }

    fun selectOrBuyFrame(frame: FrameOption) =
        runEconomyAction { EconomyEngine.selectOrBuyFrame(it, frame) }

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

    fun notifyBanner(msg: String) {
        _uiBanner.value = msg
    }

    fun showGameplayToast(msg: String) {
        _gameplay.update { it.copy(toastMessage = msg) }
    }

    fun refreshAdConfig() {
        adConfigRepo.refreshOnce()
        showBanner("Syncing Ad Units from Firebase...")
    }

    private fun showBanner(msg: String) {
        _uiBanner.value = msg
    }

    private fun runEconomyAction(action: (PlayerProgress) -> EconomyOutcome) {
        viewModelScope.launch {
            var outcome: EconomyOutcome? = null
            repository.editProgress { cur ->
                val res = action(cur)
                outcome = res
                res.updated
            }
            outcome?.let { res ->
                res.sounds.forEach { soundEngine.play(it) }
                res.banner?.let { showBanner(it) }
            }
        }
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
        adConfigRepo.stopListening()
        playBillingManager.endConnection()
        soundEngine.release()
        super.onCleared()
    }
}

class GameViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appContext = context.applicationContext
        val adConfigRepo = FirebaseAdConfigRepository(appContext)
        return GameViewModel(
            context = appContext,
            repository = ProgressRepository(appContext),
            soundEngine = SoundEngine(appContext),
            adConfigRepo = adConfigRepo,
            consentManager = ConsentManager(),
            adMediationManager = AdMediationManager(appContext, adConfigRepo)
        ) as T
    }
}
