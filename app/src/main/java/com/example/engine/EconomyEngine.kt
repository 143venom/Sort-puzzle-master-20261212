package com.example.engine

import com.example.audio.SoundEffect
import com.example.model.AvatarOption
import com.example.model.BallSkin
import com.example.model.BoosterType
import com.example.model.FrameOption
import com.example.model.ParticleSkin
import com.example.model.PlayerProgress
import com.example.model.ThemePack
import com.example.model.TubeSkin
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class EconomyOutcome(
    val updated: PlayerProgress,
    val succeeded: Boolean,
    val banner: String? = null,
    val sounds: List<SoundEffect> = emptyList()
)

object EconomyEngine {
    const val DAILY_SUPPLY_DROP_LIMIT = 3
    const val SUPPLY_DROP_COINS = 120
    const val SUPPLY_DROP_GEMS = 5
    const val DEFEAT_CONTINUE_COST = 80
    const val MASTER_BUNDLE_COIN_COST = 420

    fun remainingSupplyDropsToday(progress: PlayerProgress, todayKey: String): Int {
        val used = if (progress.supplyDropDate == todayKey) progress.supplyDropCountToday.coerceAtLeast(0) else 0
        return (DAILY_SUPPLY_DROP_LIMIT - used).coerceIn(0, DAILY_SUPPLY_DROP_LIMIT)
    }

    fun buyBoosterPack(
        progress: PlayerProgress,
        type: BoosterType,
        qty: Int,
        totalCoinCost: Int
    ): EconomyOutcome {
        if (qty <= 0 || totalCoinCost < 0) {
            return EconomyOutcome(progress, succeeded = false)
        }
        if (progress.coins < totalCoinCost) {
            return EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Not enough Coins! ($totalCoinCost needed)",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
        val map = progress.boosters.toMutableMap()
        map[type] = (map[type] ?: 0) + qty
        return EconomyOutcome(
            updated = progress.copy(coins = progress.coins - totalCoinCost, boosters = map),
            succeeded = true,
            banner = "Purchased +$qty ${type.title}!",
            sounds = listOf(SoundEffect.COIN)
        )
    }

    fun buyAllBoostersBundle(
        progress: PlayerProgress,
        totalCoinCost: Int = MASTER_BUNDLE_COIN_COST
    ): EconomyOutcome {
        if (totalCoinCost < 0) return EconomyOutcome(progress, succeeded = false)
        if (progress.coins < totalCoinCost) {
            return EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Not enough Coins! ($totalCoinCost needed)",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
        val map = progress.boosters.toMutableMap()
        BoosterType.entries.forEach { b ->
            map[b] = (map[b] ?: 0) + 1
        }
        return EconomyOutcome(
            updated = progress.copy(coins = progress.coins - totalCoinCost, boosters = map),
            succeeded = true,
            banner = "Master Bundle Unlocked: +1 of All 7 Boosters!",
            sounds = listOf(SoundEffect.CHEST_OPEN, SoundEffect.COIN)
        )
    }

    fun buyCrateWithGems(
        progress: PlayerProgress,
        gemCost: Int,
        coinsGain: Int,
        keysGain: Int
    ): EconomyOutcome {
        if (gemCost <= 0 || coinsGain < 0 || keysGain < 0) {
            return EconomyOutcome(progress, succeeded = false)
        }
        if (progress.gems < gemCost) {
            return EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Not enough Gems! ($gemCost needed)",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
        return EconomyOutcome(
            updated = progress.copy(
                gems = progress.gems - gemCost,
                coins = progress.coins + coinsGain,
                keys = progress.keys + keysGain
            ),
            succeeded = true,
            banner = "Crate Opened: +$coinsGain Coins, +$keysGain Key${if (keysGain == 1) "" else "s"}!",
            sounds = listOf(SoundEffect.CHEST_OPEN)
        )
    }

    fun buyGemsWithCoins(
        progress: PlayerProgress,
        coinCost: Int,
        gemsGain: Int
    ): EconomyOutcome {
        if (coinCost <= 0 || gemsGain <= 0) return EconomyOutcome(progress, succeeded = false)
        if (progress.coins < coinCost) {
            return EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Not enough Coins! ($coinCost needed)",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
        return EconomyOutcome(
            updated = progress.copy(
                coins = progress.coins - coinCost,
                gems = progress.gems + gemsGain
            ),
            succeeded = true,
            banner = "Exchanged: +$gemsGain Gems!",
            sounds = listOf(SoundEffect.GEM)
        )
    }

    fun buyKeysWithCoins(
        progress: PlayerProgress,
        coinCost: Int,
        keysGain: Int
    ): EconomyOutcome {
        if (coinCost <= 0 || keysGain <= 0) return EconomyOutcome(progress, succeeded = false)
        if (progress.coins < coinCost) {
            return EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Not enough Coins! ($coinCost needed)",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
        return EconomyOutcome(
            updated = progress.copy(
                coins = progress.coins - coinCost,
                keys = progress.keys + keysGain
            ),
            succeeded = true,
            banner = "Purchased +$keysGain Unlock Key${if (keysGain == 1) "" else "s"}!",
            sounds = listOf(SoundEffect.UNLOCK)
        )
    }

    fun claimSupplyDrop(progress: PlayerProgress, todayKey: String): EconomyOutcome {
        val remaining = remainingSupplyDropsToday(progress, todayKey)
        if (remaining <= 0) {
            return EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Daily supply drops claimed! Refreshes tomorrow.",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
        val currentUsed = if (progress.supplyDropDate == todayKey) progress.supplyDropCountToday.coerceAtLeast(0) else 0
        val newRemaining = DAILY_SUPPLY_DROP_LIMIT - (currentUsed + 1)
        return EconomyOutcome(
            updated = progress.copy(
                coins = progress.coins + SUPPLY_DROP_COINS,
                gems = progress.gems + SUPPLY_DROP_GEMS,
                supplyDropDate = todayKey,
                supplyDropCountToday = currentUsed + 1
            ),
            succeeded = true,
            banner = "Supply Drop: +$SUPPLY_DROP_COINS Coins & +$SUPPLY_DROP_GEMS Gems ($newRemaining left today)",
            sounds = listOf(SoundEffect.GEM)
        )
    }

    fun claimDailyLoginReward(progress: PlayerProgress, todayKey: String): EconomyOutcome {
        if (progress.lastDailyClaimDate == todayKey) {
            return EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Today's reward already claimed!",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
        val dayIdx = progress.claimedRewardDayIndex % CatalogData.dailyRewardsCalendar.size
        val reward = CatalogData.dailyRewardsCalendar[dayIdx]
        val nextStreak = when {
            progress.lastDailyClaimDate.isEmpty() -> 1
            isPreviousDay(progress.lastDailyClaimDate, todayKey) -> progress.streakCount + 1
            else -> 1
        }
        return EconomyOutcome(
            updated = progress.copy(
                coins = progress.coins + reward.coins,
                gems = progress.gems + reward.gems,
                keys = progress.keys + reward.keys,
                streakCount = nextStreak,
                lastDailyClaimDate = todayKey,
                claimedRewardDayIndex = progress.claimedRewardDayIndex + 1
            ),
            succeeded = true,
            banner = "Day ${reward.day} Claimed: +${reward.coins} Coins, +${reward.gems} Gems!",
            sounds = listOf(SoundEffect.CHEST_OPEN, SoundEffect.COIN)
        )
    }

    fun claimAchievementReward(progress: PlayerProgress, id: String): EconomyOutcome {
        val def = CatalogData.achievements.firstOrNull { it.id == id }
            ?: return EconomyOutcome(progress, succeeded = false)
        val prog = CatalogData.achievementProgress(def, progress)
        if (prog < def.target || id in progress.claimedAchievements) {
            return EconomyOutcome(progress, succeeded = false)
        }
        return EconomyOutcome(
            updated = progress.copy(
                coins = progress.coins + def.coinReward,
                gems = progress.gems + def.gemReward,
                unlockedAchievements = progress.unlockedAchievements + id,
                claimedAchievements = progress.claimedAchievements + id
            ),
            succeeded = true,
            banner = "Claimed ${def.title}: +${def.coinReward} Coins, +${def.gemReward} Gems!",
            sounds = listOf(SoundEffect.ACHIEVEMENT)
        )
    }

    fun selectOrBuyBallSkin(progress: PlayerProgress, skin: BallSkin): EconomyOutcome {
        return when {
            skin.id in progress.ownedBallSkins -> EconomyOutcome(
                updated = progress.copy(selectedBallSkin = skin.id),
                succeeded = true,
                sounds = listOf(SoundEffect.CLICK)
            )
            progress.coins >= skin.coinPrice -> EconomyOutcome(
                updated = progress.copy(
                    coins = progress.coins - skin.coinPrice,
                    ownedBallSkins = progress.ownedBallSkins + skin.id,
                    selectedBallSkin = skin.id
                ),
                succeeded = true,
                banner = "Unlocked & Equipped ${skin.title}!",
                sounds = listOf(SoundEffect.UNLOCK)
            )
            else -> EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Need ${skin.coinPrice} Coins for ${skin.title}!",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
    }

    fun selectOrBuyTubeSkin(progress: PlayerProgress, skin: TubeSkin): EconomyOutcome {
        return when {
            skin.id in progress.ownedTubeSkins -> EconomyOutcome(
                updated = progress.copy(selectedTubeSkin = skin.id),
                succeeded = true,
                sounds = listOf(SoundEffect.CLICK)
            )
            progress.coins >= skin.coinPrice -> EconomyOutcome(
                updated = progress.copy(
                    coins = progress.coins - skin.coinPrice,
                    ownedTubeSkins = progress.ownedTubeSkins + skin.id,
                    selectedTubeSkin = skin.id
                ),
                succeeded = true,
                banner = "Unlocked & Equipped ${skin.title}!",
                sounds = listOf(SoundEffect.UNLOCK)
            )
            else -> EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Need ${skin.coinPrice} Coins for ${skin.title}!",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
    }

    fun selectOrBuyTheme(progress: PlayerProgress, theme: ThemePack): EconomyOutcome {
        return when {
            theme.id in progress.ownedThemes -> EconomyOutcome(
                updated = progress.copy(selectedTheme = theme.id),
                succeeded = true,
                sounds = listOf(SoundEffect.CLICK)
            )
            progress.gems >= theme.gemPrice -> EconomyOutcome(
                updated = progress.copy(
                    gems = progress.gems - theme.gemPrice,
                    ownedThemes = progress.ownedThemes + theme.id,
                    selectedTheme = theme.id
                ),
                succeeded = true,
                banner = "Theme ${theme.title} Activated!",
                sounds = listOf(SoundEffect.UNLOCK)
            )
            else -> EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Need ${theme.gemPrice} Gems for ${theme.title}!",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
    }

    fun selectOrBuyParticleSkin(progress: PlayerProgress, skin: ParticleSkin): EconomyOutcome {
        return when {
            skin.id in progress.ownedParticleSkins -> EconomyOutcome(
                updated = progress.copy(selectedParticleSkin = skin.id),
                succeeded = true,
                sounds = listOf(SoundEffect.CLICK)
            )
            progress.gems >= skin.gemPrice -> EconomyOutcome(
                updated = progress.copy(
                    gems = progress.gems - skin.gemPrice,
                    ownedParticleSkins = progress.ownedParticleSkins + skin.id,
                    selectedParticleSkin = skin.id
                ),
                succeeded = true,
                banner = "Unlocked ${skin.title}!",
                sounds = listOf(SoundEffect.UNLOCK)
            )
            else -> EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Need ${skin.gemPrice} Gems for ${skin.title}!",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
    }

    fun selectOrBuyAvatar(progress: PlayerProgress, avatar: AvatarOption): EconomyOutcome {
        return when {
            avatar.id in progress.ownedAvatars -> EconomyOutcome(
                updated = progress.copy(selectedAvatar = avatar.id),
                succeeded = true,
                sounds = listOf(SoundEffect.CLICK)
            )
            progress.gems >= avatar.gemPrice -> EconomyOutcome(
                updated = progress.copy(
                    gems = progress.gems - avatar.gemPrice,
                    ownedAvatars = progress.ownedAvatars + avatar.id,
                    selectedAvatar = avatar.id
                ),
                succeeded = true,
                banner = "Unlocked ${avatar.label}!",
                sounds = listOf(SoundEffect.UNLOCK)
            )
            else -> EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Need ${avatar.gemPrice} Gems!",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
    }

    fun selectOrBuyFrame(progress: PlayerProgress, frame: FrameOption): EconomyOutcome {
        return when {
            frame.id in progress.ownedFrames -> EconomyOutcome(
                updated = progress.copy(selectedFrame = frame.id),
                succeeded = true,
                sounds = listOf(SoundEffect.CLICK)
            )
            progress.gems >= frame.gemPrice -> EconomyOutcome(
                updated = progress.copy(
                    gems = progress.gems - frame.gemPrice,
                    ownedFrames = progress.ownedFrames + frame.id,
                    selectedFrame = frame.id
                ),
                succeeded = true,
                banner = "Unlocked ${frame.title} Frame!",
                sounds = listOf(SoundEffect.UNLOCK)
            )
            else -> EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Need ${frame.gemPrice} Gems!",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
    }

    fun continueAfterDefeat(progress: PlayerProgress, cost: Int = DEFEAT_CONTINUE_COST): EconomyOutcome {
        if (cost <= 0 || progress.coins < cost) {
            return EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Need $cost Coins to continue!",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
        return EconomyOutcome(
            updated = progress.copy(coins = progress.coins - cost),
            succeeded = true,
            sounds = listOf(SoundEffect.BOOSTER)
        )
    }

    fun consumeBoosterOrCoins(
        progress: PlayerProgress,
        type: BoosterType,
        paidWithCoins: Boolean,
        extraMysteryRevealed: Int = 0
    ): EconomyOutcome {
        val revealedDelta = extraMysteryRevealed.coerceAtLeast(0)
        return if (paidWithCoins) {
            if (progress.coins < type.coinPrice) {
                EconomyOutcome(
                    updated = progress,
                    succeeded = false,
                    banner = "Not enough Coins (${type.coinPrice} needed)!",
                    sounds = listOf(SoundEffect.INVALID_MOVE)
                )
            } else {
                EconomyOutcome(
                    updated = progress.copy(
                        coins = progress.coins - type.coinPrice,
                        stats = if (revealedDelta > 0) {
                            progress.stats.copy(mysteryRevealed = progress.stats.mysteryRevealed + revealedDelta)
                        } else progress.stats
                    ),
                    succeeded = true
                )
            }
        } else {
            val currentCount = progress.boosters[type] ?: 0
            if (currentCount <= 0) {
                EconomyOutcome(
                    updated = progress,
                    succeeded = false,
                    banner = "No ${type.title} boosters left!",
                    sounds = listOf(SoundEffect.INVALID_MOVE)
                )
            } else {
                val map = progress.boosters.toMutableMap()
                map[type] = currentCount - 1
                EconomyOutcome(
                    updated = progress.copy(
                        boosters = map,
                        stats = if (revealedDelta > 0) {
                            progress.stats.copy(mysteryRevealed = progress.stats.mysteryRevealed + revealedDelta)
                        } else progress.stats
                    ),
                    succeeded = true
                )
            }
        }
    }

    fun consumeKeyForLockedTube(progress: PlayerProgress): EconomyOutcome {
        if (progress.keys <= 0) {
            return EconomyOutcome(
                updated = progress,
                succeeded = false,
                banner = "Locked! Complete a tube or use an Unlock Key.",
                sounds = listOf(SoundEffect.INVALID_MOVE)
            )
        }
        return EconomyOutcome(
            updated = progress.copy(keys = progress.keys - 1),
            succeeded = true,
            sounds = listOf(SoundEffect.UNLOCK)
        )
    }

    private fun isPreviousDay(prevKey: String, todayKey: String): Boolean {
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val prevDate = fmt.parse(prevKey) ?: return false
            val todayDate = fmt.parse(todayKey) ?: return false
            val cal = Calendar.getInstance().apply {
                time = prevDate
                add(Calendar.DAY_OF_YEAR, 1)
            }
            fmt.format(cal.time) == fmt.format(todayDate)
        }.getOrDefault(false)
    }
}
