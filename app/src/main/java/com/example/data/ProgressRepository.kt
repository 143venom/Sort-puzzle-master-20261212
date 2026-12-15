package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AvatarOption
import com.example.model.BallSkin
import com.example.model.BoosterType
import com.example.model.FrameOption
import com.example.model.GameSettings
import com.example.model.ParticleSkin
import com.example.model.PlayerProgress
import com.example.model.PlayerStats
import com.example.model.ThemePack
import com.example.model.TubeSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "color_sort_master_save")

class ProgressRepository(private val context: Context) {

    private val progressKey = stringPreferencesKey("player_progress_v1")

    val progressFlow: Flow<PlayerProgress> = context.gameDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            val raw = prefs[progressKey]
            if (raw.isNullOrBlank()) {
                PlayerProgress()
            } else {
                deserializeSafe(raw)
            }
        }

    suspend fun saveProgress(progress: PlayerProgress) {
        val serialized = serialize(progress)
        context.gameDataStore.edit { prefs ->
            prefs[progressKey] = serialized
        }
    }

    suspend fun editProgress(transform: (PlayerProgress) -> PlayerProgress): PlayerProgress {
        var updated = PlayerProgress()
        context.gameDataStore.edit { prefs ->
            val raw = prefs[progressKey]
            val current = if (raw.isNullOrBlank()) PlayerProgress() else deserializeSafe(raw)
            updated = transform(current)
            prefs[progressKey] = serialize(updated)
        }
        return updated
    }

    suspend fun resetProgress() {
        val fresh = PlayerProgress()
        saveProgress(fresh)
    }

    private fun serialize(p: PlayerProgress): String {
        val root = JSONObject()
        root.put("schemaVersion", p.schemaVersion)
        root.put("playerName", p.playerName)
        root.put("currentLevel", p.currentLevel)
        root.put("xp", p.xp)
        root.put("coins", p.coins)
        root.put("gems", p.gems)
        root.put("keys", p.keys)
        root.put("selectedBallSkin", p.selectedBallSkin)
        root.put("selectedTubeSkin", p.selectedTubeSkin)
        root.put("selectedTheme", p.selectedTheme)
        root.put("selectedParticleSkin", p.selectedParticleSkin)
        root.put("selectedAvatar", p.selectedAvatar)
        root.put("selectedFrame", p.selectedFrame)
        root.put("streakCount", p.streakCount)
        root.put("lastDailyClaimDate", p.lastDailyClaimDate)
        root.put("claimedRewardDayIndex", p.claimedRewardDayIndex)
        root.put("supplyDropDate", p.supplyDropDate)
        root.put("supplyDropCountToday", p.supplyDropCountToday)

        root.put("completedLevelStars", JSONObject().apply {
            p.completedLevelStars.forEach { (k, v) -> put(k.toString(), v) }
        })
        root.put("bestMovesPerLevel", JSONObject().apply {
            p.bestMovesPerLevel.forEach { (k, v) -> put(k.toString(), v) }
        })
        root.put("bestTimesPerLevel", JSONObject().apply {
            p.bestTimesPerLevel.forEach { (k, v) -> put(k.toString(), v) }
        })
        root.put("boosters", JSONObject().apply {
            p.boosters.forEach { (k, v) -> put(k.name, v) }
        })
        root.put("ownedBallSkins", JSONArray(p.ownedBallSkins.toList()))
        root.put("ownedTubeSkins", JSONArray(p.ownedTubeSkins.toList()))
        root.put("ownedThemes", JSONArray(p.ownedThemes.toList()))
        root.put("ownedParticleSkins", JSONArray(p.ownedParticleSkins.toList()))
        root.put("ownedAvatars", JSONArray(p.ownedAvatars.toList()))
        root.put("ownedFrames", JSONArray(p.ownedFrames.toList()))
        root.put("completedDailyChallenges", JSONArray(p.completedDailyChallenges.toList()))
        root.put("completedWeeklyEvents", JSONArray(p.completedWeeklyEvents.toList()))
        root.put("unlockedAchievements", JSONArray(p.unlockedAchievements.toList()))
        root.put("claimedAchievements", JSONArray(p.claimedAchievements.toList()))
        root.put("adsRemoved", p.adsRemoved)
        root.put("processedPurchaseTokens", JSONArray(p.processedPurchaseTokens.toList()))
        root.put("questDate", p.questDate)
        root.put("questWinsToday", p.questWinsToday)
        root.put("questTubesToday", p.questTubesToday)
        root.put("questNoUndoWinsToday", p.questNoUndoWinsToday)
        root.put("claimedDailyQuests", JSONArray(p.claimedDailyQuests.toList()))
        root.put("bestComboStreak", p.bestComboStreak)

        root.put("stats", JSONObject().apply {
            put("gamesPlayed", p.stats.gamesPlayed)
            put("gamesWon", p.stats.gamesWon)
            put("totalMoves", p.stats.totalMoves)
            put("tubesCompleted", p.stats.tubesCompleted)
            put("perfectWins", p.stats.perfectWins)
            put("noUndoWins", p.stats.noUndoWins)
            put("mysteryRevealed", p.stats.mysteryRevealed)
            put("bossWins", p.stats.bossWins)
            put("fastestWinSeconds", p.stats.fastestWinSeconds ?: -1)
        })

        root.put("settings", JSONObject().apply {
            put("musicEnabled", p.settings.musicEnabled)
            put("sfxEnabled", p.settings.sfxEnabled)
            put("musicVolume", p.settings.musicVolume.toDouble())
            put("sfxVolume", p.settings.sfxVolume.toDouble())
            put("hapticsEnabled", p.settings.hapticsEnabled)
            put("colorBlindMode", p.settings.colorBlindMode)
            put("reducedMotion", p.settings.reducedMotion)
            put("leftHandedLayout", p.settings.leftHandedLayout)
            put("streakRemindersEnabled", p.settings.streakRemindersEnabled)
            put("languageCode", p.settings.languageCode)
        })
        return root.toString()
    }

    private fun deserializeSafe(raw: String): PlayerProgress {
        return try {
            val root = JSONObject(raw)
            val defaults = PlayerProgress()

            fun intMap(key: String): Map<Int, Int> {
                val obj = root.optJSONObject(key) ?: return emptyMap()
                val out = mutableMapOf<Int, Int>()
                obj.keys().forEach { k ->
                    k.toIntOrNull()?.let { lvl -> out[lvl] = obj.optInt(k, 0) }
                }
                return out
            }

            fun stringSet(key: String, fallback: Set<String>): Set<String> {
                val arr = root.optJSONArray(key) ?: return fallback
                val out = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) out.add(v)
                }
                return if (out.isEmpty() && fallback.isNotEmpty()) fallback else out
            }

            val boostersObj = root.optJSONObject("boosters")
            val boostersMap = defaults.boosters.toMutableMap()
            if (boostersObj != null) {
                BoosterType.entries.forEach { b ->
                    if (boostersObj.has(b.name)) {
                        boostersMap[b] = boostersObj.optInt(b.name, boostersMap[b] ?: 0).coerceAtLeast(0)
                    }
                }
            }

            val statsObj = root.optJSONObject("stats")
            val fastest = statsObj?.optInt("fastestWinSeconds", -1)?.takeIf { it >= 0 }
            val stats = if (statsObj != null) {
                PlayerStats(
                    gamesPlayed = statsObj.optInt("gamesPlayed", 0),
                    gamesWon = statsObj.optInt("gamesWon", 0),
                    totalMoves = statsObj.optInt("totalMoves", 0),
                    tubesCompleted = statsObj.optInt("tubesCompleted", 0),
                    perfectWins = statsObj.optInt("perfectWins", 0),
                    noUndoWins = statsObj.optInt("noUndoWins", 0),
                    mysteryRevealed = statsObj.optInt("mysteryRevealed", 0),
                    bossWins = statsObj.optInt("bossWins", 0),
                    fastestWinSeconds = fastest
                )
            } else {
                defaults.stats
            }

            val sObj = root.optJSONObject("settings")
            val settings = if (sObj != null) {
                GameSettings(
                    musicEnabled = sObj.optBoolean("musicEnabled", true),
                    sfxEnabled = sObj.optBoolean("sfxEnabled", true),
                    musicVolume = sObj.optDouble("musicVolume", 0.55).toFloat().coerceIn(0f, 1f),
                    sfxVolume = sObj.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                    hapticsEnabled = sObj.optBoolean("hapticsEnabled", true),
                    colorBlindMode = sObj.optBoolean("colorBlindMode", false),
                    reducedMotion = sObj.optBoolean("reducedMotion", false),
                    leftHandedLayout = sObj.optBoolean("leftHandedLayout", false),
                    streakRemindersEnabled = sObj.optBoolean("streakRemindersEnabled", true),
                    languageCode = sObj.optString("languageCode", "en")
                )
            } else {
                defaults.settings
            }

            PlayerProgress(
                schemaVersion = root.optInt("schemaVersion", 1),
                playerName = root.optString("playerName", defaults.playerName).ifBlank { defaults.playerName },
                currentLevel = root.optInt("currentLevel", 1).coerceIn(1, 5000),
                completedLevelStars = intMap("completedLevelStars"),
                bestMovesPerLevel = intMap("bestMovesPerLevel"),
                bestTimesPerLevel = intMap("bestTimesPerLevel"),
                xp = root.optInt("xp", 0).coerceAtLeast(0),
                coins = root.optInt("coins", defaults.coins).coerceAtLeast(0),
                gems = root.optInt("gems", defaults.gems).coerceAtLeast(0),
                keys = root.optInt("keys", defaults.keys).coerceAtLeast(0),
                boosters = boostersMap,
                ownedBallSkins = stringSet("ownedBallSkins", setOf(BallSkin.CLASSIC.id)),
                selectedBallSkin = root.optString("selectedBallSkin", BallSkin.CLASSIC.id),
                ownedTubeSkins = stringSet("ownedTubeSkins", setOf(TubeSkin.CRYSTAL_CLEAR.id)),
                selectedTubeSkin = root.optString("selectedTubeSkin", TubeSkin.CRYSTAL_CLEAR.id),
                ownedThemes = stringSet("ownedThemes", setOf(ThemePack.COSMIC_NEON.id)),
                selectedTheme = root.optString("selectedTheme", ThemePack.COSMIC_NEON.id),
                ownedParticleSkins = stringSet("ownedParticleSkins", setOf(ParticleSkin.COSMIC_SPARK.id)),
                selectedParticleSkin = root.optString("selectedParticleSkin", ParticleSkin.COSMIC_SPARK.id),
                ownedAvatars = stringSet("ownedAvatars", setOf(AvatarOption.COSMIC_KID.id)),
                selectedAvatar = root.optString("selectedAvatar", AvatarOption.COSMIC_KID.id),
                ownedFrames = stringSet("ownedFrames", setOf(FrameOption.DEFAULT.id)),
                selectedFrame = root.optString("selectedFrame", FrameOption.DEFAULT.id),
                streakCount = root.optInt("streakCount", 1).coerceAtLeast(1),
                lastDailyClaimDate = root.optString("lastDailyClaimDate", ""),
                claimedRewardDayIndex = root.optInt("claimedRewardDayIndex", 0),
                supplyDropDate = root.optString("supplyDropDate", ""),
                supplyDropCountToday = root.optInt("supplyDropCountToday", 0).coerceAtLeast(0),
                completedDailyChallenges = stringSet("completedDailyChallenges", emptySet()),
                completedWeeklyEvents = stringSet("completedWeeklyEvents", emptySet()),
                unlockedAchievements = stringSet("unlockedAchievements", emptySet()),
                claimedAchievements = stringSet("claimedAchievements", emptySet()),
                adsRemoved = root.optBoolean("adsRemoved", false),
                processedPurchaseTokens = stringSet("processedPurchaseTokens", emptySet()),
                questDate = root.optString("questDate", ""),
                questWinsToday = root.optInt("questWinsToday", 0).coerceAtLeast(0),
                questTubesToday = root.optInt("questTubesToday", 0).coerceAtLeast(0),
                questNoUndoWinsToday = root.optInt("questNoUndoWinsToday", 0).coerceAtLeast(0),
                claimedDailyQuests = stringSet("claimedDailyQuests", emptySet()),
                bestComboStreak = root.optInt("bestComboStreak", 0).coerceAtLeast(0),
                stats = stats,
                settings = settings
            )
        } catch (_: Throwable) {
            PlayerProgress()
        }
    }
}
