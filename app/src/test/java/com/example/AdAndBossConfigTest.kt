package com.example

import com.example.ads.AdMediationManager
import com.example.ads.AdMobUnitIds
import com.example.ads.AdNetwork
import com.example.ads.AdRemoteConfig
import com.example.ads.BannerStyle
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
    fun adRemoteConfig_hasNoHardcodedSampleUnitsAndParsesAllFiveRtdbUnitsAccurately() {
        val defaultEmpty = AdRemoteConfig()
        assertEquals(AdMobUnitIds(), defaultEmpty.admob)
        assertFalse(defaultEmpty.admob.hasAnyBanner())
        assertEquals("", defaultEmpty.admob.bannerId)
        assertEquals("", defaultEmpty.admob.adaptiveBannerId)
        assertEquals("", defaultEmpty.admob.nativeId)
        assertEquals("", defaultEmpty.admob.interstitialId)
        assertEquals("", defaultEmpty.admob.rewardedId)

        val rtdbPayload = mapOf(
            "ads_enabled" to true,
            "banner_enabled" to true,
            "banner_mode" to "adaptive",
            "native_enabled" to true,
            "interstitial_enabled" to true,
            "rewarded_enabled" to true,
            "primary_network" to "admob",
            "waterfall_order" to listOf("facebook", "unity"),
            "interstitial_every_n_levels" to 3,
            "interstitial_cooldown_sec" to 60,
            "admob" to mapOf(
                "banner_id" to "ca-app-pub-3940256099942544/6300978111",
                "adaptive_banner_id" to "ca-app-pub-3940256099942544/9214589741",
                "native_id" to "ca-app-pub-3940256099942544/2247696110",
                "interstitial_id" to "ca-app-pub-3940256099942544/1033173712",
                "rewarded_id" to "ca-app-pub-3940256099942544/5224354917"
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
        assertTrue(parsed.nativeEnabled)
        assertEquals(BannerStyle.ADAPTIVE, parsed.bannerMode)
        assertEquals(listOf(AdNetwork.ADMOB, AdNetwork.FACEBOOK, AdNetwork.UNITY), parsed.waterfallOrder)
        assertEquals(3, parsed.interstitialEveryNLevels)
        assertEquals(60, parsed.interstitialCooldownSeconds)
        assertEquals("ca-app-pub-3940256099942544/6300978111", parsed.admob.bannerId)
        assertEquals("ca-app-pub-3940256099942544/9214589741", parsed.admob.adaptiveBannerId)
        assertEquals("ca-app-pub-3940256099942544/2247696110", parsed.admob.nativeId)
        assertEquals("ca-app-pub-3940256099942544/1033173712", parsed.admob.interstitialId)
        assertEquals("ca-app-pub-3940256099942544/5224354917", parsed.admob.rewardedId)
        assertEquals("fb_rew_1", parsed.facebook.rewardedId)
        assertEquals("5551234", parsed.unity.gameId)
        assertFalse(parsed.unity.testMode)

        val serialized = parsed.toJsonString()
        val roundTripped = AdRemoteConfig.fromJsonString(serialized)
        assertEquals(parsed.waterfallOrder, roundTripped.waterfallOrder)
        assertEquals(parsed.bannerMode, roundTripped.bannerMode)
        assertEquals(parsed.admob, roundTripped.admob)
        assertEquals(parsed.facebook, roundTripped.facebook)
        assertEquals(parsed.unity, roundTripped.unity)
        assertEquals(parsed.interstitialEveryNLevels, roundTripped.interstitialEveryNLevels)
        assertEquals(parsed.interstitialCooldownSeconds, roundTripped.interstitialCooldownSeconds)
    }

    @Test
    fun adRemoteConfig_clampsOutOfBoundsCadenceAndDefaultsWithoutSampleIds() {
        val extreme = AdRemoteConfig.fromMap(
            mapOf(
                "banner_mode" to "fixed",
                "interstitial_every_n_levels" to 0,
                "interstitial_cooldown_sec" to 2,
                "interstitial_min_level" to 0,
                "interstitial_max_per_session" to -4
            )
        )
        assertEquals(BannerStyle.FIXED, extreme.bannerMode)
        assertEquals(1, extreme.interstitialEveryNLevels)
        assertEquals(15, extreme.interstitialCooldownSeconds)
        assertEquals(1, extreme.interstitialMinLevel)
        assertEquals(0, extreme.interstitialMaxPerSession)
        assertEquals("", extreme.admob.bannerId)
        assertEquals("", extreme.admob.adaptiveBannerId)
        assertEquals(listOf(AdNetwork.ADMOB, AdNetwork.FACEBOOK, AdNetwork.UNITY), extreme.waterfallOrder)
    }

    @Test
    fun interstitialCountAndSessionCap_controlledByFirebaseRtdb() {
        val rtdb = AdRemoteConfig.fromMap(
            mapOf(
                "interstitial_enabled" to true,
                "interstitial_count" to 3,
                "interstitial_cooldown_sec" to 30,
                "interstitial_min_level" to 4,
                "interstitial_max_per_session" to 2
            )
        )
        assertEquals(3, rtdb.interstitialEveryNLevels)
        assertEquals(30, rtdb.interstitialCooldownSeconds)
        assertEquals(4, rtdb.interstitialMinLevel)
        assertEquals(2, rtdb.interstitialMaxPerSession)

        // Round-trip preserves interstitial_min_level and interstitial_max_per_session
        val roundTripped = AdRemoteConfig.fromJsonString(rtdb.toJsonString())
        assertEquals(3, roundTripped.interstitialEveryNLevels)
        assertEquals(4, roundTripped.interstitialMinLevel)
        assertEquals(2, roundTripped.interstitialMaxPerSession)

        // Level below min level (3 < 4) -> blocked
        assertFalse(
            AdMediationManager.shouldShowInterstitialNow(
                cfg = rtdb,
                completedLevel = 3,
                isBossOrChallenge = false,
                nowMs = 100_000L,
                lastShownAtMs = 0L,
                levelsCompletedSinceLast = 3,
                shownThisSession = 0
            )
        )
        // Only 2 levels completed since last (< 3 count) -> blocked
        assertFalse(
            AdMediationManager.shouldShowInterstitialNow(
                cfg = rtdb,
                completedLevel = 5,
                isBossOrChallenge = false,
                nowMs = 100_000L,
                lastShownAtMs = 0L,
                levelsCompletedSinceLast = 2,
                shownThisSession = 0
            )
        )
        // Meets level 4+, count 3, cooldown passed, under session cap -> allowed
        assertTrue(
            AdMediationManager.shouldShowInterstitialNow(
                cfg = rtdb,
                completedLevel = 5,
                isBossOrChallenge = false,
                nowMs = 100_000L,
                lastShownAtMs = 50_000L,
                levelsCompletedSinceLast = 3,
                shownThisSession = 1
            )
        )
        // Session cap reached (2 >= 2) -> blocked
        assertFalse(
            AdMediationManager.shouldShowInterstitialNow(
                cfg = rtdb,
                completedLevel = 8,
                isBossOrChallenge = true,
                nowMs = 200_000L,
                lastShownAtMs = 50_000L,
                levelsCompletedSinceLast = 3,
                shownThisSession = 2
            )
        )
    }
}
