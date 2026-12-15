package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PurpleButtonBottom
import com.example.ui.theme.PurpleButtonTop
import com.example.ui.theme.TextSecondary

/**
 * Tactile 3D extruded arcade pill button with bottom depth lip,
 * top glossy specular bevel, press compression, and optional sheen sweep.
 */
@Composable
fun ArcadePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = listOf(PurpleButtonTop, PurpleButtonBottom),
    glowColor: Color = ElectricCyan,
    icon: ImageVector? = null,
    height: Dp = 54.dp,
    pulse: Boolean = false,
    enabled: Boolean = true,
    compact: Boolean = false,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f),
        label = "btn_scale"
    )
    val pressDepthOffset by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "btn_depth"
    )

    val transition = rememberInfiniteTransition(label = "btn_fx")
    val pulseScale = if (pulse && enabled) {
        val p by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_val"
        )
        p
    } else 1f

    val sheenPos = if (pulse && enabled) {
        val s by transition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sheen_pos"
        )
        s
    } else -1f

    val shape = RoundedCornerShape(999.dp)
    val effectiveAlpha = if (enabled) 1f else 0.45f
    val topColor = gradientColors.first().copy(alpha = effectiveAlpha)
    val bottomColor = gradientColors.last().copy(alpha = effectiveAlpha)
    val lipColor = lerp(bottomColor, Color.Black, 0.42f)

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .scale(pressScale * pulseScale)
            .height(height + 4.dp)
            .shadow(14.dp, shape, ambientColor = glowColor, spotColor = glowColor),
        propagateMinConstraints = true
    ) {
        // 3D Bottom Extruded Lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(lipColor)
        )

        // Main Beveled Pill Body
        Box(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .defaultMinSize(minWidth = 48.dp)
                .height(height)
                .offset(y = pressDepthOffset)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                .drawWithContent {
                    drawContent()
                    // Top inner glossy specular band
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.42f * effectiveAlpha), Color.Transparent)
                        ),
                        topLeft = Offset(size.width * 0.05f, 2.dp.toPx()),
                        size = Size(size.width * 0.90f, size.height * 0.42f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(999f, 999f)
                    )
                    // Animated diagonal sheen sweep on primary pulse buttons
                    if (sheenPos in -0.35f..1.45f) {
                        val cx = size.width * sheenPos
                        val bandW = size.width * 0.24f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.34f),
                                    Color.Transparent
                                ),
                                start = Offset(cx - bandW, 0f),
                                end = Offset(cx + bandW, size.height)
                            )
                        )
                    }
                }
                .border(
                    width = 1.6.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.72f * effectiveAlpha),
                            glowColor.copy(alpha = 0.35f * effectiveAlpha)
                        )
                    ),
                    shape = shape
                )
                .padding(horizontal = if (compact) 10.dp else 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 16.dp else 21.dp)
                    )
                    Spacer(modifier = Modifier.width(if (compact) 4.dp else 8.dp))
                }
                Text(
                    text = text,
                    style = (if (compact) MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp)
                    else MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp)).copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 4f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalGamePalette.current
    val shape = RoundedCornerShape(22.dp)
    val rim = borderColor ?: palette.cardBorder
    Box(
        modifier = modifier
            .shadow(10.dp, shape, ambientColor = rim.copy(alpha = 0.4f), spotColor = Color.Black)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        lerp(palette.cardBg, Color.White, 0.08f),
                        palette.cardBg,
                        lerp(palette.cardBg, Color.Black, 0.22f)
                    )
                )
            )
            .border(
                width = 1.3.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.42f), rim, rim.copy(alpha = 0.35f))
                ),
                shape = shape
            )
    ) {
        content()
    }
}

@Composable
fun CurrencyPill(
    amount: String,
    icon: ImageVector,
    iconTint: Color,
    contentDescription: String,
    onClick: (() -> Unit)? = null,
    showPlus: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .shadow(6.dp, shape, ambientColor = iconTint.copy(alpha = 0.35f))
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xDD27115B), Color(0xDD140736)))
            )
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), iconTint.copy(alpha = 0.4f))),
                shape = shape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 5.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (compact) 15.dp else 18.dp)
        )
        Spacer(modifier = Modifier.width(if (compact) 4.dp else 5.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.labelLarge.copy(
                color = Color.White,
                fontSize = if (compact) 12.sp else 13.sp,
                shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 1.5f), 2f)
            ),
            maxLines = 1
        )
        if (showPlus && onClick != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(if (compact) 15.dp else 17.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF9F5BFF), Color(0xFF5D1EDB))))
                    .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add",
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 10.dp else 12.dp)
                )
            }
        }
    }
}

@Composable
fun CurrencyHeaderRow(
    coins: Int,
    gems: Int,
    keys: Int,
    onOpenShop: (() -> Unit)?,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val animCoins by animateIntAsState(
        targetValue = coins,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "anim_coins"
    )
    val animGems by animateIntAsState(
        targetValue = gems,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "anim_gems"
    )
    val animKeys by animateIntAsState(
        targetValue = keys,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "anim_keys"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CurrencyPill(
            amount = formatCompact(animCoins),
            icon = Icons.Default.MonetizationOn,
            iconTint = GoldBright,
            contentDescription = "Coins",
            onClick = onOpenShop,
            showPlus = onOpenShop != null,
            compact = compact
        )
        CurrencyPill(
            amount = formatCompact(animGems),
            icon = Icons.Default.Diamond,
            iconTint = ElectricCyan,
            contentDescription = "Gems",
            onClick = onOpenShop,
            showPlus = onOpenShop != null,
            compact = compact
        )
        CurrencyPill(
            amount = animKeys.toString(),
            icon = Icons.Default.VpnKey,
            iconTint = GoldAmber,
            contentDescription = "Keys",
            onClick = onOpenShop,
            showPlus = false,
            compact = compact
        )
    }
}

fun formatCompact(value: Int): String = when {
    value >= 100_000 -> "${value / 1000}k"
    value >= 1_000 -> String.format("%,d", value)
    else -> value.toString()
}

@Composable
fun CosmicBrandLogo(
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val floatOffset = if (reducedMotion) 0f else {
        val transition = rememberInfiniteTransition(label = "logo_float")
        val f by transition.animateFloat(
            initialValue = -3.5f,
            targetValue = 3.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "logo_y"
        )
        f
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Sculpted 3D Golden Crown with halo & sparkling jewels
        Canvas(
            modifier = Modifier
                .size(width = 86.dp, height = 44.dp)
                .padding(bottom = 2.dp)
        ) {
            val w = size.width
            val h = size.height + floatOffset
            drawCircle(
                brush = Brush.radialGradient(listOf(GoldBright.copy(alpha = 0.35f), Color.Transparent)),
                radius = w * 0.55f,
                center = Offset(w * 0.5f, h * 0.55f)
            )
            val path = Path().apply {
                moveTo(w * 0.14f, h * 0.90f)
                lineTo(w * 0.05f, h * 0.25f)
                lineTo(w * 0.30f, h * 0.54f)
                lineTo(w * 0.50f, h * 0.10f)
                lineTo(w * 0.70f, h * 0.54f)
                lineTo(w * 0.95f, h * 0.25f)
                lineTo(w * 0.86f, h * 0.90f)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(Color(0xFFFFF8BD), GoldBright, GoldAmber))
            )
            drawPath(
                path = path,
                color = Color(0xFFFFF8D6),
                style = Stroke(width = 2.2.dp.toPx())
            )
            drawCircle(color = NeonMagenta, radius = 4.5.dp.toPx(), center = Offset(w * 0.5f, h * 0.65f))
            drawCircle(color = Color.White, radius = 1.6.dp.toPx(), center = Offset(w * 0.49f, h * 0.63f))
            drawCircle(color = ElectricCyan, radius = 3.2.dp.toPx(), center = Offset(w * 0.27f, h * 0.7f))
            drawCircle(color = ElectricCyan, radius = 3.2.dp.toPx(), center = Offset(w * 0.73f, h * 0.7f))
        }

        Text(
            text = "COLOR",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 38.sp,
                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFB5F5FF), ElectricCyan)),
                shadow = Shadow(Color(0xCC0D0424), Offset(0f, 5f), 8f)
            )
        )
        Text(
            text = "SORT",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 46.sp,
                brush = Brush.verticalGradient(listOf(Color(0xFFFFF6A8), GoldBright, GoldAmber)),
                shadow = Shadow(Color(0xCC240B00), Offset(0f, 6f), 10f)
            )
        )
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .shadow(10.dp, RoundedCornerShape(999.dp), ambientColor = NeonMagenta)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF6A1BFF), NeonMagenta, Color(0xFF6A1BFF)))
                )
                .border(1.6.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(999.dp))
                .padding(horizontal = 26.dp, vertical = 6.dp)
        ) {
            Text(
                text = "MASTER 2026",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    letterSpacing = 2.2.sp,
                    shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 2f), 3f)
                )
            )
        }
    }
}

enum class BottomTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Default.Home),
    MAP("level_map", "Levels", Icons.Default.GridView),
    COLOR_LAB("color_lab", "Color Lab", Icons.Default.Palette),
    RANKS("leaderboard", "Ranks", Icons.Default.Leaderboard),
    PROFILE("profile", "Profile", Icons.Default.Person)
}

@Composable
fun CosmicBottomNav(
    currentRoute: String,
    onNavigate: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGamePalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(Color(0xEE1F0B4B), Color(0xFF0E0426)))
            )
            .border(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, palette.accentPrimary.copy(alpha = 0.55f), Color.Transparent)
                ),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTab.entries.forEach { tab ->
                BottomNavItem(
                    tab = tab,
                    selected = currentRoute == tab.route,
                    onClick = { onNavigate(tab) }
                )
            }
        }
    }
}

@Composable
private fun RowScope.BottomNavItem(
    tab: BottomTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalGamePalette.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .testTag("nav_${tab.route}")
            .minimumInteractiveComponentSize()
            .clip(shape)
            .then(
                if (selected) {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.accentPrimary.copy(alpha = 0.28f), palette.accentSecondary.copy(alpha = 0.14f))
                            )
                        )
                        .border(1.dp, palette.accentPrimary.copy(alpha = 0.5f), shape)
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = if (selected) palette.accentPrimary else TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (selected) Color.White else TextSecondary,
                fontSize = 11.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun CosmicBonusBanner(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionTestTag: String? = null,
    actionGradientColors: List<Color> = listOf(GoldBright, GoldAmber),
    actionGlowColor: Color = GoldBright
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = GoldBright.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(GoldBright.copy(alpha = 0.35f), GoldAmber.copy(alpha = 0.2f))))
                        .border(1.dp, GoldBright.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = GoldBright
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall.copy(color = GoldBright)
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            ArcadePillButton(
                text = actionLabel,
                onClick = onAction,
                height = 42.dp,
                compact = true,
                gradientColors = actionGradientColors,
                glowColor = actionGlowColor,
                testTag = actionTestTag
            )
        }
    }
}
