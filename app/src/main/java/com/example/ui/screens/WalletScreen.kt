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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.JurisdictionRule
import com.example.model.UserAccount
import com.example.model.VerificationStatus
import com.example.model.WalletTransaction
import com.example.ui.UiState
import com.example.ui.theme.ComplianceStatusPill
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMetallicButton
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonOutlineButton
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WalletScreen(
    accountState: UiState<UserAccount?>,
    transactionsState: UiState<List<WalletTransaction>>,
    jurisdictionRulesState: UiState<List<JurisdictionRule>>,
    onSaveLimits: (Long, Long, Int) -> Unit,
    onSubmitKyc: (Boolean) -> Unit
) {
    val account = (accountState as? UiState.Success)?.data ?: UserAccount()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val rules = (jurisdictionRulesState as? UiState.Success)?.data ?: emptyList()
    val activeRule = rules.firstOrNull() ?: JurisdictionRule()

    var coinLimitSlider by remember(account.dailyCoinLimit) { mutableFloatStateOf(account.dailyCoinLimit.toFloat().coerceIn(200f, 10000f)) }
    var timeLimitSlider by remember(account.dailyTimeLimitMinutes) { mutableFloatStateOf(account.dailyTimeLimitMinutes.toFloat().coerceIn(15f, 240f)) }
    var ageCheck by remember(account.ageConfirmed) { mutableStateOf(account.ageConfirmed) }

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
                    text = "Compliance & Promotional Wallet",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldBright
                )
            }

            // 1. Promotional Balance & Legal Compliance Notice
            item {
                GlassCard(borderColor = GoldPrimary.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = GoldBright, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Promotional Royale Coins", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                                Text(
                                    text = "${account.promotionalCoins} COINS",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = GoldBright
                                )
                            }
                        }
                        ComplianceStatusPill(
                            label = if (activeRule.freeToPlayOnly) "FREE-TO-PLAY" else "RESTRICTED",
                            color = EmeraldGlow
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoyalNavyElevated,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Gavel, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Jurisdiction Policy: ${activeRule.regionName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan
                                )
                            }
                            Text(
                                text = "Promotional Royale Coins are non-withdrawable virtual tokens with zero cash value. Real-money deposits, paid entry fees, cash prizes, and withdrawals are disabled until regulatory licensing is approved.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ComplianceStatusPill(label = "Cash Deposits: Disabled", color = TextMuted)
                                ComplianceStatusPill(label = "Withdrawals: Disabled", color = TextMuted)
                            }
                        }
                    }
                }
            }

            // 2. Account Verification & 18+ Eligibility
            item {
                GlassCard(borderColor = NeonPurple.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NeonPurple)
                            Spacer(Modifier.width(8.dp))
                            Text("Account Verification", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        ComplianceStatusPill(
                            label = account.verificationEnum.displayLabel,
                            color = when (account.verificationEnum) {
                                VerificationStatus.VERIFIED -> EmeraldGlow
                                VerificationStatus.KYC_PENDING -> GoldPrimary
                                VerificationStatus.EMAIL_VERIFIED -> NeonCyan
                                VerificationStatus.UNVERIFIED -> CrimsonAlert
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = ageCheck,
                            onCheckedChange = { ageCheck = it },
                            colors = CheckboxDefaults.colors(checkedColor = GoldPrimary, checkmarkColor = RoyalNavyElevated)
                        )
                        Text(
                            text = "I confirm I am ${activeRule.minAge}+ years old and agree to Free-to-Play compliance terms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    if (account.verificationEnum != VerificationStatus.VERIFIED) {
                        Spacer(Modifier.height(8.dp))
                        NeonOutlineButton(
                            text = if (account.verificationEnum == VerificationStatus.KYC_PENDING) {
                                "KYC Verification Under Review"
                            } else {
                                "Submit 18+ KYC Verification Request"
                            },
                            enabled = ageCheck && account.verificationEnum != VerificationStatus.KYC_PENDING,
                            accentColor = NeonPurple,
                            testTagName = "submit_kyc_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSubmitKyc(ageCheck) }
                        )
                    }
                }
            }

            // 3. Responsible Gaming Limits & Self-Exclusion
            item {
                GlassCard(borderColor = EmeraldGlow.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = EmeraldGlow)
                        Spacer(Modifier.width(8.dp))
                        Text("Responsible Gaming Controls", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "Daily Promotional Coin Limit: ${coinLimitSlider.toInt()} Coins",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldBright
                    )
                    Slider(
                        value = coinLimitSlider,
                        onValueChange = { coinLimitSlider = it },
                        valueRange = 200f..10000f,
                        colors = SliderDefaults.colors(thumbColor = GoldPrimary, activeTrackColor = GoldPrimary)
                    )

                    Text(
                        text = "Daily Play Time Reminder: ${timeLimitSlider.toInt()} mins",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                    Slider(
                        value = timeLimitSlider,
                        onValueChange = { timeLimitSlider = it },
                        valueRange = 15f..240f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )

                    Spacer(Modifier.height(6.dp))
                    GoldMetallicButton(
                        text = "Save Gaming Limits",
                        testTagName = "save_gaming_limits_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSaveLimits(coinLimitSlider.toLong(), timeLimitSlider.toLong(), 0) }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonOutlineButton(
                            text = "24h Cool-Off",
                            icon = Icons.Filled.Block,
                            accentColor = CrimsonAlert,
                            modifier = Modifier.weight(1f),
                            onClick = { onSaveLimits(coinLimitSlider.toLong(), timeLimitSlider.toLong(), 1) }
                        )
                        NeonOutlineButton(
                            text = "7d Self-Exclude",
                            icon = Icons.Filled.Block,
                            accentColor = CrimsonAlert,
                            modifier = Modifier.weight(1f),
                            onClick = { onSaveLimits(coinLimitSlider.toLong(), timeLimitSlider.toLong(), 7) }
                        )
                    }
                }
            }

            // 4. Auditable Transaction Ledger
            item {
                Text(
                    text = "Auditable Promotional Ledger",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            if (transactions.isEmpty()) {
                item {
                    GlassCard {
                        Text("No ledger transactions recorded yet.", color = TextMuted)
                    }
                }
            } else {
                items(transactions, key = { it.id.ifBlank { it.idempotencyKey } }) { tx ->
                    GlassCard(
                        borderColor = Color.White.copy(alpha = 0.14f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.description, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${tx.type} • Balance after: ${tx.balanceAfter}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                            Text(
                                text = "${if (tx.amount >= 0) "+" else ""}${tx.amount}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (tx.amount >= 0) EmeraldGlow else CrimsonAlert
                            )
                        }
                    }
                }
            }
        }
    }
}
