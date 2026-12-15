package com.example.model

import androidx.compose.ui.graphics.Color

enum class BallColor(
    val displayName: String,
    val symbol: String,
    val highlight: Color,
    val primary: Color,
    val shadow: Color,
    val glow: Color
) {
    RUBY(
        displayName = "Ruby Red",
        symbol = "★",
        highlight = Color(0xFFFF9AA2),
        primary = Color(0xFFFF2E55),
        shadow = Color(0xFF8C0924),
        glow = Color(0x88FF2E55)
    ),
    SAPPHIRE(
        displayName = "Neon Blue",
        symbol = "●",
        highlight = Color(0xFF8BE2FF),
        primary = Color(0xFF1098FF),
        shadow = Color(0xFF06398C),
        glow = Color(0x881098FF)
    ),
    EMERALD(
        displayName = "Emerald",
        symbol = "▲",
        highlight = Color(0xFF93FFC3),
        primary = Color(0xFF14E06B),
        shadow = Color(0xFF06632B),
        glow = Color(0x8814E06B)
    ),
    GOLD(
        displayName = "Solar Gold",
        symbol = "◆",
        highlight = Color(0xFFFFF49C),
        primary = Color(0xFFFFCC00),
        shadow = Color(0xFF996200),
        glow = Color(0x88FFCC00)
    ),
    AMETHYST(
        displayName = "Electric Violet",
        symbol = "■",
        highlight = Color(0xFFE0A3FF),
        primary = Color(0xFF9C27FF),
        shadow = Color(0xFF42068A),
        glow = Color(0x889C27FF)
    ),
    CYAN(
        displayName = "Aqua Cyan",
        symbol = "◈",
        highlight = Color(0xFFA8FFFF),
        primary = Color(0xFF00E5FF),
        shadow = Color(0xFF006480),
        glow = Color(0x8800E5FF)
    ),
    MAGENTA(
        displayName = "Cosmic Pink",
        symbol = "♥",
        highlight = Color(0xFFFFA8E2),
        primary = Color(0xFFFF38B8),
        shadow = Color(0xFF850B5B),
        glow = Color(0x88FF38B8)
    ),
    TANGERINE(
        displayName = "Blaze Orange",
        symbol = "✚",
        highlight = Color(0xFFFFC18A),
        primary = Color(0xFFFF6D1A),
        shadow = Color(0xFF8F2D00),
        glow = Color(0x88FF6D1A)
    ),
    TURQUOISE(
        displayName = "Turquoise",
        symbol = "✦",
        highlight = Color(0xFFA0FFE9),
        primary = Color(0xFF00D6B0),
        shadow = Color(0xFF005C4E),
        glow = Color(0x8800D6B0)
    ),
    LIME(
        displayName = "Hyper Lime",
        symbol = "⬟",
        highlight = Color(0xFFDFFF94),
        primary = Color(0xFF9EF01A),
        shadow = Color(0xFF3E6900),
        glow = Color(0x889EF01A)
    ),
    CRIMSON(
        displayName = "Crimson Berry",
        symbol = "✿",
        highlight = Color(0xFFFF9EC0),
        primary = Color(0xFFD91E63),
        shadow = Color(0xFF66062B),
        glow = Color(0x88D91E63)
    ),
    INDIGO(
        displayName = "Deep Indigo",
        symbol = "☾",
        highlight = Color(0xFFB3BAFF),
        primary = Color(0xFF536DFE),
        shadow = Color(0xFF16227D),
        glow = Color(0x88536DFE)
    )
}

data class BallItem(
    val id: Long,
    val color: BallColor,
    val isMystery: Boolean = false,
    val isFrozen: Boolean = false
)

data class TubeState(
    val id: Int,
    val capacity: Int = 4,
    val balls: List<BallItem> = emptyList(),
    val isLocked: Boolean = false,
    val isBonusTube: Boolean = false
) {
    val isEmpty: Boolean get() = balls.isEmpty()
    val isFull: Boolean get() = balls.size >= capacity
    val topBall: BallItem? get() = balls.lastOrNull()
    val isCompleted: Boolean
        get() = !isLocked && balls.size == capacity && balls.all { it.color == balls.first().color && !it.isMystery && !it.isFrozen }
}

enum class DifficultyTier(
    val title: String,
    val shortTab: String,
    val minLevel: Int,
    val maxLevel: Int,
    val accentHex: Long
) {
    NOVICE("Novice Sorter", "Easy", 1, 50, 0xFF1BE47E),
    SKILLED_BEGINNER("Skilled Beginner", "Easy", 51, 150, 0xFF28B8FF),
    BEGINNER_NO_MORE("Beginner No More", "Medium", 151, 300, 0xFF00E5FF),
    PUZZLE_ENTHUSIAST("Puzzle Enthusiast", "Medium", 301, 600, 0xFF9C27FF),
    SORTING_RESEARCHER("Sorting Researcher", "Hard", 601, 1000, 0xFFFF6D1A),
    PUZZLE_SOLVER("Puzzle Solver", "Hard", 1001, 1500, 0xFFFF38B8),
    SORTING_WIZARD("Sorting Wizard", "Hard", 1501, 2000, 0xFFFFCC00),
    PUZZLE_EXPERT("Puzzle Expert", "Expert", 2001, 3000, 0xFFFF2E55),
    MASTER_SORTER("Master Sorter", "Expert", 3001, 4000, 0xFFE935FF),
    LEGENDARY_SORTER("Legendary Sorter", "Expert", 4001, 5000, 0xFFFFD84D);

    companion object {
        fun forLevel(level: Int): DifficultyTier =
            entries.firstOrNull { level in it.minLevel..it.maxLevel } ?: LEGENDARY_SORTER
    }
}

enum class GameMode {
    CAMPAIGN,
    DAILY_CHALLENGE,
    WEEKLY_EVENT,
    BOSS_CHALLENGE
}

data class LevelSpec(
    val levelNumber: Int,
    val mode: GameMode = GameMode.CAMPAIGN,
    val tier: DifficultyTier,
    val tubes: List<TubeState>,
    val capacity: Int,
    val moveLimit: Int? = null,
    val isBoss: Boolean = false,
    val hasColorMixer: Boolean = false,
    val bonusTubeOnCompleteCount: Int? = null,
    val parMoves: Int,
    val title: String,
    val mechanicsTags: List<String> = emptyList()
)

data class GameMove(
    val fromIndex: Int,
    val toIndex: Int,
    val movedBalls: List<BallItem>,
    val revealedBallId: Long? = null,
    val unlockedTubeIndex: Int? = null,
    val thawedBallIds: List<Long> = emptyList(),
    val addedBonusTube: Boolean = false,
    val previousColorMixColor: BallColor? = null
) {
    val movedCount: Int get() = movedBalls.size
}

enum class BoosterType(val title: String, val coinPrice: Int, val gemPrice: Int, val description: String) {
    UNDO("Undo", 40, 2, "Reverse your last ball move."),
    HINT("Hint", 60, 3, "Highlight a winning next move."),
    SHUFFLE("Shuffle", 90, 5, "Reshuffle unsorted balls safely."),
    EXTRA_TUBE("Extra Tube", 120, 6, "Add an extra empty glass tube."),
    UNLOCK_KEY("Unlock Key", 80, 4, "Unlock any locked glass tube."),
    COLOR_REVEAL("Color Reveal", 70, 3, "Reveal all hidden mystery balls."),
    DOUBLE_REWARD("2x Reward", 100, 5, "Double your coins and gems on win.")
}

enum class Rarity(val label: String, val badgeColor: Long) {
    COMMON("Common", 0xFF4FC3F7),
    RARE("Rare", 0xFFAB47BC),
    EPIC("Epic", 0xFFFF7043),
    LEGENDARY("Legendary", 0xFFFFD54F)
}

enum class BallSkin(
    val id: String,
    val title: String,
    val description: String,
    val rarity: Rarity,
    val coinPrice: Int,
    val gemPrice: Int
) {
    CLASSIC("classic", "Classic", "Timeless glossy 3D glass spheres.", Rarity.COMMON, 0, 0),
    PEARL("pearl", "Silk Pearl", "Lustrous iridescent nacre sheen.", Rarity.RARE, 320, 14),
    NEON("neon", "Neon", "Electrified outer neon plasma rings.", Rarity.RARE, 350, 15),
    CANDY("candy", "Candy", "Sweet glossy striped bonbons.", Rarity.RARE, 450, 20),
    ICE("ice", "Ice", "Crystalline arctic frost orbs.", Rarity.RARE, 500, 22),
    EMOJI("emoji", "Kawaii Pop", "Cute expressive star-struck arcade faces.", Rarity.RARE, 550, 24),
    GALAXY("galaxy", "Galaxy", "Swirling cosmic stardust cores.", Rarity.EPIC, 650, 30),
    CRYSTAL("crystal", "Crystal", "Faceted diamond-cut light prisms.", Rarity.EPIC, 750, 35),
    MAGMA("magma", "Magma Core", "Molten obsidian with glowing lava veins.", Rarity.EPIC, 800, 36),
    DISCO("disco", "Disco Mirror", "Sparkling mirrored dance-floor tiles.", Rarity.EPIC, 850, 38),
    PLANET("planet", "Saturn Ring", "Orbital cosmic rings circling every sphere.", Rarity.EPIC, 900, 40),
    FIRE("fire", "Fire", "Blazing solar core embers.", Rarity.LEGENDARY, 1100, 50),
    CYBER_CORE("cyber_core", "Cyber Core", "Holographic circuit nodes & HUD crosshair.", Rarity.LEGENDARY, 1250, 56),
    DRAGON_EYE("dragon_eye", "Dragon Eye", "Fierce mythical reptilian slit iris.", Rarity.LEGENDARY, 1350, 62),
    RAINBOW("rainbow", "Rainbow", "Iridescent prismatic aura spheres.", Rarity.LEGENDARY, 1400, 65),
    BLACK_HOLE("black_hole", "Singularity", "Dark void core with blazing accretion halo.", Rarity.LEGENDARY, 1500, 70)
}

enum class TubeSkin(
    val id: String,
    val title: String,
    val description: String,
    val rarity: Rarity,
    val coinPrice: Int,
    val gemPrice: Int
) {
    CRYSTAL_CLEAR("crystal_clear", "Crystal Clear", "Pure optical laboratory glass.", Rarity.COMMON, 0, 0),
    NEON_RIM("neon_rim", "Neon Rim", "Glowing cyan & violet glass edges.", Rarity.RARE, 400, 18),
    ROSE_QUARTZ("rose_quartz", "Rose Quartz", "Romantic rose-gold & pink crystal vessels.", Rarity.RARE, 450, 20),
    FROSTED_ICE("frosted_ice", "Frosted Ice", "Chilled translucent glacial tubes.", Rarity.RARE, 500, 24),
    BAMBOO_ZEN("bamboo_zen", "Jade Bamboo", "Serene emerald bamboo segmented flasks.", Rarity.RARE, 550, 25),
    CYBER_LAB("cyber_lab", "Cyber Lab", "Tech-etched futuristic test tubes.", Rarity.EPIC, 700, 32),
    SAKURA_VIAL("sakura_vial", "Sakura Bloom", "Delicate cherry blossom etched glass.", Rarity.EPIC, 750, 34),
    AURORA_PRISM("aurora_prism", "Aurora Prism", "Iridescent northern lights glass.", Rarity.EPIC, 850, 40),
    PLASMA_COIL("plasma_coil", "Plasma Coil", "High-voltage Tesla copper-coil rings.", Rarity.EPIC, 950, 44),
    GOLDEN_FLASK("golden_flask", "Golden Flask", "Royal gilded rimmed vessels.", Rarity.LEGENDARY, 1200, 55),
    ROYAL_AMETHYST("royal_amethyst", "Royal Crown", "Velvet amethyst glass with gold filigrees.", Rarity.LEGENDARY, 1300, 58),
    HOLO_PRISM("holo_prism", "Holo Prism", "Dynamic rainbow holographic refraction.", Rarity.LEGENDARY, 1450, 68)
}

enum class ThemePack(
    val id: String,
    val title: String,
    val description: String,
    val rarity: Rarity,
    val coinPrice: Int,
    val gemPrice: Int
) {
    COSMIC_NEON("cosmic_neon", "Cosmic Neon", "Galaxy-inspired purple & neon blue.", Rarity.COMMON, 0, 0),
    CANDY_DREAM("candy_dream", "Candy Dream", "Pink, mint & dreamy pastel glow.", Rarity.RARE, 450, 20),
    OCEAN_DREAM("ocean_dream", "Ocean Dream", "Deep abyssal turquoise shimmer.", Rarity.RARE, 500, 22),
    SAKURA_NIGHT("sakura_night", "Sakura Night", "Moonlit indigo & glowing cherry petals.", Rarity.RARE, 500, 22),
    EMERALD_ZEN("emerald_zen", "Jade Sanctuary", "Deep misty emerald & sunlit bamboo.", Rarity.RARE, 550, 24),
    CYBERPUNK("cyberpunk", "Cyberpunk", "Dark futuristic neon city grid.", Rarity.EPIC, 800, 35),
    VOLCANO_FORGE("volcano_forge", "Magma Forge", "Basalt obsidian & blazing ember skies.", Rarity.EPIC, 800, 35),
    AURORA("aurora", "Aurora", "Emerald, cyan & violet sky waves.", Rarity.EPIC, 850, 38),
    SUNSET_VAPOR("sunset_vapor", "Vapor Sunset", "Synthwave magenta horizon & tangerine glow.", Rarity.EPIC, 850, 38),
    ARCTIC_CRYSTAL("arctic_crystal", "Arctic Spire", "Glacial sapphire & crisp diamond frost.", Rarity.EPIC, 900, 40),
    GOLDEN_LUXE("golden_luxe", "Golden Luxe", "Obsidian midnight & royal gold.", Rarity.LEGENDARY, 1300, 60),
    ROYAL_GALAXY("royal_galaxy", "Imperial Nebula", "Velvet midnight & crimson-gold stardust.", Rarity.LEGENDARY, 1350, 62),
    RAINBOW_POP("rainbow_pop", "Rainbow Pop", "Bright high-energy cosmic pop.", Rarity.LEGENDARY, 1500, 70),
    PRISMATIC_NOVA("prismatic_nova", "Prismatic Nova", "Radiant gold & diamond cosmic rays.", Rarity.LEGENDARY, 1600, 72)
}

enum class ParticleSkin(
    val id: String,
    val title: String,
    val description: String,
    val rarity: Rarity,
    val coinPrice: Int,
    val gemPrice: Int
) {
    COSMIC_SPARK("cosmic_spark", "Cosmic Spark", "Crisp neon star sparks.", Rarity.COMMON, 0, 0),
    STARLIGHT("starlight", "Starlight", "Golden four-point star bursts.", Rarity.RARE, 350, 15),
    SAKURA_PETALS("sakura_petals", "Sakura Petals", "Drifting pink cherry blossom petals.", Rarity.RARE, 400, 18),
    HEART_BLOOM("heart_bloom", "Neon Hearts", "Glowing magenta & rose heart sparks.", Rarity.RARE, 450, 20),
    RAINBOW_TRAIL("rainbow_trail", "Rainbow Trail", "Multicolor celebratory arcs.", Rarity.EPIC, 750, 32),
    PLASMA_RINGS("plasma_rings", "Plasma Rings", "Expanding cyan & violet shockwave rings.", Rarity.EPIC, 750, 34),
    EMERALD_FLORA("emerald_flora", "Jade Fireflies", "Luminous forest fireflies & emerald sparks.", Rarity.EPIC, 800, 36),
    SOLAR_FLARE("solar_flare", "Solar Flare", "Blazing gold & magma comet embers.", Rarity.EPIC, 850, 38),
    DIAMOND_DUST("diamond_dust", "Diamond Dust", "Glittering prism shards.", Rarity.LEGENDARY, 1100, 48),
    SUPERNOVA("supernova", "Supernova", "Prismatic stardust, rings & gold stars.", Rarity.LEGENDARY, 1300, 58)
}

enum class AvatarOption(val id: String, val label: String, val emoji: String, val gemPrice: Int) {
    COSMIC_KID("cosmic_kid", "Nova Kid", "🧑‍🚀", 0),
    CYBER_CAT("cyber_cat", "Neon Cat", "🐱", 15),
    STAR_WIZARD("star_wizard", "Star Mage", "🧙", 25),
    CRYSTAL_BOT("crystal_bot", "Sort Bot", "🤖", 20),
    GALAXY_FOX("galaxy_fox", "Astro Fox", "🦊", 30),
    ROYAL_CROWN("royal_crown", "King Sort", "👑", 50)
}

enum class FrameOption(val id: String, val title: String, val gemPrice: Int) {
    DEFAULT("default", "Cosmic Ring", 0),
    NEON_CYAN("neon_cyan", "Cyan Pulse", 15),
    ROYAL_GOLD("royal_gold", "Royal Gold", 35),
    PRISM_AURA("prism_aura", "Prism Aura", 55)
}

enum class RankTitle(val title: String, val minXp: Int) {
    NOVICE_SORTER("Novice Sorter", 0),
    SKILLED_BEGINNER("Skilled Beginner", 250),
    PUZZLE_ENTHUSIAST("Puzzle Enthusiast", 700),
    SORTING_RESEARCHER("Sorting Researcher", 1500),
    PUZZLE_SOLVER("Puzzle Solver", 2800),
    SORTING_WIZARD("Sorting Wizard", 4500),
    PUZZLE_EXPERT("Puzzle Expert", 7000),
    MASTER_SORTER("Master Sorter", 11000),
    LEGENDARY_SORTER("Legendary Sorter", 16500),
    COLOR_SORTING_CHAMPION("Color Sorting Champion", 24000);

    companion object {
        fun forXp(xp: Int): RankTitle = entries.lastOrNull { xp >= it.minXp } ?: NOVICE_SORTER
        fun playerLevelForXp(xp: Int): Int = (xp / 120) + 1
    }
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val coinReward: Int,
    val gemReward: Int
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val avatarEmoji: String,
    val rankTitle: String,
    val stars: Int,
    val level: Int,
    val isPlayer: Boolean = false
)
