package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Cosmic Neon Palette
val CosmicDeepBg = Color(0xFF0E0524)
val CosmicMidBg = Color(0xFF1D0C47)
val CosmicNebulaViolet = Color(0xFF3A1378)
val CosmicCardSurface = Color(0xCC241154)
val CosmicCardBorder = Color(0x669E7BFF)

val NeonBlue = Color(0xFF28B8FF)
val ElectricCyan = Color(0xFF00F0FF)
val NeonMagenta = Color(0xFFE935FF)
val HotPink = Color(0xFFFF3E9D)
val EmeraldNeon = Color(0xFF1BE47E)
val EmeraldDark = Color(0xFF0CA252)
val GoldBright = Color(0xFFFFD84D)
val GoldAmber = Color(0xFFFF9500)
val OrangeVibrant = Color(0xFFFF6B1A)
val PurpleButtonTop = Color(0xFF8B3DFF)
val PurpleButtonBottom = Color(0xFF4C15A8)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFD5C8FF)
val TextMuted = Color(0xFF9C88D9)

// M3 Baseline tokens kept compatible
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650A4)
val PurpleGrey40 = Color(0xFF625B71)
val Pink40 = Color(0xFF7D5260)

data class GameThemePalette(
    val id: String,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val nebulaGlow1: Color,
    val nebulaGlow2: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val buttonGoldStart: Color,
    val buttonGoldEnd: Color,
    val playStart: Color,
    val playEnd: Color
)

object GamePalettes {
    val CosmicNeon = GameThemePalette(
        id = "cosmic_neon",
        bgTop = Color(0xFF0D0422),
        bgMid = Color(0xFF210B4F),
        bgBottom = Color(0xFF130633),
        nebulaGlow1 = Color(0xFF7B2FFF),
        nebulaGlow2 = Color(0xFF00D4FF),
        cardBg = Color(0xCC231052),
        cardBorder = Color(0x779D73FF),
        accentPrimary = ElectricCyan,
        accentSecondary = NeonMagenta,
        buttonGoldStart = GoldBright,
        buttonGoldEnd = OrangeVibrant,
        playStart = Color(0xFF39F38A),
        playEnd = Color(0xFF0EA656)
    )

    val CandyDream = GameThemePalette(
        id = "candy_dream",
        bgTop = Color(0xFF280C3E),
        bgMid = Color(0xFF561B6E),
        bgBottom = Color(0xFF2E1248),
        nebulaGlow1 = Color(0xFFFF5EC4),
        nebulaGlow2 = Color(0xFF5CE1E6),
        cardBg = Color(0xCC41155B),
        cardBorder = Color(0x77FF88D1),
        accentPrimary = Color(0xFFFF7AD9),
        accentSecondary = Color(0xFF64F4DF),
        buttonGoldStart = Color(0xFFFFDF6B),
        buttonGoldEnd = Color(0xFFFF7B9C),
        playStart = Color(0xFFFF6AC1),
        playEnd = Color(0xFFD92693)
    )

    val Cyberpunk = GameThemePalette(
        id = "cyberpunk",
        bgTop = Color(0xFF070917),
        bgMid = Color(0xFF101935),
        bgBottom = Color(0xFF090B1A),
        nebulaGlow1 = Color(0xFFFF007F),
        nebulaGlow2 = Color(0xFF00F6FF),
        cardBg = Color(0xCC111A38),
        cardBorder = Color(0x8800F6FF),
        accentPrimary = Color(0xFF00F6FF),
        accentSecondary = Color(0xFFFF2A85),
        buttonGoldStart = Color(0xFFFFE600),
        buttonGoldEnd = Color(0xFFFF7300),
        playStart = Color(0xFF00F6FF),
        playEnd = Color(0xFF0088FF)
    )

    val Aurora = GameThemePalette(
        id = "aurora",
        bgTop = Color(0xFF071B26),
        bgMid = Color(0xFF103344),
        bgBottom = Color(0xFF15123B),
        nebulaGlow1 = Color(0xFF1EF5A6),
        nebulaGlow2 = Color(0xFF8B4DFF),
        cardBg = Color(0xCC102B3D),
        cardBorder = Color(0x7736F9B8),
        accentPrimary = Color(0xFF36F9B8),
        accentSecondary = Color(0xFF9F6BFF),
        buttonGoldStart = Color(0xFFFFDF59),
        buttonGoldEnd = Color(0xFFFF9838),
        playStart = Color(0xFF28F0A8),
        playEnd = Color(0xFF0B9E75)
    )

    val GoldenLuxe = GameThemePalette(
        id = "golden_luxe",
        bgTop = Color(0xFF120D08),
        bgMid = Color(0xFF261A0E),
        bgBottom = Color(0xFF160F1D),
        nebulaGlow1 = Color(0xFFFFB830),
        nebulaGlow2 = Color(0xFF9B4DFF),
        cardBg = Color(0xCC261B12),
        cardBorder = Color(0x88FFD257),
        accentPrimary = Color(0xFFFFD257),
        accentSecondary = Color(0xFFFF8C24),
        buttonGoldStart = Color(0xFFFFE787),
        buttonGoldEnd = Color(0xFFD98200),
        playStart = Color(0xFFFFCE45),
        playEnd = Color(0xFFE07D00)
    )

    val OceanDream = GameThemePalette(
        id = "ocean_dream",
        bgTop = Color(0xFF04142E),
        bgMid = Color(0xFF092E5C),
        bgBottom = Color(0xFF061B3D),
        nebulaGlow1 = Color(0xFF00D4FF),
        nebulaGlow2 = Color(0xFF2EFFB5),
        cardBg = Color(0xCC0A284F),
        cardBorder = Color(0x7740D9FF),
        accentPrimary = Color(0xFF40D9FF),
        accentSecondary = Color(0xFF33FFB8),
        buttonGoldStart = Color(0xFFFFDF60),
        buttonGoldEnd = Color(0xFFFF8F1F),
        playStart = Color(0xFF1FE4B5),
        playEnd = Color(0xFF0B8A9E)
    )

    val RainbowPop = GameThemePalette(
        id = "rainbow_pop",
        bgTop = Color(0xFF18083B),
        bgMid = Color(0xFF34126B),
        bgBottom = Color(0xFF1B104A),
        nebulaGlow1 = Color(0xFFFF4D9E),
        nebulaGlow2 = Color(0xFF3CEFFF),
        cardBg = Color(0xCC2A125C),
        cardBorder = Color(0x88FF9EFF),
        accentPrimary = Color(0xFFFFEC47),
        accentSecondary = Color(0xFF3CEFFF),
        buttonGoldStart = Color(0xFFFFDF4D),
        buttonGoldEnd = Color(0xFFFF5E84),
        playStart = Color(0xFF46F068),
        playEnd = Color(0xFF12A854)
    )

    fun byId(id: String): GameThemePalette = when (id) {
        CandyDream.id -> CandyDream
        Cyberpunk.id -> Cyberpunk
        Aurora.id -> Aurora
        GoldenLuxe.id -> GoldenLuxe
        OceanDream.id -> OceanDream
        RainbowPop.id -> RainbowPop
        else -> CosmicNeon
    }
}
