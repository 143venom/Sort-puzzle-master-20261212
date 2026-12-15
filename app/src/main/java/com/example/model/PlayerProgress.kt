package com.example.model

data class GameSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.85f,
    val hapticsEnabled: Boolean = true,
    val colorBlindMode: Boolean = false,
    val reducedMotion: Boolean = false,
    val leftHandedLayout: Boolean = false,
    val streakRemindersEnabled: Boolean = true,
    val languageCode: String = "en"
)

data class PlayerStats(
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val totalMoves: Int = 0,
    val tubesCompleted: Int = 0,
    val perfectWins: Int = 0,
    val noUndoWins: Int = 0,
    val mysteryRevealed: Int = 0,
    val bossWins: Int = 0,
    val fastestWinSeconds: Int? = null
)

data class PlayerProgress(
    val schemaVersion: Int = 1,
    val playerName: String = "CosmicPlayer",
    val currentLevel: Int = 1,
    val completedLevelStars: Map<Int, Int> = emptyMap(),
    val bestMovesPerLevel: Map<Int, Int> = emptyMap(),
    val bestTimesPerLevel: Map<Int, Int> = emptyMap(),
    val xp: Int = 0,
    val coins: Int = 350,
    val gems: Int = 25,
    val keys: Int = 2,
    val boosters: Map<BoosterType, Int> = mapOf(
        BoosterType.UNDO to 0,
        BoosterType.HINT to 1,
        BoosterType.SHUFFLE to 1,
        BoosterType.EXTRA_TUBE to 0,
        BoosterType.UNLOCK_KEY to 1,
        BoosterType.COLOR_REVEAL to 1,
        BoosterType.DOUBLE_REWARD to 0
    ),
    val ownedBallSkins: Set<String> = setOf(BallSkin.CLASSIC.id),
    val selectedBallSkin: String = BallSkin.CLASSIC.id,
    val ownedTubeSkins: Set<String> = setOf(TubeSkin.CRYSTAL_CLEAR.id),
    val selectedTubeSkin: String = TubeSkin.CRYSTAL_CLEAR.id,
    val ownedThemes: Set<String> = setOf(ThemePack.COSMIC_NEON.id),
    val selectedTheme: String = ThemePack.COSMIC_NEON.id,
    val ownedParticleSkins: Set<String> = setOf(ParticleSkin.COSMIC_SPARK.id),
    val selectedParticleSkin: String = ParticleSkin.COSMIC_SPARK.id,
    val ownedAvatars: Set<String> = setOf(AvatarOption.COSMIC_KID.id),
    val selectedAvatar: String = AvatarOption.COSMIC_KID.id,
    val ownedFrames: Set<String> = setOf(FrameOption.DEFAULT.id),
    val selectedFrame: String = FrameOption.DEFAULT.id,
    val streakCount: Int = 1,
    val lastDailyClaimDate: String = "",
    val claimedRewardDayIndex: Int = 0,
    val supplyDropDate: String = "",
    val supplyDropCountToday: Int = 0,
    val completedDailyChallenges: Set<String> = emptySet(),
    val completedWeeklyEvents: Set<String> = emptySet(),
    val unlockedAchievements: Set<String> = emptySet(),
    val claimedAchievements: Set<String> = emptySet(),
    val adsRemoved: Boolean = false,
    val processedPurchaseTokens: Set<String> = emptySet(),
    val questDate: String = "",
    val questWinsToday: Int = 0,
    val questTubesToday: Int = 0,
    val questNoUndoWinsToday: Int = 0,
    val claimedDailyQuests: Set<String> = emptySet(),
    val bestComboStreak: Int = 0,
    val stats: PlayerStats = PlayerStats(),
    val settings: GameSettings = GameSettings()
) {
    val totalStars: Int get() = completedLevelStars.values.sum()
    val completedLevelsCount: Int get() = completedLevelStars.size
    val playerLevel: Int get() = RankTitle.playerLevelForXp(xp)
    val rankTitle: RankTitle get() = RankTitle.forXp(xp)
    val xpProgressInLevel: Float get() = (xp % 120) / 120f
}
