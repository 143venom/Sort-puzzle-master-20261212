package com.example.engine

import com.example.model.AchievementDef
import com.example.model.LeaderboardEntry
import com.example.model.PlayerProgress

data class DailyRewardDay(
    val day: Int,
    val title: String,
    val coins: Int,
    val gems: Int,
    val keys: Int = 0
)

data class BossChallengeDef(
    val index: Int,
    val title: String,
    val mappedCampaignLevel: Int,
    val requiredCompletedLevels: Int
)

data class DailyQuestDef(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val coinReward: Int,
    val gemReward: Int,
    val xpReward: Int
)

object CatalogData {

    val bossChallenges = listOf(
        BossChallengeDef(1, "Boss #1 • Lv.25", mappedCampaignLevel = 25, requiredCompletedLevels = 24),
        BossChallengeDef(2, "Boss #2 • Lv.50", mappedCampaignLevel = 50, requiredCompletedLevels = 49),
        BossChallengeDef(3, "Boss #3 • Lv.100", mappedCampaignLevel = 100, requiredCompletedLevels = 99),
        BossChallengeDef(4, "Boss #4 • Lv.150", mappedCampaignLevel = 150, requiredCompletedLevels = 149)
    )

    fun isBossUnlocked(bossIndex: Int, progress: PlayerProgress): Boolean {
        val def = bossChallenges.firstOrNull { it.index == bossIndex } ?: return false
        return progress.completedLevelsCount >= def.requiredCompletedLevels &&
            progress.currentLevel >= def.mappedCampaignLevel
    }

    fun bossUnlockRequirementMessage(bossIndex: Int, progress: PlayerProgress): String {
        val def = bossChallenges.firstOrNull { it.index == bossIndex }
            ?: return "Complete required campaign levels to unlock this Boss!"
        val remaining = (def.requiredCompletedLevels - progress.completedLevelsCount).coerceAtLeast(1)
        return "Complete $remaining more level${if (remaining == 1) "" else "s"} (reach Lv.${def.mappedCampaignLevel}) to unlock Boss #${def.index}!"
    }

    val dailyRewardsCalendar = listOf(
        DailyRewardDay(1, "Cosmic Starter", coins = 100, gems = 3),
        DailyRewardDay(2, "Nebula Spark", coins = 150, gems = 5),
        DailyRewardDay(3, "Key Vault", coins = 200, gems = 5, keys = 1),
        DailyRewardDay(4, "Prism Surge", coins = 275, gems = 8),
        DailyRewardDay(5, "Starlight Cache", coins = 350, gems = 10, keys = 1),
        DailyRewardDay(6, "Galaxy Boost", coins = 450, gems = 15),
        DailyRewardDay(7, "Royal Jackpot", coins = 800, gems = 30, keys = 2)
    )

    val achievements = listOf(
        AchievementDef("first_sort", "First Sort", "Complete your very first level.", 1, 80, 3),
        AchievementDef("perfect_sorting", "Perfect Sorting", "Earn 3 stars on 10 different levels.", 10, 150, 8),
        AchievementDef("levels_100", "100 Levels Completed", "Complete 100 levels across any tier.", 100, 500, 20),
        AchievementDef("levels_500", "500 Levels Completed", "Complete 500 levels in the cosmic map.", 500, 1200, 50),
        AchievementDef("levels_1000", "1,000 Levels Completed", "Complete 1,000 levels of sorting mastery.", 1000, 2500, 100),
        AchievementDef("no_undo_master", "No Undo Master", "Win 15 levels without using Undo.", 15, 220, 12),
        AchievementDef("speed_sorter", "Speed Sorter", "Win any level in under 20 seconds.", 1, 140, 6),
        AchievementDef("daily_streak_master", "Daily Streak Master", "Maintain a 7-day login streak.", 7, 300, 18),
        AchievementDef("mystery_solver", "Mystery Solver", "Reveal 25 hidden mystery balls.", 25, 200, 10),
        AchievementDef("legendary_sorter", "Legendary Sorter", "Reach the Legendary Sorter rank.", 1, 1500, 75),
        AchievementDef("boss_slayer", "Boss Crusher", "Defeat 5 special Boss Puzzles.", 5, 450, 25),
        AchievementDef("collector_elite", "Color Lab Collector", "Unlock 4 custom skins or themes.", 4, 250, 15)
    )

    fun achievementProgress(def: AchievementDef, p: PlayerProgress): Int {
        return when (def.id) {
            "first_sort" -> p.completedLevelsCount.coerceAtMost(1)
            "perfect_sorting" -> p.completedLevelStars.values.count { it >= 3 }.coerceAtMost(def.target)
            "levels_100" -> p.completedLevelsCount.coerceAtMost(def.target)
            "levels_500" -> p.completedLevelsCount.coerceAtMost(def.target)
            "levels_1000" -> p.completedLevelsCount.coerceAtMost(def.target)
            "no_undo_master" -> p.stats.noUndoWins.coerceAtMost(def.target)
            "speed_sorter" -> if ((p.stats.fastestWinSeconds ?: 999) <= 20) 1 else 0
            "daily_streak_master" -> p.streakCount.coerceAtMost(def.target)
            "mystery_solver" -> p.stats.mysteryRevealed.coerceAtMost(def.target)
            "legendary_sorter" -> if (p.xp >= 16500) 1 else 0
            "boss_slayer" -> p.stats.bossWins.coerceAtMost(def.target)
            "collector_elite" -> (p.ownedBallSkins.size + p.ownedTubeSkins.size + p.ownedThemes.size + p.ownedParticleSkins.size - 4)
                .coerceAtLeast(0).coerceAtMost(def.target)
            else -> 0
        }
    }

    /**
     * Local offline circuit leaderboard clearly labeled in UI,
     * structured cleanly so a future online backend can drop in seamlessly.
     */
    fun buildLocalDemoLeaderboard(player: PlayerProgress): List<LeaderboardEntry> {
        val demoRivals = listOf(
            LeaderboardEntry(0, "NovaAria", "🦊", "Color Sorting Champion", 4280, 1540),
            LeaderboardEntry(0, "CyberZed", "🤖", "Legendary Sorter", 2910, 1020),
            LeaderboardEntry(0, "StarlightKai", "🧙", "Master Sorter", 1845, 640),
            LeaderboardEntry(0, "NeonVivi", "🐱", "Puzzle Expert", 960, 340),
            LeaderboardEntry(0, "PrismLeo", "🧑‍🚀", "Sorting Wizard", 420, 155),
            LeaderboardEntry(0, "OrbitMina", "👑", "Puzzle Enthusiast", 120, 44),
            LeaderboardEntry(0, "CometSam", "🦊", "Skilled Beginner", 24, 9)
        )
        val playerAvatar = com.example.model.AvatarOption.entries
            .firstOrNull { it.id == player.selectedAvatar }?.emoji ?: "🧑‍🚀"
        val playerEntry = LeaderboardEntry(
            rank = 0,
            name = "${player.playerName} (You)",
            avatarEmoji = playerAvatar,
            rankTitle = player.rankTitle.title,
            stars = player.totalStars,
            level = player.currentLevel,
            isPlayer = true
        )
        return (demoRivals + playerEntry)
            .sortedWith(compareByDescending<LeaderboardEntry> { it.stars }.thenByDescending { it.level })
            .mapIndexed { idx, item -> item.copy(rank = idx + 1) }
    }

    val dailyQuests = listOf(
        DailyQuestDef("daily_wins_3", "Daily Sprinter", "Win 3 levels today.", target = 3, coinReward = 140, gemReward = 6, xpReward = 50),
        DailyQuestDef("daily_tubes_12", "Glass Master", "Complete 12 color tubes today.", target = 12, coinReward = 160, gemReward = 8, xpReward = 60),
        DailyQuestDef("daily_noundo_2", "Pure Precision", "Win 2 levels without Undo today.", target = 2, coinReward = 200, gemReward = 10, xpReward = 80)
    )

    fun dailyQuestProgress(def: DailyQuestDef, progress: PlayerProgress, todayKey: String): Int {
        if (progress.questDate != todayKey) return 0
        return when (def.id) {
            "daily_wins_3" -> progress.questWinsToday.coerceAtMost(def.target)
            "daily_tubes_12" -> progress.questTubesToday.coerceAtMost(def.target)
            "daily_noundo_2" -> progress.questNoUndoWinsToday.coerceAtMost(def.target)
            else -> 0
        }
    }
}
