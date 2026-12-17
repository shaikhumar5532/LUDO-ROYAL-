package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val GoldMetallicBrush = Brush.linearGradient(
    colors = listOf(GoldBright, GoldPrimary, GoldDeep)
)

val RoyalBackdropBrush = Brush.verticalGradient(
    colors = listOf(RoyalNavyVoid, RoyalNavyDeep, Color(0xFF150E36), RoyalNavyVoid)
)

@Composable
fun RoyalBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RoyalBackdropBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonPurple.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.12f),
                        radius = size.width * 0.65f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonCyan.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.28f),
                        radius = size.width * 0.55f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GoldPrimary.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.85f),
                        radius = size.width * 0.7f
                    )
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = NeonCyan.copy(alpha = 0.32f),
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = GoldBright),
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = shape,
        color = RoyalGlassSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GoldMetallicButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTagName: String? = null
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = GoldPrimary,
                spotColor = GoldPrimary
            )
            .clip(shape)
            .background(
                brush = if (enabled) GoldMetallicBrush else Brush.linearGradient(
                    listOf(Color(0xFF334155), Color(0xFF1E293B))
                )
            )
            .border(
                width = 1.dp,
                color = if (enabled) GoldBright.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.1f),
                shape = shape
            )
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = RoyalNavyVoid),
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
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
                    tint = if (enabled) RoyalNavyVoid else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) RoyalNavyVoid else TextMuted
            )
        }
    }
}

@Composable
fun NeonOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = NeonCyan,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTagName: String? = null
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = if (enabled) 0.7f else 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) TextPrimary else TextMuted
            )
        }
    }
}

data class RoyalAvatarOption(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val bgTop: Color,
    val bgBottom: Color
)

val RoyalAvatars = listOf(
    RoyalAvatarOption("crown_gold", "Royal Sovereign", Icons.Filled.EmojiEvents, GoldBright, GoldPrimary, GoldDeep),
    RoyalAvatarOption("sapphire_knight", "Sapphire Knight", Icons.Filled.Shield, Color(0xFFE0F2FE), NeonCyan, NeonBlue),
    RoyalAvatarOption("amethyst_mage", "Amethyst Sage", Icons.Filled.AutoAwesome, Color(0xFFF3E8FF), NeonPurple, Color(0xFF4C1D95)),
    RoyalAvatarOption("emerald_warden", "Emerald Warden", Icons.Filled.Security, Color(0xFFD1FAE5), EmeraldGlow, EmeraldDeep),
    RoyalAvatarOption("crimson_champion", "Crimson Duelist", Icons.Filled.Bolt, Color(0xFFFEE2E2), LudoRed, LudoRedDark),
    RoyalAvatarOption("diamond_duke", "Diamond Duke", Icons.Filled.Diamond, Color(0xFFE0F2FE), Color(0xFF60A5FA), Color(0xFF1E3A8A)),
    RoyalAvatarOption("star_captain", "Star Captain", Icons.Filled.Star, GoldBright, Color(0xFFF97316), Color(0xFF9A3412)),
    RoyalAvatarOption("royal_marshal", "Grand Marshal", Icons.Filled.MilitaryTech, Color(0xFFFEF9C3), GoldAmber, Color(0xFF78350F))
)

@Composable
fun RoyalAvatarBadge(
    avatarId: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val option = RoyalAvatars.firstOrNull { it.id == avatarId } ?: RoyalAvatars.first()
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(option.bgTop, option.bgBottom)))
            .border(1.5.dp, GoldBright.copy(alpha = 0.8f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = option.icon,
            contentDescription = option.label,
            tint = option.tint,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun ComplianceStatusPill(
    label: String,
    color: Color = EmeraldGlow,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
