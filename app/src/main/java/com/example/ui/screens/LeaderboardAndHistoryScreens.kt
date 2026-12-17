package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LeaderboardEntry
import com.example.model.MatchHistoryEntry
import com.example.ui.UiState
import com.example.ui.theme.ComplianceStatusPill
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoyalAvatarBadge
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class LeaderboardPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    GLOBAL("Global")
}

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var selectedPeriod by remember { mutableStateOf(LeaderboardPeriod.GLOBAL) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("leaderboard_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldBright)
                Spacer(Modifier.width(8.dp))
                Text("Royal Leaderboard", style = MaterialTheme.typography.headlineMedium, color = GoldBright)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeaderboardPeriod.entries.forEach { period ->
                    val selected = period == selectedPeriod
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedPeriod = period },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) GoldPrimary.copy(alpha = 0.25f) else RoyalNavyElevated,
                        border = BorderStroke(1.dp, if (selected) GoldBright else Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = period.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) GoldBright else TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (leaderboardState) {
                is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldPrimary)
                }
                is UiState.Error -> GlassCard {
                    Text(leaderboardState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val sorted = remember(leaderboardState.data, selectedPeriod) {
                        leaderboardState.data.sortedByDescending { entry ->
                            when (selectedPeriod) {
                                LeaderboardPeriod.DAILY -> entry.dailyXp
                                LeaderboardPeriod.WEEKLY -> entry.weeklyXp
                                LeaderboardPeriod.MONTHLY -> entry.monthlyXp
                                LeaderboardPeriod.GLOBAL -> entry.xp
                            }
                        }
                    }
                    if (sorted.isEmpty()) {
                        GlassCard {
                            Text("Play a match to enter the Royal Leaderboard!", color = TextSecondary)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 20.dp)
                        ) {
                            itemsIndexed(sorted, key = { _, e -> e.userId }) { idx, entry ->
                                val isMe = entry.userId == currentUserId
                                val score = when (selectedPeriod) {
                                    LeaderboardPeriod.DAILY -> entry.dailyXp
                                    LeaderboardPeriod.WEEKLY -> entry.weeklyXp
                                    LeaderboardPeriod.MONTHLY -> entry.monthlyXp
                                    LeaderboardPeriod.GLOBAL -> entry.xp
                                }
                                GlassCard(
                                    borderColor = when {
                                        isMe -> GoldBright
                                        idx == 0 -> GoldPrimary
                                        idx == 1 -> NeonCyan
                                        else -> Color.White.copy(alpha = 0.14f)
                                    },
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (idx < 3) GoldBright else TextMuted,
                                            modifier = Modifier.width(42.dp)
                                        )
                                        RoyalAvatarBadge(avatarId = entry.avatarId, size = 42.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isMe) "${entry.username} (You)" else entry.username,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isMe) GoldBright else TextPrimary
                                            )
                                            Text(
                                                text = "Lv.${entry.level} • ${entry.wins} Wins / ${entry.totalGames} Games",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextMuted
                                            )
                                        }
                                        Text(
                                            text = "$score XP",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NeonCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    historyState: UiState<List<MatchHistoryEntry>>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Filled.History, contentDescription = null, tint = NeonCyan)
                Spacer(Modifier.width(8.dp))
                Text("Match History", style = MaterialTheme.typography.headlineMedium, color = GoldBright)
            }

            Spacer(Modifier.height(12.dp))

            when (historyState) {
                is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldPrimary)
                }
                is UiState.Error -> GlassCard {
                    Text(historyState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val itemsList = historyState.data
                    if (itemsList.isEmpty()) {
                        GlassCard {
                            Text(
                                text = "No completed matches yet. Start a Practice or Quick Match from the Home Dashboard!",
                                color = TextSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 20.dp)
                        ) {
                            items(itemsList, key = { it.id.ifBlank { it.roomId } }) { item ->
                                GlassCard(
                                    borderColor = if (item.won) EmeraldGlow.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${item.mode} • ${item.playerColor}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "Winner: ${item.winnerColor} • Turns: ${item.totalTurns} • Captures: ${item.capturesMade}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextMuted
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            ComplianceStatusPill(
                                                label = if (item.won) "VICTORY" else "FINISHED",
                                                color = if (item.won) EmeraldGlow else TextSecondary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "+${item.xpEarned} XP • +${item.coinsEarned} Coins",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldBright
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
