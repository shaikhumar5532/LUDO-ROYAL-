package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.signOutUser
import com.example.model.AuditLogEntry
import com.example.model.GameRoom
import com.example.model.JurisdictionRule
import com.example.model.VerificationStatus
import com.example.ui.AppPreferencesState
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
fun SettingsScreen(
    prefs: AppPreferencesState,
    isAdminUser: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggle3DCamera: (Boolean) -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Settings & Fair Play", style = MaterialTheme.typography.headlineMedium, color = GoldBright)
            }

            item {
                GlassCard(borderColor = NeonCyan.copy(alpha = 0.4f)) {
                    Text("Audio, Haptics & 3D View", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    SettingsToggleRow(
                        title = "Dice & Pawn Sound Effects",
                        subtitle = "Synthesized 3D board audio cues",
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        checked = prefs.soundEnabled,
                        onCheckedChange = onToggleSound
                    )
                    SettingsToggleRow(
                        title = "Ambient Royal Lounge Audio",
                        subtitle = "Soft background atmosphere",
                        icon = Icons.Filled.MusicNote,
                        checked = prefs.musicAmbianceEnabled,
                        onCheckedChange = onToggleMusic
                    )
                    SettingsToggleRow(
                        title = "Tactile Vibration Feedback",
                        subtitle = "Haptic pulse on dice roll & captures",
                        icon = Icons.Filled.Vibration,
                        checked = prefs.hapticsEnabled,
                        onCheckedChange = onToggleHaptics
                    )
                    SettingsToggleRow(
                        title = "3D Isometric Board Tilt",
                        subtitle = "Perspective 3D board angle during matches",
                        icon = Icons.Filled.ViewInAr,
                        checked = prefs.isometric3DCamera,
                        onCheckedChange = onToggle3DCamera
                    )
                }
            }

            if (isAdminUser) {
                item {
                    GlassCard(borderColor = NeonPurple.copy(alpha = 0.6f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = NeonPurple)
                            Spacer(Modifier.width(8.dp))
                            Text("Admin & Compliance Console", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Manage jurisdiction rules, KYC verification approvals, room moderation, and compliance audit logs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        NeonOutlineButton(
                            text = "Open Admin Console",
                            icon = Icons.Filled.AdminPanelSettings,
                            accentColor = NeonPurple,
                            testTagName = "open_admin_console_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onOpenAdminConsole
                        )
                    }
                }
            }

            item {
                GlassCard(borderColor = EmeraldGlow.copy(alpha = 0.45f)) {
                    Text("Security & Fair Play Guarantee", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "• Dice outcomes use java.security.SecureRandom with SHA-256 turn verification.\n" +
                            "• Firestore security rules enforce monotonic turnSequence locks.\n" +
                            "• Real-money deposits, paid matches, and withdrawals are disabled in Free-to-Play jurisdictions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            item {
                NeonOutlineButton(
                    text = "Sign Out",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    accentColor = CrimsonAlert,
                    testTagName = "sign_out_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = onSignedOut
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = GoldBright)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = RoyalNavyElevated,
                checkedTrackColor = GoldPrimary
            )
        )
    }
}

@Composable
fun AdminConsoleScreen(
    jurisdictionRulesState: UiState<List<JurisdictionRule>>,
    openRoomsState: UiState<List<GameRoom>>,
    auditLogsState: UiState<List<AuditLogEntry>>,
    onInitGlobalRule: () -> Unit,
    onToggleFreeToPlay: (JurisdictionRule, Boolean) -> Unit,
    onApproveKycUid: (String, VerificationStatus) -> Unit,
    onCancelRoom: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val rules = (jurisdictionRulesState as? UiState.Success)?.data ?: emptyList()
    val rooms = (openRoomsState as? UiState.Success)?.data ?: emptyList()
    val logs = (auditLogsState as? UiState.Success)?.data ?: emptyList()

    var targetKycUid by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Admin & Compliance Console", style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                }
            }

            // Immutable Fair Play Integrity Lock Banner
            item {
                GlassCard(borderColor = EmeraldGlow.copy(alpha = 0.65f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldGlow)
                        Spacer(Modifier.width(8.dp))
                        Text("Fair Play Lock Enforced", style = MaterialTheme.typography.titleMedium, color = EmeraldGlow)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Role-based rules strictly prevent administrators from altering dice outcomes, token positions, or match winners.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Jurisdiction Rules Manager
            item {
                GlassCard(borderColor = NeonCyan.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = NeonCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Jurisdiction Compliance Rules", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (rules.isEmpty()) {
                        GoldMetallicButton(
                            text = "Publish Default GLOBAL_FTP Rule",
                            testTagName = "init_global_rule_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onInitGlobalRule
                        )
                    } else {
                        rules.forEach { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rule.regionCode} • ${rule.regionName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("Free-to-Play Only: ${rule.freeToPlayOnly}", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                                }
                                Switch(
                                    checked = rule.freeToPlayOnly,
                                    onCheckedChange = { onToggleFreeToPlay(rule, it) }
                                )
                            }
                        }
                    }
                }
            }

            // KYC Verification Approval Tool
            item {
                GlassCard(borderColor = NeonPurple.copy(alpha = 0.5f)) {
                    Text("KYC Account Verification", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = targetKycUid,
                        onValueChange = { targetKycUid = it.trim() },
                        label = { Text("Target Player UID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = NeonPurple.copy(alpha = 0.5f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    GoldMetallicButton(
                        text = "Approve Verified 18+",
                        enabled = targetKycUid.length >= 6,
                        onClick = { onApproveKycUid(targetKycUid, VerificationStatus.VERIFIED) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Live Room Monitoring
            item {
                Text("Monitored Open Rooms (${rooms.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            items(rooms, key = { it.roomCode }) { room ->
                GlassCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Room ${room.roomCode}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Host: ${room.hostUid.take(10)} • ${room.status}", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }
                        NeonOutlineButton(
                            text = "Cancel",
                            accentColor = CrimsonAlert,
                            onClick = { onCancelRoom(room.roomCode) }
                        )
                    }
                }
            }

            // Audit Logs
            item {
                Text("Compliance Audit Logs", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            items(logs, key = { it.id.ifBlank { "${it.action}_${it.details.hashCode()}" } }) { log ->
                GlassCard(borderColor = Color.White.copy(alpha = 0.14f), contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(log.action, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        ComplianceStatusPill(label = log.category, color = GoldPrimary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(log.details, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }
    }
}
