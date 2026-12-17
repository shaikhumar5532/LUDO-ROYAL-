package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.GameMode
import com.example.model.GameRoom
import com.example.model.UserAccount
import com.example.ui.UiState
import com.example.ui.theme.ComplianceStatusPill
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMetallicButton
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonOutlineButton
import com.example.ui.theme.RoyalAvatarBadge
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.RoyalNavySurface
import com.example.ui.theme.RoyalNavyVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun HomeScreen(
    accountState: UiState<UserAccount?>,
    openRoomsState: UiState<List<GameRoom>>,
    myRoomsState: UiState<List<GameRoom>>,
    onClaimDailyReward: () -> Unit,
    onStartPractice: (UserAccount, Int) -> Unit,
    onCreateRoom: (UserAccount, GameMode, Boolean, Int, Boolean) -> Unit,
    onJoinRoomCode: (UserAccount, String) -> Unit,
    onOpenExistingRoom: (String) -> Unit,
    onNavigateHistory: () -> Unit,
    onNavigateLeaderboard: () -> Unit,
    onNavigateRewards: () -> Unit,
    onNavigateWallet: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    val account = (accountState as? UiState.Success)?.data ?: UserAccount()
    val openRooms = (openRoomsState as? UiState.Success)?.data ?: emptyList()
    val myActiveRooms = ((myRoomsState as? UiState.Success)?.data ?: emptyList())
        .filter { it.status == "WAITING" || it.status == "ACTIVE" }

    var showPlayLudoDialog by remember { mutableStateOf(false) }
    var showFriendsDialog by remember { mutableStateOf(false) }
    var showPrivateJoinDialog by remember { mutableStateOf(false) }
    var showPracticeDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    val todayUtc = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
    }
    val canClaimDaily = account.lastDailyClaimDay != todayUtc

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Royal Player Header
            item {
                GlassCard(
                    borderColor = GoldPrimary.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoyalAvatarBadge(avatarId = account.avatarId, size = 54.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.username,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Lv. ${account.level}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldBright
                                )
                                Text(
                                    text = "${account.xpInCurrentLevel} / ${account.xpForNextLevel} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (account.xpInCurrentLevel.toFloat() / account.xpForNextLevel.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = GoldPrimary,
                                trackColor = RoyalNavyElevated
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { showNotificationsDialog = true },
                            modifier = Modifier.testTag("notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (canClaimDaily || myActiveRooms.isNotEmpty()) {
                                        Badge(containerColor = CrimsonAlert) {
                                            Text(
                                                text = ((if (canClaimDaily) 1 else 0) + myActiveRooms.size).toString(),
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications",
                                    tint = GoldBright,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onNavigateSettings,
                            modifier = Modifier.testTag("header_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onNavigateWallet),
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalNavyElevated,
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${account.promotionalCoins} Promo Coins",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldBright
                                )
                            }
                        }
                        ComplianceStatusPill(label = "Free-to-Play", color = EmeraldGlow)
                    }
                }
            }

            // Self-exclusion alert if active
            if (account.selfExcludedActive) {
                item {
                    GlassCard(borderColor = CrimsonAlert.copy(alpha = 0.7f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonAlert)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Responsible Gaming Cool-Off Active",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrimsonAlert
                                )
                                Text(
                                    text = "Multiplayer rooms are paused during your self-exclusion period. Practice Mode remains available.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Daily Reward Banner
            item {
                GlassCard(
                    borderColor = GoldPrimary.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(16.dp),
                    onClick = onNavigateRewards
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(CrimsonAlert, GoldPrimary))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CardGiftcard,
                                    contentDescription = "Daily Reward",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Daily Reward",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = GoldBright
                                )
                                Text(
                                    text = if (canClaimDaily) {
                                        "Claim your free promotional coins!"
                                    } else {
                                        "Streak Day ${account.dailyStreak}/7 • Claimed today"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        GoldMetallicButton(
                            text = if (canClaimDaily) "Claim" else "Rewards",
                            onClick = { if (canClaimDaily) onClaimDailyReward() else onNavigateRewards() },
                            testTagName = "daily_reward_claim_button"
                        )
                    }
                }
            }

            // 3. Primary 2x2 Game Mode Tiles (matching concept artwork)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ModeTileCard(
                            title = "Play Ludo",
                            subtitle = "2P & 4P Matchmaking",
                            icon = Icons.Filled.Casino,
                            gradient = listOf(GoldBright, GoldPrimary, GoldDeep),
                            contentTint = RoyalNavyVoid,
                            testTagName = "mode_play_ludo",
                            modifier = Modifier.weight(1f),
                            onClick = { showPlayLudoDialog = true }
                        )
                        ModeTileCard(
                            title = "Play With Friends",
                            subtitle = "Invite via Room Code",
                            icon = Icons.Filled.Groups,
                            gradient = listOf(Color(0xFFA855F7), NeonPurple, Color(0xFF4C1D95)),
                            contentTint = Color.White,
                            testTagName = "mode_play_friends",
                            modifier = Modifier.weight(1f),
                            onClick = { showFriendsDialog = true }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ModeTileCard(
                            title = "Private Room",
                            subtitle = "Enter Invite Code",
                            icon = Icons.Filled.Lock,
                            gradient = listOf(Color(0xFF34D399), EmeraldGlow, EmeraldDeep),
                            contentTint = Color.White,
                            testTagName = "mode_private_room",
                            modifier = Modifier.weight(1f),
                            onClick = { showPrivateJoinDialog = true }
                        )
                        ModeTileCard(
                            title = "Practice Mode",
                            subtitle = "Offline vs Smart AI",
                            icon = Icons.Filled.School,
                            gradient = listOf(NeonCyan, NeonBlue, Color(0xFF1E3A8A)),
                            contentTint = Color.White,
                            testTagName = "mode_practice",
                            modifier = Modifier.weight(1f),
                            onClick = { showPracticeDialog = true }
                        )
                    }
                }
            }

            // 4. Secondary Quick Tiles: Game History & Leaderboard
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_game_history_card"),
                        borderColor = NeonCyan.copy(alpha = 0.4f),
                        onClick = onNavigateHistory
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Game History", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${account.totalGames} Played", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            }
                        }
                    }

                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_leaderboard_card"),
                        borderColor = GoldPrimary.copy(alpha = 0.4f),
                        onClick = onNavigateLeaderboard
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Leaderboard", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Global Ranks", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            }
                        }
                    }
                }
            }

            // 5. Reconnect / Active Rooms & Open Public Lobbies
            if (myActiveRooms.isNotEmpty()) {
                item {
                    Text(
                        text = "Resume Active Matches",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright
                    )
                }
                items(myActiveRooms, key = { "my_${it.roomCode}" }) { room ->
                    RoomSummaryRow(
                        room = room,
                        actionLabel = "Reconnect",
                        onAction = { onOpenExistingRoom(room.roomCode) }
                    )
                }
            }

            if (openRooms.isNotEmpty()) {
                item {
                    Text(
                        text = "Open Public Lobbies",
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan
                    )
                }
                items(openRooms.filter { it.hostUid != account.userId }, key = { "open_${it.roomCode}" }) { room ->
                    RoomSummaryRow(
                        room = room,
                        actionLabel = "Join",
                        onAction = { onJoinRoomCode(account, room.roomCode) }
                    )
                }
            }
        }
    }

    // --- Mode Dialogs ---

    if (showPlayLudoDialog) {
        PlayerCountModeDialog(
            title = "Play Ludo — Quick Match",
            description = "Creates or joins a real-time cloud multiplayer table with cryptographic dice verification.",
            primaryActionLabel = "Create Public Table",
            secondaryActionLabel = "Instant Match (With AI Fill)",
            onDismiss = { showPlayLudoDialog = false },
            onPrimary = { count ->
                showPlayLudoDialog = false
                onCreateRoom(account, GameMode.QUICK_MATCH, false, count, false)
            },
            onSecondary = { count ->
                showPlayLudoDialog = false
                onCreateRoom(account, GameMode.QUICK_MATCH, false, count, true)
            }
        )
    }

    if (showFriendsDialog) {
        PlayerCountModeDialog(
            title = "Play With Friends",
            description = "Generate a private 6-char room code to invite friends for real-time 2P or 4P Ludo.",
            primaryActionLabel = "Create Friends Room",
            secondaryActionLabel = null,
            onDismiss = { showFriendsDialog = false },
            onPrimary = { count ->
                showFriendsDialog = false
                onCreateRoom(account, GameMode.FRIENDS, true, count, false)
            },
            onSecondary = null
        )
    }

    if (showPracticeDialog) {
        PlayerCountModeDialog(
            title = "Practice Mode",
            description = "Play immediately against smart tactical AI bots using the 3D Ludo engine.",
            primaryActionLabel = "Start Practice Match",
            secondaryActionLabel = null,
            onDismiss = { showPracticeDialog = false },
            onPrimary = { count ->
                showPracticeDialog = false
                onStartPractice(account, count)
            },
            onSecondary = null
        )
    }

    if (showPrivateJoinDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPrivateJoinDialog = false },
            containerColor = RoyalNavySurface,
            title = { Text("Join Private Room", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the room code shared by your friend (e.g. LR4829AB).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase(Locale.US).take(12) },
                        label = { Text("Room Code") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_room_code_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = NeonCyan.copy(alpha = 0.5f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                GoldMetallicButton(
                    text = "Join Room",
                    testTagName = "confirm_join_room_button",
                    enabled = codeInput.trim().length >= 4,
                    onClick = {
                        showPrivateJoinDialog = false
                        onJoinRoomCode(account, codeInput)
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showPrivateJoinDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            containerColor = RoyalNavySurface,
            title = { Text("Royale Alerts", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (canClaimDaily) "• Daily Login Reward is ready to claim!" else "• Daily reward claimed (Streak ${account.dailyStreak}/7).",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = if (myActiveRooms.isNotEmpty()) "• ${myActiveRooms.size} active multiplayer room(s) waiting for your move." else "• No pending room invitations.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• Compliance Status: Free-to-Play Mode Active (Promotional Royale Coins only).",
                        color = EmeraldGlow,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("Close", color = GoldBright)
                }
            }
        )
    }
}

@Composable
private fun ModeTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradient: List<Color>,
    contentTint: Color,
    testTagName: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(136.dp)
            .clip(RoundedCornerShape(22.dp))
            .testTag(testTagName)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.28f)),
        shadowElevation = 10.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradient))
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(contentTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = contentTint,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentTint.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomSummaryRow(
    room: GameRoom,
    actionLabel: String,
    onAction: () -> Unit
) {
    GlassCard(
        borderColor = NeonPurple.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Room ${room.roomCode} • ${room.modeEnum.label}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${room.memberUids.size}/${room.maxPlayers} Players • ${room.status}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
            NeonOutlineButton(
                text = actionLabel,
                accentColor = NeonCyan,
                onClick = onAction
            )
        }
    }
}

@Composable
private fun PlayerCountModeDialog(
    title: String,
    description: String,
    primaryActionLabel: String,
    secondaryActionLabel: String?,
    onDismiss: () -> Unit,
    onPrimary: (Int) -> Unit,
    onSecondary: ((Int) -> Unit)?
) {
    var selectedCount by remember { mutableIntStateOf(4) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavySurface,
        title = { Text(title, color = GoldBright) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text("Select Table Size", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(2, 4).forEach { count ->
                        val selected = selectedCount == count
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCount = count },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) GoldPrimary.copy(alpha = 0.25f) else RoyalNavyElevated,
                            border = BorderStroke(1.5.dp, if (selected) GoldBright else Color.White.copy(alpha = 0.15f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$count Players",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) GoldBright else TextSecondary
                                )
                            }
                        }
                    }
                }
                if (secondaryActionLabel != null && onSecondary != null) {
                    NeonOutlineButton(
                        text = secondaryActionLabel,
                        accentColor = NeonCyan,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSecondary(selectedCount) }
                    )
                }
            }
        },
        confirmButton = {
            GoldMetallicButton(
                text = primaryActionLabel,
                testTagName = "confirm_mode_start_button",
                onClick = { onPrimary(selectedCount) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
