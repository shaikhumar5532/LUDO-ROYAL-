package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.DailyStreakRewards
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
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun RewardsScreen(
    accountState: UiState<UserAccount?>,
    onClaimDailyReward: () -> Unit,
    onClaimAchievement: (String, Long) -> Unit
) {
    val account = (accountState as? UiState.Success)?.data ?: UserAccount()
    val todayUtc = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
    }
    val canClaimDaily = account.lastDailyClaimDay != todayUtc

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Royal Rewards & Streaks", style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                Text(
                    text = "Earn free non-withdrawable Promotional Royale Coins via daily check-ins and skill milestones.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            item {
                GlassCard(borderColor = GoldPrimary.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = GoldBright, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("7-Day Login Streak (${account.dailyStreak}/7)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(DailyStreakRewards) { idx, reward ->
                            val dayNum = idx + 1
                            val claimed = dayNum <= account.dailyStreak.toInt()
                            val isNext = dayNum == ((account.dailyStreak.toInt() % 7) + 1) && canClaimDaily
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isNext -> GoldPrimary.copy(alpha = 0.28f)
                                    claimed -> EmeraldGlow.copy(alpha = 0.16f)
                                    else -> RoyalNavyElevated
                                },
                                border = BorderStroke(
                                    1.2.dp,
                                    when {
                                        isNext -> GoldBright
                                        claimed -> EmeraldGlow
                                        else -> Color.White.copy(alpha = 0.15f)
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Day $dayNum", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Spacer(Modifier.height(4.dp))
                                    Text("+$reward", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                                    Spacer(Modifier.height(4.dp))
                                    if (claimed) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Claimed", tint = EmeraldGlow, modifier = Modifier.size(16.dp))
                                    } else {
                                        Text("Coins", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    GoldMetallicButton(
                        text = if (canClaimDaily) "Claim Today's Streak Bonus" else "Already Claimed Today",
                        enabled = canClaimDaily,
                        testTagName = "rewards_claim_daily_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onClaimDailyReward
                    )
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = NeonCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Promotional Milestone Quests", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
            }

            items(RoyaleAchievements, key = { it.id }) { ach ->
                val claimed = ach.id in account.unlockedAchievements
                val eligible = ach.isEligible(account)
                GlassCard(
                    borderColor = if (eligible && !claimed) GoldBright else Color.White.copy(alpha = 0.16f),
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
                            Spacer(Modifier.height(4.dp))
                            ComplianceStatusPill(label = "+${ach.coinReward} Promo Coins", color = GoldBright)
                        }
                        Spacer(Modifier.width(10.dp))
                        when {
                            claimed -> ComplianceStatusPill(label = "Claimed", color = EmeraldGlow)
                            eligible -> GoldMetallicButton(
                                text = "Claim",
                                testTagName = "claim_ach_${ach.id}",
                                onClick = { onClaimAchievement(ach.id, ach.coinReward) }
                            )
                            else -> ComplianceStatusPill(label = ach.requirementLabel, color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}
