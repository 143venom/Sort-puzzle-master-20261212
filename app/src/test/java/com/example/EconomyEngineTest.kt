package com.example

import com.example.billing.PlayBillingCatalog
import com.example.engine.CatalogData
import com.example.engine.EconomyEngine
import com.example.model.AvatarOption
import com.example.model.BallSkin
import com.example.model.BoosterType
import com.example.model.FrameOption
import com.example.model.ParticleSkin
import com.example.model.PlayerProgress
import com.example.model.ThemePack
import com.example.model.TubeSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EconomyEngineTest {

    @Test
    fun buyBoosterPack_succeedsAtExactBalanceAndNeverGoesNegative() {
        val start = PlayerProgress(coins = 100)
        val ok = EconomyEngine.buyBoosterPack(start, BoosterType.UNDO, qty = 3, totalCoinCost = 100)
        assertTrue(ok.succeeded)
        assertEquals(0, ok.updated.coins)
        assertEquals((start.boosters[BoosterType.UNDO] ?: 0) + 3, ok.updated.boosters[BoosterType.UNDO])

        val fail = EconomyEngine.buyBoosterPack(ok.updated, BoosterType.HINT, qty = 1, totalCoinCost = 60)
        assertFalse(fail.succeeded)
        assertEquals(0, fail.updated.coins)
        assertEquals(start.boosters[BoosterType.HINT], fail.updated.boosters[BoosterType.HINT])

        val invalid = EconomyEngine.buyBoosterPack(start, BoosterType.UNDO, qty = 0, totalCoinCost = 40)
        assertFalse(invalid.succeeded)
        assertEquals(start, invalid.updated)
    }

    @Test
    fun buyAllBoostersBundle_addsOneOfEveryBooster() {
        val start = PlayerProgress(coins = 500)
        val res = EconomyEngine.buyAllBoostersBundle(start)
        assertTrue(res.succeeded)
        assertEquals(80, res.updated.coins)
        BoosterType.entries.forEach { b ->
            assertEquals((start.boosters[b] ?: 0) + 1, res.updated.boosters[b])
        }

        val second = EconomyEngine.buyAllBoostersBundle(res.updated)
        assertFalse(second.succeeded)
        assertEquals(80, second.updated.coins)
    }

    @Test
    fun currencyExchange_cratesGemsAndKeysWorkBidirectionally() {
        val start = PlayerProgress(coins = 1500, gems = 25, keys = 1)

        // Gem -> Coin/Key Crate
        val crate = EconomyEngine.buyCrateWithGems(start, gemCost = 25, coinsGain = 750, keysGain = 3)
        assertTrue(crate.succeeded)
        assertEquals(0, crate.updated.gems)
        assertEquals(2250, crate.updated.coins)
        assertEquals(4, crate.updated.keys)

        val crateFail = EconomyEngine.buyCrateWithGems(crate.updated, gemCost = 12, coinsGain = 320, keysGain = 1)
        assertFalse(crateFail.succeeded)
        assertEquals(0, crateFail.updated.gems)

        // Coin -> Gem
        val gems = EconomyEngine.buyGemsWithCoins(crate.updated, coinCost = 1000, gemsGain = 40)
        assertTrue(gems.succeeded)
        assertEquals(1250, gems.updated.coins)
        assertEquals(40, gems.updated.gems)

        // Coin -> Key
        val keys = EconomyEngine.buyKeysWithCoins(gems.updated, coinCost = 150, keysGain = 2)
        assertTrue(keys.succeeded)
        assertEquals(1100, keys.updated.coins)
        assertEquals(6, keys.updated.keys)

        // Insufficient checks
        assertFalse(EconomyEngine.buyGemsWithCoins(PlayerProgress(coins = 299), 300, 10).succeeded)
        assertFalse(EconomyEngine.buyKeysWithCoins(PlayerProgress(coins = 149), 150, 2).succeeded)
    }

    @Test
    fun supplyDrop_enforcesDailyCapAndResetsNextDay() {
        var cur = PlayerProgress(coins = 100, gems = 10)
        val day1 = "2026-12-14"
        assertEquals(3, EconomyEngine.remainingSupplyDropsToday(cur, day1))

        repeat(3) { idx ->
            val res = EconomyEngine.claimSupplyDrop(cur, day1)
            assertTrue("Drop ${idx + 1} should succeed", res.succeeded)
            cur = res.updated
            assertEquals(2 - idx, EconomyEngine.remainingSupplyDropsToday(cur, day1))
        }
        assertEquals(100 + 3 * EconomyEngine.SUPPLY_DROP_COINS, cur.coins)
        assertEquals(10 + 3 * EconomyEngine.SUPPLY_DROP_GEMS, cur.gems)

        val blocked = EconomyEngine.claimSupplyDrop(cur, day1)
        assertFalse(blocked.succeeded)
        assertEquals(cur.coins, blocked.updated.coins)

        // Next day resets available drops to 3
        val day2 = "2026-12-15"
        assertEquals(3, EconomyEngine.remainingSupplyDropsToday(cur, day2))
        val day2Res = EconomyEngine.claimSupplyDrop(cur, day2)
        assertTrue(day2Res.succeeded)
        assertEquals(2, EconomyEngine.remainingSupplyDropsToday(day2Res.updated, day2))
    }

    @Test
    fun dailyLoginReward_enforcesOncePerDayAndTracksConsecutiveStreaks() {
        val start = PlayerProgress(coins = 0, gems = 0, keys = 0)

        // Day 1
        val d1 = EconomyEngine.claimDailyLoginReward(start, "2026-12-10")
        assertTrue(d1.succeeded)
        assertEquals(1, d1.updated.streakCount)
        assertEquals(100, d1.updated.coins)
        assertEquals(3, d1.updated.gems)

        // Same day blocked
        val d1Dup = EconomyEngine.claimDailyLoginReward(d1.updated, "2026-12-10")
        assertFalse(d1Dup.succeeded)

        // Consecutive Day 2
        val d2 = EconomyEngine.claimDailyLoginReward(d1.updated, "2026-12-11")
        assertTrue(d2.succeeded)
        assertEquals(2, d2.updated.streakCount)
        assertEquals(250, d2.updated.coins)
        assertEquals(8, d2.updated.gems)

        // Skipped a day -> streak resets to 1, calendar index advances
        val skipped = EconomyEngine.claimDailyLoginReward(d2.updated, "2026-12-13")
        assertTrue(skipped.succeeded)
        assertEquals(1, skipped.updated.streakCount)
        assertEquals(3, skipped.updated.claimedRewardDayIndex)
        assertEquals(1, skipped.updated.keys)

        // 7-day cycle wraps cleanly
        val day7Wrap = EconomyEngine.claimDailyLoginReward(
            PlayerProgress(claimedRewardDayIndex = CatalogData.dailyRewardsCalendar.size, lastDailyClaimDate = "2026-12-12"),
            "2026-12-13"
        )
        assertTrue(day7Wrap.succeeded)
        assertEquals(CatalogData.dailyRewardsCalendar[0].coins + PlayerProgress().coins, day7Wrap.updated.coins)
    }

    @Test
    fun claimAchievementReward_preventsUnmetAndDoubleClaims() {
        val unmet = PlayerProgress()
        assertFalse(EconomyEngine.claimAchievementReward(unmet, "first_sort").succeeded)
        assertFalse(EconomyEngine.claimAchievementReward(unmet, "nonexistent_id").succeeded)

        val met = PlayerProgress(completedLevelStars = mapOf(1 to 3), coins = 100, gems = 5)
        val firstClaim = EconomyEngine.claimAchievementReward(met, "first_sort")
        assertTrue(firstClaim.succeeded)
        assertEquals(180, firstClaim.updated.coins)
        assertEquals(8, firstClaim.updated.gems)
        assertTrue("first_sort" in firstClaim.updated.claimedAchievements)

        val secondClaim = EconomyEngine.claimAchievementReward(firstClaim.updated, "first_sort")
        assertFalse(secondClaim.succeeded)
        assertEquals(180, secondClaim.updated.coins)
    }

    @Test
    fun cosmeticsUnlockAndEquip_handlesCoinsGemsOwnershipAndReEquipFree() {
        val rich = PlayerProgress(coins = 1000, gems = 100)

        // Ball skin (Coins)
        val buyBall = EconomyEngine.selectOrBuyBallSkin(rich, BallSkin.NEON)
        assertTrue(buyBall.succeeded)
        assertEquals(rich.coins - BallSkin.NEON.coinPrice, buyBall.updated.coins)
        assertEquals(BallSkin.NEON.id, buyBall.updated.selectedBallSkin)
        // Re-equip Classic for free, then Neon for free
        val equipClassic = EconomyEngine.selectOrBuyBallSkin(buyBall.updated, BallSkin.CLASSIC)
        assertEquals(buyBall.updated.coins, equipClassic.updated.coins)
        val reEquipNeon = EconomyEngine.selectOrBuyBallSkin(equipClassic.updated, BallSkin.NEON)
        assertEquals(buyBall.updated.coins, reEquipNeon.updated.coins)

        // Tube skin (Coins)
        val buyTube = EconomyEngine.selectOrBuyTubeSkin(rich, TubeSkin.NEON_RIM)
        assertTrue(buyTube.succeeded)
        assertEquals(TubeSkin.NEON_RIM.id, buyTube.updated.selectedTubeSkin)

        // Theme (Gems)
        val buyTheme = EconomyEngine.selectOrBuyTheme(rich, ThemePack.CYBERPUNK)
        assertTrue(buyTheme.succeeded)
        assertEquals(rich.gems - ThemePack.CYBERPUNK.gemPrice, buyTheme.updated.gems)
        assertEquals(ThemePack.CYBERPUNK.id, buyTheme.updated.selectedTheme)

        // Particle (Gems)
        val buyParticle = EconomyEngine.selectOrBuyParticleSkin(rich, ParticleSkin.STARLIGHT)
        assertTrue(buyParticle.succeeded)
        assertEquals(ParticleSkin.STARLIGHT.id, buyParticle.updated.selectedParticleSkin)

        // Avatar & Frame (Gems)
        val buyAvatar = EconomyEngine.selectOrBuyAvatar(rich, AvatarOption.CYBER_CAT)
        assertTrue(buyAvatar.succeeded)
        assertEquals(AvatarOption.CYBER_CAT.id, buyAvatar.updated.selectedAvatar)

        val buyFrame = EconomyEngine.selectOrBuyFrame(rich, FrameOption.NEON_CYAN)
        assertTrue(buyFrame.succeeded)
        assertEquals(FrameOption.NEON_CYAN.id, buyFrame.updated.selectedFrame)

        // Insufficient funds check
        val broke = PlayerProgress(coins = 10, gems = 1)
        assertFalse(EconomyEngine.selectOrBuyBallSkin(broke, BallSkin.FIRE).succeeded)
        assertFalse(EconomyEngine.selectOrBuyTubeSkin(broke, TubeSkin.GOLDEN_FLASK).succeeded)
        assertFalse(EconomyEngine.selectOrBuyTheme(broke, ThemePack.RAINBOW_POP).succeeded)
        assertFalse(EconomyEngine.selectOrBuyParticleSkin(broke, ParticleSkin.DIAMOND_DUST).succeeded)
        assertFalse(EconomyEngine.selectOrBuyAvatar(broke, AvatarOption.ROYAL_CROWN).succeeded)
        assertFalse(EconomyEngine.selectOrBuyFrame(broke, FrameOption.PRISM_AURA).succeeded)
    }

    @Test
    fun inGameSpending_boostersKeysAndDefeatContinueAreAtomic() {
        val start = PlayerProgress(coins = 120, keys = 1, boosters = mapOf(BoosterType.COLOR_REVEAL to 1))

        // Owned booster decrements and records mysteryRevealed
        val useOwned = EconomyEngine.consumeBoosterOrCoins(
            start,
            BoosterType.COLOR_REVEAL,
            paidWithCoins = false,
            extraMysteryRevealed = 4
        )
        assertTrue(useOwned.succeeded)
        assertEquals(0, useOwned.updated.boosters[BoosterType.COLOR_REVEAL])
        assertEquals(120, useOwned.updated.coins)
        assertEquals(4, useOwned.updated.stats.mysteryRevealed)

        // Second owned call with 0 stock fails safely
        val emptyOwned = EconomyEngine.consumeBoosterOrCoins(useOwned.updated, BoosterType.COLOR_REVEAL, paidWithCoins = false)
        assertFalse(emptyOwned.succeeded)

        // Paid booster deducts coins
        val buyUse = EconomyEngine.consumeBoosterOrCoins(useOwned.updated, BoosterType.SHUFFLE, paidWithCoins = true)
        assertTrue(buyUse.succeeded)
        assertEquals(120 - BoosterType.SHUFFLE.coinPrice, buyUse.updated.coins)

        // Defeat continue requires 80 coins (now at 30 coins -> fails)
        val continueFail = EconomyEngine.continueAfterDefeat(buyUse.updated)
        assertFalse(continueFail.succeeded)
        assertEquals(30, continueFail.updated.coins)

        val continueOk = EconomyEngine.continueAfterDefeat(start)
        assertTrue(continueOk.succeeded)
        assertEquals(40, continueOk.updated.coins)

        // Key unlock tube
        val keyOk = EconomyEngine.consumeKeyForLockedTube(start)
        assertTrue(keyOk.succeeded)
        assertEquals(0, keyOk.updated.keys)
        val keyFail = EconomyEngine.consumeKeyForLockedTube(keyOk.updated)
        assertFalse(keyFail.succeeded)
    }

    @Test
    fun iapGranting_setsAdFreeRestoresSafelyAndDeduplicatesTokens() {
        val base = PlayerProgress(coins = 100, gems = 10, keys = 1)

        val removeAds = EconomyEngine.grantIapProduct(
            base,
            PlayBillingCatalog.SKU_REMOVE_ADS,
            purchaseToken = "tok_remove_1",
            isRestore = false
        )
        assertTrue(removeAds.succeeded)
        assertTrue(removeAds.updated.adsRemoved)
        assertEquals(350, removeAds.updated.coins)
        assertEquals(25, removeAds.updated.gems)

        // Duplicate restore with same token must not re-grant coins/gems
        val dupRestore = EconomyEngine.grantIapProduct(
            removeAds.updated,
            PlayBillingCatalog.SKU_REMOVE_ADS,
            purchaseToken = "tok_remove_1",
            isRestore = true
        )
        assertFalse(dupRestore.succeeded)
        assertEquals(350, dupRestore.updated.coins)

        // Consumable starter bundle with quantity = 2
        val starter = EconomyEngine.grantIapProduct(
            removeAds.updated,
            PlayBillingCatalog.SKU_STARTER_BUNDLE,
            purchaseToken = "tok_starter_1",
            quantity = 2
        )
        assertTrue(starter.succeeded)
        assertEquals(2350, starter.updated.coins)
        assertEquals(115, starter.updated.gems)
        assertEquals(7, starter.updated.keys)

        // Same consumable token ignored
        val dupStarter = EconomyEngine.grantIapProduct(
            starter.updated,
            PlayBillingCatalog.SKU_STARTER_BUNDLE,
            purchaseToken = "tok_starter_1",
            quantity = 2
        )
        assertFalse(dupStarter.succeeded)
        assertEquals(2350, dupStarter.updated.coins)
    }

    @Test
    fun dailyQuests_trackProgressPreventDoubleClaimAndResetNextDay() {
        val day1 = "2026-12-14"
        var p = PlayerProgress(coins = 0, gems = 0, xp = 0)
        p = EconomyEngine.recordDailyQuestProgress(p, day1, winsDelta = 2, tubesDelta = 5, noUndoWinsDelta = 2)

        // wins quest target is 3 -> blocked at 2
        assertFalse(EconomyEngine.claimDailyQuestReward(p, "daily_wins_3", day1).succeeded)

        // noUndo quest target is 2 -> ready
        val claimedNoUndo = EconomyEngine.claimDailyQuestReward(p, "daily_noundo_2", day1)
        assertTrue(claimedNoUndo.succeeded)
        assertEquals(200, claimedNoUndo.updated.coins)
        assertEquals(10, claimedNoUndo.updated.gems)
        assertEquals(80, claimedNoUndo.updated.xp)

        // Double claim blocked
        assertFalse(EconomyEngine.claimDailyQuestReward(claimedNoUndo.updated, "daily_noundo_2", day1).succeeded)

        // Next day resets counters & claimed set
        val day2 = "2026-12-15"
        val resetDay2 = EconomyEngine.recordDailyQuestProgress(claimedNoUndo.updated, day2, winsDelta = 1)
        assertEquals(1, resetDay2.questWinsToday)
        assertEquals(0, resetDay2.questTubesToday)
        assertTrue(resetDay2.claimedDailyQuests.isEmpty())
    }
}
