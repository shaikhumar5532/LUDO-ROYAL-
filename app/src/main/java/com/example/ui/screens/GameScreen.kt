package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.LudoEngine
import com.example.model.GameRoom
import com.example.model.PlayerColor
import com.example.model.RoomStatus
import com.example.model.TurnPhase
import com.example.ui.ActiveGameSession
import com.example.ui.UiState
import com.example.ui.components.Dice3DView
import com.example.ui.components.LudoBoard3D
import com.example.ui.components.primaryColor
import com.example.ui.theme.ComplianceStatusPill
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMetallicButton
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonOutlineButton
import com.example.ui.theme.RoyalAvatarBadge
import com.example.ui.theme.RoyalBackground
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.RoyalNavyVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GameScreen(
    currentUserId: String,
    practiceSession: ActiveGameSession?,
    multiplayerRoomState: UiState<GameRoom?>,
    isDiceRolling: Boolean,
    is3DCamera: Boolean,
    captureBurstColor: PlayerColor?,
    practiceSecondsLeft: Int,
    onToggle3DCamera: () -> Unit,
    onRollPractice: () -> Unit,
    onMovePractice: (Int) -> Unit,
    onRollMultiplayer: (GameRoom) -> Unit,
    onMoveMultiplayer: (GameRoom, Int) -> Unit,
    onStartRoomWithBots: (String) -> Unit,
    onHandleMultiplayerTick: (GameRoom) -> Unit,
    onExitMatch: () -> Unit
) {
    BackHandler { onExitMatch() }
    val context = LocalContext.current

    RoyalBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (practiceSession != null) {
                GameArenaBody(
                    roomCode = "PRACTICE",
                    isPractice = true,
                    hostUid = currentUserId,
                    currentUserId = currentUserId,
                    status = practiceSession.status,
                    seatUids = practiceSession.seatUids,
                    seatNames = practiceSession.seatNames,
                    seatAvatars = practiceSession.seatAvatars,
                    tokens = practiceSession.tokens,
                    currentTurnColor = practiceSession.currentTurnColor,
                    turnPhase = practiceSession.turnPhase,
                    lastDiceValue = practiceSession.lastDiceValue,
                    diceHash = practiceSession.diceHash,
                    validTokenIndices = practiceSession.validTokenIndices,
                    winnerColor = practiceSession.winnerColor,
                    bannerText = practiceSession.lastActionBanner,
                    secondsRemaining = practiceSecondsLeft,
                    isDiceRolling = isDiceRolling,
                    is3DCamera = is3DCamera,
                    captureBurstColor = captureBurstColor,
                    onToggle3DCamera = onToggle3DCamera,
                    onShareRoom = null,
                    onStartWithBots = {},
                    onRollClick = onRollPractice,
                    onTokenTap = onMovePractice,
                    onExit = onExitMatch
                )
            } else {
                when (multiplayerRoomState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = GoldPrimary)
                        }
                    }
                    is UiState.Error -> {
                        GlassCard(modifier = Modifier.padding(16.dp)) {
                            Text("Sync Error", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(8.dp))
                            Text(multiplayerRoomState.message, color = TextSecondary)
                            Spacer(Modifier.height(14.dp))
                            GoldMetallicButton(text = "Back to Lobby", onClick = onExitMatch)
                        }
                    }
                    is UiState.Success -> {
                        val room = multiplayerRoomState.data
                        if (room == null) {
                            GlassCard(modifier = Modifier.padding(16.dp)) {
                                Text("Room unavailable", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Spacer(Modifier.height(12.dp))
                                GoldMetallicButton(text = "Back to Lobby", onClick = onExitMatch)
                            }
                        } else {
                            LaunchedEffect(room.turnSequence, room.status, room.currentTurnColor, room.turnPhase) {
                                onHandleMultiplayerTick(room)
                            }

                            val tokensInt = room.tokens.map { it.toInt() }
                            val validTokens = if (room.turnPhaseEnum == TurnPhase.MOVE) {
                                LudoEngine.getValidTokenIndices(tokensInt, room.turnColorEnum, room.lastDiceValue.toInt())
                            } else emptyList()

                            val activeSeatUid = room.seatUids.getOrNull(room.turnColorEnum.index) ?: ""
                            val isMyTurn = activeSeatUid == currentUserId
                            val banner = when {
                                room.statusEnum == RoomStatus.WAITING -> "Waiting for players… Share code ${room.roomCode}"
                                room.statusEnum == RoomStatus.FINISHED -> "${PlayerColor.fromRaw(room.winnerColor).label} wins the match!"
                                isMyTurn && room.turnPhaseEnum == TurnPhase.ROLL -> "Your turn (${room.turnColorEnum.label}) — Tap the 3D Die!"
                                isMyTurn && room.turnPhaseEnum == TurnPhase.MOVE -> "Rolled ${room.lastDiceValue}! Tap a glowing ${room.turnColorEnum.label} pawn."
                                else -> "${room.seatNames.getOrNull(room.turnColorEnum.index) ?: room.turnColorEnum.label}'s turn…"
                            }

                            GameArenaBody(
                                roomCode = room.roomCode,
                                isPractice = false,
                                hostUid = room.hostUid,
                                currentUserId = currentUserId,
                                status = room.statusEnum,
                                seatUids = room.seatUids,
                                seatNames = room.seatNames,
                                seatAvatars = room.seatAvatars,
                                tokens = tokensInt,
                                currentTurnColor = room.turnColorEnum,
                                turnPhase = room.turnPhaseEnum,
                                lastDiceValue = room.lastDiceValue.toInt(),
                                diceHash = room.diceHash,
                                validTokenIndices = if (isMyTurn) validTokens else emptyList(),
                                winnerColor = if (room.winnerColor.isNotBlank()) PlayerColor.fromRaw(room.winnerColor) else null,
                                bannerText = banner,
                                secondsRemaining = 25,
                                isDiceRolling = isDiceRolling,
                                is3DCamera = is3DCamera,
                                captureBurstColor = captureBurstColor,
                                onToggle3DCamera = onToggle3DCamera,
                                onShareRoom = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join my Ludo Royale 3D match! Room Code: ${room.roomCode}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Invite Friends"))
                                },
                                onStartWithBots = { onStartRoomWithBots(room.roomCode) },
                                onRollClick = { onRollMultiplayer(room) },
                                onTokenTap = { idx -> onMoveMultiplayer(room, idx) },
                                onExit = onExitMatch
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameArenaBody(
    roomCode: String,
    isPractice: Boolean,
    hostUid: String,
    currentUserId: String,
    status: RoomStatus,
    seatUids: List<String>,
    seatNames: List<String>,
    seatAvatars: List<String>,
    tokens: List<Int>,
    currentTurnColor: PlayerColor,
    turnPhase: TurnPhase,
    lastDiceValue: Int,
    diceHash: String,
    validTokenIndices: List<Int>,
    winnerColor: PlayerColor?,
    bannerText: String,
    secondsRemaining: Int,
    isDiceRolling: Boolean,
    is3DCamera: Boolean,
    captureBurstColor: PlayerColor?,
    onToggle3DCamera: () -> Unit,
    onShareRoom: (() -> Unit)?,
    onStartWithBots: () -> Unit,
    onRollClick: () -> Unit,
    onTokenTap: (Int) -> Unit,
    onExit: () -> Unit
) {
    val activeSeatUid = seatUids.getOrNull(currentTurnColor.index) ?: ""
    val canLocalRoll = status == RoomStatus.ACTIVE && turnPhase == TurnPhase.ROLL && activeSeatUid == currentUserId && !isDiceRolling

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 620.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Match Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onExit, modifier = Modifier.testTag("game_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave Match", tint = TextPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isPractice) "PRACTICE ARENA" else "ROOM $roomCode",
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldBright
                )
                if (diceHash.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "RNG #${diceHash.take(8)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGlow
                        )
                    }
                }
            }
            Row {
                IconButton(onClick = onToggle3DCamera, modifier = Modifier.testTag("toggle_3d_camera_button")) {
                    Icon(
                        imageVector = Icons.Filled.ViewInAr,
                        contentDescription = "Toggle 3D Perspective",
                        tint = if (is3DCamera) NeonCyan else TextMuted
                    )
                }
                if (onShareRoom != null) {
                    IconButton(onClick = onShareRoom, modifier = Modifier.testTag("share_room_button")) {
                        Icon(Icons.Filled.Share, contentDescription = "Share Room Code", tint = GoldBright)
                    }
                }
            }
        }

        // Waiting Lobby Card if Multiplayer room hasn't started yet
        if (status == RoomStatus.WAITING) {
            GlassCard(
                borderColor = GoldPrimary.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Multiplayer Lobby", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Share code $roomCode with friends to join in real time, or start immediately with AI bots.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                if (onShareRoom != null) {
                    NeonOutlineButton(
                        text = "Share Invite Code ($roomCode)",
                        icon = Icons.Filled.Share,
                        accentColor = NeonCyan,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onShareRoom
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (hostUid == currentUserId) {
                    GoldMetallicButton(
                        text = "Fill Empty Seats & Start Now",
                        testTagName = "start_room_with_bots_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onStartWithBots
                    )
                }
            }
        }

        // Top 2 Player Seat Cards (Red & Green)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerSeatHud(
                color = PlayerColor.RED,
                name = seatNames.getOrNull(0).orEmpty().ifBlank { "Open Seat" },
                avatarId = seatAvatars.getOrNull(0).orEmpty(),
                isOccupied = seatUids.getOrNull(0)?.isNotBlank() == true,
                isActiveTurn = status == RoomStatus.ACTIVE && currentTurnColor == PlayerColor.RED,
                secondsLeft = secondsRemaining,
                modifier = Modifier.weight(1f)
            )
            PlayerSeatHud(
                color = PlayerColor.GREEN,
                name = seatNames.getOrNull(1).orEmpty().ifBlank { "Open Seat" },
                avatarId = seatAvatars.getOrNull(1).orEmpty(),
                isOccupied = seatUids.getOrNull(1)?.isNotBlank() == true,
                isActiveTurn = status == RoomStatus.ACTIVE && currentTurnColor == PlayerColor.GREEN,
                secondsLeft = secondsRemaining,
                modifier = Modifier.weight(1f)
            )
        }

        // 3D Ludo Board Centerpiece
        LudoBoard3D(
            tokens = tokens,
            activeTurnColor = currentTurnColor,
            validTokenIndices = validTokenIndices,
            is3DPerspective = is3DCamera,
            captureBurstColor = captureBurstColor,
            onTokenTapped = onTokenTap,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        )

        // Bottom 2 Player Seat Cards (Blue & Yellow)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerSeatHud(
                color = PlayerColor.BLUE,
                name = seatNames.getOrNull(3).orEmpty().ifBlank { "Open Seat" },
                avatarId = seatAvatars.getOrNull(3).orEmpty(),
                isOccupied = seatUids.getOrNull(3)?.isNotBlank() == true,
                isActiveTurn = status == RoomStatus.ACTIVE && currentTurnColor == PlayerColor.BLUE,
                secondsLeft = secondsRemaining,
                modifier = Modifier.weight(1f)
            )
            PlayerSeatHud(
                color = PlayerColor.YELLOW,
                name = seatNames.getOrNull(2).orEmpty().ifBlank { "Open Seat" },
                avatarId = seatAvatars.getOrNull(2).orEmpty(),
                isOccupied = seatUids.getOrNull(2)?.isNotBlank() == true,
                isActiveTurn = status == RoomStatus.ACTIVE && currentTurnColor == PlayerColor.YELLOW,
                secondsLeft = secondsRemaining,
                modifier = Modifier.weight(1f)
            )
        }

        // Dice & Token Action Dock
        GlassCard(
            borderColor = currentTurnColor.primaryColor().copy(alpha = 0.65f),
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    ComplianceStatusPill(
                        label = "${currentTurnColor.label.uppercase()} • ${turnPhase.name}",
                        color = currentTurnColor.primaryColor()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                    if (validTokenIndices.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            validTokenIndices.forEach { tIdx ->
                                Surface(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .testTag("quick_token_button_$tIdx")
                                        .clickable { onTokenTap(tIdx) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = currentTurnColor.primaryColor().copy(alpha = 0.24f),
                                    border = BorderStroke(1.2.dp, GoldBright)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Pawn #${tIdx + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = GoldBright
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Dice3DView(
                    value = lastDiceValue.coerceIn(1, 6),
                    isRolling = isDiceRolling,
                    accentColor = currentTurnColor.primaryColor(),
                    canRoll = canLocalRoll,
                    onRollClick = onRollClick
                )
            }
        }

        // Victory Banner Card
        if (winnerColor != null) {
            GlassCard(
                borderColor = GoldBright,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = "Victory", tint = RoyalNavyVoid, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${winnerColor.label} Wins!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = GoldBright
                        )
                        Text(
                            text = "XP & Promotional Royale Coins synced to your verified ledger.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                GoldMetallicButton(
                    text = "Return to Dashboard",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onExit
                )
            }
        }
    }
}

@Composable
private fun PlayerSeatHud(
    color: PlayerColor,
    name: String,
    avatarId: String,
    isOccupied: Boolean,
    isActiveTurn: Boolean,
    secondsLeft: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (isActiveTurn) color.primaryColor().copy(alpha = 0.22f) else RoyalNavyElevated.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (isActiveTurn) 1.8.dp else 1.dp,
            color = if (isActiveTurn) GoldBright else color.primaryColor().copy(alpha = 0.38f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isOccupied) {
                RoyalAvatarBadge(avatarId = avatarId.ifBlank { "crown_gold" }, size = 30.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(color.primaryColor().copy(alpha = 0.25f))
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isOccupied) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isActiveTurn) "${color.label} • ${secondsLeft}s" else color.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActiveTurn) GoldBright else color.primaryColor()
                )
            }
        }
    }
}
