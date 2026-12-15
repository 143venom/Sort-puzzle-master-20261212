package com.example.ads

enum class AdNetwork(val wireKey: String, val displayName: String) {
    ADMOB("admob", "AdMob"),
    FACEBOOK("facebook", "Meta Audience Network"),
    UNITY("unity", "Unity Ads");

    companion object {
        fun fromWireKey(raw: String?): AdNetwork? {
            val cleaned = raw?.trim()?.lowercase() ?: return null
            return when (cleaned) {
                "admob", "google", "google_admob" -> ADMOB
                "facebook", "meta", "fan", "audience_network" -> FACEBOOK
                "unity", "unity_ads", "unityads" -> UNITY
                else -> null
            }
        }
    }
}

enum class BannerStyle(val wireKey: String) {
    ADAPTIVE("adaptive"),
    FIXED("fixed"),
    INLINE("inline");

    companion object {
        fun fromWireKey(raw: String?): BannerStyle {
            return when (raw?.trim()?.lowercase()) {
                "fixed", "standard" -> FIXED
                "inline", "adaptive_inline" -> INLINE
                else -> ADAPTIVE
            }
        }
    }
}

data class AdMobUnitIds(
    val bannerId: String = "",
    val adaptiveBannerId: String = "",
    val nativeId: String = "",
    val interstitialId: String = "",
    val rewardedId: String = ""
) {
    fun hasAnyBanner(): Boolean = bannerId.isNotBlank() || adaptiveBannerId.isNotBlank()
}

data class FacebookUnitIds(
    val bannerId: String = "",
    val nativeId: String = "",
    val interstitialId: String = "",
    val rewardedId: String = ""
)

data class UnityUnitIds(
    val gameId: String = "",
    val testMode: Boolean = true,
    val bannerId: String = "",
    val interstitialId: String = "",
    val rewardedId: String = ""
)

data class AdRemoteConfig(
    val adsEnabled: Boolean = true,
    val bannerEnabled: Boolean = true,
    val bannerMode: BannerStyle = BannerStyle.ADAPTIVE,
    val nativeEnabled: Boolean = true,
    val interstitialEnabled: Boolean = true,
    val rewardedEnabled: Boolean = true,
    val waterfallOrder: List<AdNetwork> = listOf(AdNetwork.ADMOB, AdNetwork.FACEBOOK, AdNetwork.UNITY),
    val interstitialEveryNLevels: Int = 2,
    val interstitialCooldownSeconds: Int = 45,
    val interstitialMinLevel: Int = 2,
    val interstitialMaxPerSession: Int = 0,
    val admob: AdMobUnitIds = AdMobUnitIds(),
    val facebook: FacebookUnitIds = FacebookUnitIds(),
    val unity: UnityUnitIds = UnityUnitIds(),
    val loadedFromFirebase: Boolean = false,
    val lastSyncedAtMs: Long = 0L
) {
    fun toJsonString(): String {
        val orderJson = waterfallOrder.joinToString(",") { "\"${escapeJson(it.wireKey)}\"" }
        return buildString {
            append('{')
            append("\"ads_enabled\":").append(adsEnabled).append(',')
            append("\"banner_enabled\":").append(bannerEnabled).append(',')
            append("\"banner_mode\":\"").append(escapeJson(bannerMode.wireKey)).append("\",")
            append("\"native_enabled\":").append(nativeEnabled).append(',')
            append("\"interstitial_enabled\":").append(interstitialEnabled).append(',')
            append("\"rewarded_enabled\":").append(rewardedEnabled).append(',')
            append("\"waterfall_order\":[").append(orderJson).append("],")
            append("\"interstitial_every_n_levels\":").append(interstitialEveryNLevels).append(',')
            append("\"interstitial_cooldown_sec\":").append(interstitialCooldownSeconds).append(',')
            append("\"interstitial_min_level\":").append(interstitialMinLevel).append(',')
            append("\"interstitial_max_per_session\":").append(interstitialMaxPerSession).append(',')
            append("\"loaded_from_firebase\":").append(loadedFromFirebase).append(',')
            append("\"last_synced_at_ms\":").append(lastSyncedAtMs).append(',')
            append("\"admob\":{")
            append("\"banner_id\":\"").append(escapeJson(admob.bannerId)).append("\",")
            append("\"adaptive_banner_id\":\"").append(escapeJson(admob.adaptiveBannerId)).append("\",")
            append("\"native_id\":\"").append(escapeJson(admob.nativeId)).append("\",")
            append("\"interstitial_id\":\"").append(escapeJson(admob.interstitialId)).append("\",")
            append("\"rewarded_id\":\"").append(escapeJson(admob.rewardedId)).append("\"},")
            append("\"facebook\":{")
            append("\"banner_id\":\"").append(escapeJson(facebook.bannerId)).append("\",")
            append("\"native_id\":\"").append(escapeJson(facebook.nativeId)).append("\",")
            append("\"interstitial_id\":\"").append(escapeJson(facebook.interstitialId)).append("\",")
            append("\"rewarded_id\":\"").append(escapeJson(facebook.rewardedId)).append("\"},")
            append("\"unity\":{")
            append("\"game_id\":\"").append(escapeJson(unity.gameId)).append("\",")
            append("\"test_mode\":").append(unity.testMode).append(',')
            append("\"banner_id\":\"").append(escapeJson(unity.bannerId)).append("\",")
            append("\"interstitial_id\":\"").append(escapeJson(unity.interstitialId)).append("\",")
            append("\"rewarded_id\":\"").append(escapeJson(unity.rewardedId)).append("\"}")
            append('}')
        }
    }

    companion object {
        fun fromJsonString(raw: String): AdRemoteConfig {
            if (raw.isBlank()) return AdRemoteConfig()
            return runCatching {
                val map = MiniJsonParser(raw).parseObject() ?: return AdRemoteConfig()
                val parsed = fromMap(map, nowMs = 0L)
                parsed.copy(
                    loadedFromFirebase = map["loaded_from_firebase"] as? Boolean ?: false,
                    lastSyncedAtMs = (map["last_synced_at_ms"] as? Number)?.toLong() ?: 0L
                )
            }.getOrDefault(AdRemoteConfig())
        }

        fun fromMap(map: Map<*, *>, nowMs: Long = System.currentTimeMillis()): AdRemoteConfig {
            fun boolVal(source: Map<*, *>, vararg keys: String, default: Boolean): Boolean {
                for (k in keys) {
                    val v = source[k] ?: continue
                    when (v) {
                        is Boolean -> return v
                        is String -> return v.equals("true", ignoreCase = true)
                    }
                }
                return default
            }

            fun intVal(source: Map<*, *>, vararg keys: String, default: Int): Int {
                for (k in keys) {
                    val v = source[k] ?: continue
                    when (v) {
                        is Number -> return v.toInt()
                        is String -> v.toIntOrNull()?.let { return it }
                    }
                }
                return default
            }

            fun strVal(source: Map<*, *>?, vararg keys: String, default: String = ""): String {
                if (source == null) return default
                for (k in keys) {
                    val v = source[k] as? String
                    if (!v.isNullOrBlank()) return v.trim()
                }
                return default
            }

            val rawOrder = map["waterfall_order"] ?: map["waterfallOrder"]
            val parsedOrder = buildList {
                when (rawOrder) {
                    is List<*> -> rawOrder.forEach { item ->
                        AdNetwork.fromWireKey(item?.toString())?.let { if (it !in this) add(it) }
                    }
                    is Map<*, *> -> rawOrder.entries
                        .sortedBy { it.key.toString().toIntOrNull() ?: Int.MAX_VALUE }
                        .forEach { entry ->
                            AdNetwork.fromWireKey(entry.value?.toString())?.let { if (it !in this) add(it) }
                        }
                    is String -> rawOrder.split(",").forEach { part ->
                        AdNetwork.fromWireKey(part)?.let { if (it !in this) add(it) }
                    }
                }
                // Respect primary_network if specified
                val primary = AdNetwork.fromWireKey((map["primary_network"] ?: map["primaryNetwork"])?.toString())
                if (primary != null && primary !in this) {
                    add(0, primary)
                }
            }.ifEmpty { listOf(AdNetwork.ADMOB, AdNetwork.FACEBOOK, AdNetwork.UNITY) }

            val admobMap = (map["admob"] as? Map<*, *>)
            val fbMap = (map["facebook"] ?: map["meta"]) as? Map<*, *>
            val unityMap = (map["unity"] ?: map["unity_ads"]) as? Map<*, *>

            return AdRemoteConfig(
                adsEnabled = boolVal(map, "ads_enabled", "adsEnabled", default = true),
                bannerEnabled = boolVal(map, "banner_enabled", "bannerEnabled", default = true),
                bannerMode = BannerStyle.fromWireKey(strVal(map, "banner_mode", "bannerMode", default = "adaptive")),
                nativeEnabled = boolVal(map, "native_enabled", "nativeEnabled", default = true),
                interstitialEnabled = boolVal(map, "interstitial_enabled", "interstitialEnabled", default = true),
                rewardedEnabled = boolVal(map, "rewarded_enabled", "rewardedEnabled", default = true),
                waterfallOrder = parsedOrder,
                interstitialEveryNLevels = intVal(
                    map,
                    "interstitial_every_n_levels",
                    "interstitialEveryNLevels",
                    "interstitial_count",
                    "interstitialCount",
                    "interstitial_level_count",
                    "interstitial_frequency",
                    default = 2
                ).coerceIn(1, 20),
                interstitialCooldownSeconds = intVal(
                    map,
                    "interstitial_cooldown_sec",
                    "interstitialCooldownSeconds",
                    "interstitial_cooldown",
                    default = 45
                ).coerceIn(15, 600),
                interstitialMinLevel = intVal(
                    map,
                    "interstitial_min_level",
                    "interstitialMinLevel",
                    default = 2
                ).coerceIn(1, 50),
                interstitialMaxPerSession = intVal(
                    map,
                    "interstitial_max_per_session",
                    "interstitialMaxPerSession",
                    "interstitial_session_cap",
                    "interstitial_limit",
                    default = 0
                ).coerceIn(0, 100),
                admob = AdMobUnitIds(
                    bannerId = strVal(admobMap, "banner_id", "bannerId", "banner_fixed_id"),
                    adaptiveBannerId = strVal(admobMap, "adaptive_banner_id", "adaptiveBannerId", "banner_adaptive_id", "inline_banner_id"),
                    nativeId = strVal(admobMap, "native_id", "nativeId"),
                    interstitialId = strVal(admobMap, "interstitial_id", "interstitialId"),
                    rewardedId = strVal(admobMap, "rewarded_id", "rewardedId")
                ),
                facebook = FacebookUnitIds(
                    bannerId = strVal(fbMap, "banner_id", "bannerId"),
                    nativeId = strVal(fbMap, "native_id", "nativeId"),
                    interstitialId = strVal(fbMap, "interstitial_id", "interstitialId"),
                    rewardedId = strVal(fbMap, "rewarded_id", "rewardedId")
                ),
                unity = UnityUnitIds(
                    gameId = strVal(unityMap, "game_id", "gameId"),
                    testMode = if (unityMap != null) boolVal(unityMap, "test_mode", "testMode", default = true) else true,
                    bannerId = strVal(unityMap, "banner_id", "bannerId"),
                    interstitialId = strVal(unityMap, "interstitial_id", "interstitialId"),
                    rewardedId = strVal(unityMap, "rewarded_id", "rewardedId")
                ),
                loadedFromFirebase = true,
                lastSyncedAtMs = nowMs
            )
        }
    }
}

private fun escapeJson(value: String): String = buildString(value.length) {
    for (ch in value) {
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(ch)
        }
    }
}

private class MiniJsonParser(private val src: String) {
    private var pos = 0

    fun parseObject(): Map<String, Any?>? {
        skipWs()
        if (peek() != '{') return null
        pos++
        val map = linkedMapOf<String, Any?>()
        skipWs()
        if (peek() == '}') {
            pos++
            return map
        }
        while (pos < src.length) {
            skipWs()
            val key = parseString() ?: return null
            skipWs()
            if (peek() != ':') return null
            pos++
            val value = parseValue()
            map[key] = value
            skipWs()
            when (peek()) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> return null
            }
        }
        return null
    }

    private fun parseValue(): Any? {
        skipWs()
        return when (peek()) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> if (src.startsWith("true", pos)) { pos += 4; true } else null
            'f' -> if (src.startsWith("false", pos)) { pos += 5; false } else null
            'n' -> if (src.startsWith("null", pos)) { pos += 4; null } else null
            else -> parseNumber()
        }
    }

    private fun parseArray(): List<Any?>? {
        if (peek() != '[') return null
        pos++
        val list = mutableListOf<Any?>()
        skipWs()
        if (peek() == ']') {
            pos++
            return list
        }
        while (pos < src.length) {
            list.add(parseValue())
            skipWs()
            when (peek()) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> return null
            }
        }
        return null
    }

    private fun parseString(): String? {
        if (peek() != '"') return null
        pos++
        val sb = StringBuilder()
        while (pos < src.length) {
            val c = src[pos++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= src.length) return null
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) return null
                            val hex = src.substring(pos, pos + 4).toIntOrNull(16) ?: return null
                            sb.append(hex.toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(c)
            }
        }
        return null
    }

    private fun parseNumber(): Number? {
        val start = pos
        if (peek() == '-') pos++
        while (pos < src.length && src[pos].isDigit()) pos++
        var isFloat = false
        if (peek() == '.') {
            isFloat = true
            pos++
            while (pos < src.length && src[pos].isDigit()) pos++
        }
        if (pos == start) return null
        val token = src.substring(start, pos)
        return if (isFloat) token.toDoubleOrNull() else token.toLongOrNull()
    }

    private fun skipWs() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'
}

