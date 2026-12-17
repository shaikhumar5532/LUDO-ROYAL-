package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.RoyaleAchievements
import com.example.model.UserAccount
import com.example.ui.UiState
import com.example.ui.theme.ComplianceStatusPill
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMetallicButton
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonOutlineButton
import com.example.ui.theme.RoyalAvatarBadge
import com.example.ui.theme.RoyalAvatars
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.RoyalNavySurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    accountState: UiState<UserAccount?>,
    onUpdateProfile: (String, String) -> Unit,
    onNavigateHistory: () -> Unit
) {
    val account = (accountState as? UiState.Success)?.data ?: UserAccount()
    var showEditDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Player Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldBright
                )
            }

            // Player Identity Card
            item {
                GlassCard(borderColor = GoldPrimary.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoyalAvatarBadge(avatarId = account.avatarId, size = 72.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.username,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Player ID: ${account.userId.take(10).uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ComplianceStatusPill(label = "Level ${account.level}", color = GoldBright)
                                ComplianceStatusPill(label = account.verificationEnum.displayLabel, color = EmeraldGlow)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Crown XP: ${account.xp} (${account.xpInCurrentLevel} / ${account.xpForNextLevel} to Lv.${account.level + 1})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (account.xpInCurrentLevel.toFloat() / account.xpForNextLevel.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = GoldPrimary,
                        trackColor = RoyalNavyElevated
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GoldMetallicButton(
                            text = "Edit Profile",
                            icon = Icons.Filled.Edit,
                            testTagName = "edit_profile_button",
                            modifier = Modifier.weight(1f),
                            onClick = { showEditDialog = true }
                        )
                        NeonOutlineButton(
                            text = "Match History",
                            icon = Icons.Filled.History,
                            accentColor = NeonCyan,
                            testTagName = "profile_history_button",
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateHistory
                        )
                    }
                }
            }

            // Stats Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(label = "Games", value = account.totalGames.toString(), color = NeonCyan, modifier = Modifier.weight(1f))
                    StatTile(label = "Wins", value = account.wins.toString(), color = EmeraldGlow, modifier = Modifier.weight(1f))
                    StatTile(label = "Losses", value = account.losses.toString(), color = TextSecondary, modifier = Modifier.weight(1f))
                    StatTile(label = "Win Rate", value = "${account.winRatePercent}%", color = GoldBright, modifier = Modifier.weight(1f))
                }
            }

            // Achievements Header
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldBright)
                    Spacer(Modifier.width(8.dp))
                    Text("Royal Achievements", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
            }

            items(RoyaleAchievements, key = { it.id }) { ach ->
                val claimed = ach.id in account.unlockedAchievements
                val eligible = ach.isEligible(account)
                GlassCard(
                    borderColor = when {
                        claimed -> EmeraldGlow.copy(alpha = 0.55f)
                        eligible -> GoldBright.copy(alpha = 0.65f)
                        else -> Color.White.copy(alpha = 0.14f)
                    },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ach.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }
                        Spacer(Modifier.width(10.dp))
                        if (claimed) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Unlocked", tint = EmeraldGlow)
                        } else {
                            ComplianceStatusPill(
                                label = if (eligible) "Ready to Claim" else ach.requirementLabel,
                                color = if (eligible) GoldBright else TextMuted
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(account.username) }
        var selectedAvatar by remember { mutableStateOf(account.avatarId) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = RoyalNavySurface,
            title = { Text("Customize Royal Identity", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(30) },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_username_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = NeonCyan.copy(alpha = 0.45f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Text("Select Royal Crest", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoyalAvatars.forEach { option ->
                            val isSelected = selectedAvatar == option.id
                            Surface(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedAvatar = option.id },
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(if (isSelected) 2.5.dp else 1.dp, if (isSelected) GoldBright else Color.Transparent)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    RoyalAvatarBadge(avatarId = option.id, size = 46.dp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                GoldMetallicButton(
                    text = "Save",
                    testTagName = "save_profile_button",
                    enabled = nameInput.trim().length >= 2,
                    onClick = {
                        showEditDialog = false
                        onUpdateProfile(nameInput, selectedAvatar)
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        borderColor = color.copy(alpha = 0.38f),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
    }
}
