package com.example

import com.example.ads.AdMobUnitIds
import com.example.ads.AdNetwork
import com.example.ads.AdRemoteConfig
import com.example.engine.CatalogData
import com.example.engine.EconomyEngine
import com.example.model.BallSkin
import com.example.model.BoosterType
import com.example.model.ParticleSkin
import com.example.model.PlayerProgress
import com.example.model.ThemePack
import com.example.model.TubeSkin
import com.example.ui.theme.GamePalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdAndBossConfigTest {

    @Test
    fun bossArena_enforcesRequiredCampaignCompletion() {
        val fresh = PlayerProgress()
        for (boss in CatalogData.bossChallenges) {
            assertFalse("Boss #${boss.index} should start locked", CatalogData.isBossUnlocked(boss.index, fresh))
        }
        assertFalse(CatalogData.isBossUnlocked(99, fresh))

        // Partial progress (23 completed levels, reached Lv.24) still locked for Boss #1
        val almostStars = (1..23).associateWith { 3 }
        val almost = PlayerProgress(currentLevel = 24, completedLevelStars = almostStars)
        assertFalse(CatalogData.isBossUnlocked(1, almost))
        val msg = CatalogData.bossUnlockRequirementMessage(1, almost)
        assertTrue(msg.contains("1 more level") && msg.contains("Lv.25"))

        // Completing 24 levels and reaching Lv.25 unlocks Boss #1, while Boss #2 remains locked
        val boss1Ready = PlayerProgress(
            currentLevel = 25,
            completedLevelStars = (1..24).associateWith { 2 }
        )
        assertTrue(CatalogData.isBossUnlocked(1, boss1Ready))
        assertFalse(CatalogData.isBossUnlocked(2, boss1Ready))

        // Completing 149 levels unlocks all 4 Boss Arena challenges
        val allReady = PlayerProgress(
            currentLevel = 150,
            completedLevelStars = (1..149).associateWith { 3 }
        )
        for (boss in CatalogData.bossChallenges) {
            assertTrue("Boss #${boss.index} should be unlocked", CatalogData.isBossUnlocked(boss.index, allReady))
        }
    }

    @Test
    fun starterBoosters_giveZeroUndoAndExtraTubeSoAdOrCoinFlowTriggersAfterFreeUndo() {
        val starter = PlayerProgress()
        assertEquals(0, starter.boosters[BoosterType.UNDO])
        assertEquals(0, starter.boosters[BoosterType.EXTRA_TUBE])
        assertEquals(0, starter.boosters[BoosterType.DOUBLE_REWARD])
        assertEquals(1, starter.boosters[BoosterType.HINT])
        assertEquals(1, starter.boosters[BoosterType.SHUFFLE])
    }

    @Test
    fun cosmeticCatalog_hasExpectedCountsUniqueIdsAndValidEconomyTransitions() {
        assertEquals(16, BallSkin.entries.size)
        assertEquals(12, TubeSkin.entries.size)
        assertEquals(14, ThemePack.entries.size)
        assertEquals(10, ParticleSkin.entries.size)

        assertEquals(BallSkin.entries.size, BallSkin.entries.map { it.id }.toSet().size)
        assertEquals(TubeSkin.entries.size, TubeSkin.entries.map { it.id }.toSet().size)
        assertEquals(ThemePack.entries.size, ThemePack.entries.map { it.id }.toSet().size)
        assertEquals(ParticleSkin.entries.size, ParticleSkin.entries.map { it.id }.toSet().size)

        BallSkin.entries.forEach { assertTrue(it.coinPrice >= 0 && it.gemPrice >= 0) }
        TubeSkin.entries.forEach { assertTrue(it.coinPrice >= 0 && it.gemPrice >= 0) }
        ThemePack.entries.forEach { pack ->
            assertTrue(pack.coinPrice >= 0 && pack.gemPrice >= 0)
            assertEquals(pack.id, GamePalettes.byId(pack.id).id)
        }
        ParticleSkin.entries.forEach { assertTrue(it.coinPrice >= 0 && it.gemPrice >= 0) }

        val rich = PlayerProgress(coins = 5000, gems = 500)
        val ballRes = EconomyEngine.selectOrBuyBallSkin(rich, BallSkin.BLACK_HOLE)
        assertTrue(ballRes.succeeded)
        assertEquals(BallSkin.BLACK_HOLE.id, ballRes.updated.selectedBallSkin)
        assertTrue(BallSkin.BLACK_HOLE.id in ballRes.updated.ownedBallSkins)

        val tubeRes = EconomyEngine.selectOrBuyTubeSkin(ballRes.updated, TubeSkin.PLASMA_COIL)
        assertTrue(tubeRes.succeeded)
        assertEquals(TubeSkin.PLASMA_COIL.id, tubeRes.updated.selectedTubeSkin)

        val themeRes = EconomyEngine.selectOrBuyTheme(tubeRes.updated, ThemePack.PRISMATIC_NOVA)
        assertTrue(themeRes.succeeded)
        assertEquals(ThemePack.PRISMATIC_NOVA.id, themeRes.updated.selectedTheme)

        val fxRes = EconomyEngine.selectOrBuyParticleSkin(themeRes.updated, ParticleSkin.SUPERNOVA)
        assertTrue(fxRes.succeeded)
        assertEquals(ParticleSkin.SUPERNOVA.id, fxRes.updated.selectedParticleSkin)
    }

    @Test
    fun adRemoteConfig_parsesFirebaseMapAndJsonRoundTripAccurately() {
        val rtdbPayload = mapOf(
            "ads_enabled" to true,
            "banner_enabled" to true,
            "native_enabled" to false,
            "interstitial_enabled" to true,
            "rewarded_enabled" to true,
            "primary_network" to "unity",
            "waterfall_order" to listOf("facebook", "admob"),
            "interstitial_every_n_levels" to 3,
            "interstitial_cooldown_sec" to 60,
            "admob" to mapOf(
                "banner_id" to "ca-app-pub-111/banner",
                "native_id" to "ca-app-pub-111/native",
                "interstitial_id" to "ca-app-pub-111/interstitial",
                "rewarded_id" to "ca-app-pub-111/rewarded"
            ),
            "facebook" to mapOf(
                "banner_id" to "fb_banner_1",
                "native_id" to "fb_native_1",
                "interstitial_id" to "fb_inter_1",
                "rewarded_id" to "fb_rew_1"
            ),
            "unity" to mapOf(
                "game_id" to "5551234",
                "test_mode" to false,
                "banner_id" to "Unity_Banner",
                "interstitial_id" to "Unity_Inter",
                "rewarded_id" to "Unity_Reward"
            )
        )

        val parsed = AdRemoteConfig.fromMap(rtdbPayload, nowMs = 123456L)
        assertTrue(parsed.loadedFromFirebase)
        assertTrue(parsed.adsEnabled)
        assertFalse(parsed.nativeEnabled)
        assertEquals(listOf(AdNetwork.UNITY, AdNetwork.FACEBOOK, AdNetwork.ADMOB), parsed.waterfallOrder)
        assertEquals(3, parsed.interstitialEveryNLevels)
        assertEquals(60, parsed.interstitialCooldownSeconds)
        assertEquals("ca-app-pub-111/banner", parsed.admob.bannerId)
        assertEquals("fb_rewarded" to "fb_rew_1", "fb_rewarded" to parsed.facebook.rewardedId)
        assertEquals("5551234", parsed.unity.gameId)
        assertFalse(parsed.unity.testMode)

        val serialized = parsed.toJsonString()
        val roundTripped = AdRemoteConfig.fromJsonString(serialized)
        assertEquals(parsed.waterfallOrder, roundTripped.waterfallOrder)
        assertEquals(parsed.admob, roundTripped.admob)
        assertEquals(parsed.facebook, roundTripped.facebook)
        assertEquals(parsed.unity, roundTripped.unity)
        assertEquals(parsed.interstitialEveryNLevels, roundTripped.interstitialEveryNLevels)
        assertEquals(parsed.interstitialCooldownSeconds, roundTripped.interstitialCooldownSeconds)
    }

    @Test
    fun adRemoteConfig_clampsOutOfBoundsCadenceAndDefaultsSafely() {
        val extreme = AdRemoteConfig.fromMap(
            mapOf(
                "interstitial_every_n_levels" to 0,
                "interstitial_cooldown_sec" to 2
            )
        )
        assertEquals(1, extreme.interstitialEveryNLevels)
        assertEquals(15, extreme.interstitialCooldownSeconds)
        assertEquals(AdMobUnitIds.DEFAULT_TEST_BANNER, extreme.admob.bannerId)
        assertEquals(listOf(AdNetwork.ADMOB, AdNetwork.FACEBOOK, AdNetwork.UNITY), extreme.waterfallOrder)
    }
}
