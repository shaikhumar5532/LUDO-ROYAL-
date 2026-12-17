package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LudoRepository
import com.example.engine.LudoEngine
import com.example.engine.SoundEffectsManager
import com.example.model.AuditLogEntry
import com.example.model.GameMode
import com.example.model.GameMoveEvent
import com.example.model.GameRoom
import com.example.model.JurisdictionRule
import com.example.model.LeaderboardEntry
import com.example.model.MatchHistoryEntry
import com.example.model.PlayerColor
import com.example.model.RoomStatus
import com.example.model.TurnPhase
import com.example.model.UserAccount
import com.example.model.VerificationStatus
import com.example.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveGameSession(
    val isPracticeMode: Boolean = false,
    val roomId: String = "PRACTICE_LOCAL",
    val roomCode: String = "PRACTICE",
    val mode: GameMode = GameMode.PRACTICE,
    val status: RoomStatus = RoomStatus.ACTIVE,
    val seatUids: List<String> = listOf("", "", "", ""),
    val seatNames: List<String> = listOf("You", "", "Royal Bot", ""),
    val seatAvatars: List<String> = listOf("crown_gold", "", "sapphire_knight", ""),
    val localPlayerColor: PlayerColor = PlayerColor.RED,
    val tokens: List<Int> = List(16) { -1 },
    val currentTurnColor: PlayerColor = PlayerColor.RED,
    val turnPhase: TurnPhase = TurnPhase.ROLL,
    val lastDiceValue: Int = 0,
    val diceHash: String = "",
    val consecutiveSixes: Int = 0,
    val turnSequence: Long = 0L,
    val winnerColor: PlayerColor? = null,
    val validTokenIndices: List<Int> = emptyList(),
    val isDiceRolling: Boolean = false,
    val lastActionBanner: String = "Tap the 3D Die to start!",
    val turnSecondsRemaining: Int = 25,
    val capturesThisMatch: Int = 0,
    val captureBurstColor: PlayerColor? = null,
    val matchRecorded: Boolean = false
)

data class AppPreferencesState(
    val soundEnabled: Boolean = true,
    val musicAmbianceEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val isometric3DCamera: Boolean = true,
    val selectedRegionCode: String = "GLOBAL_FTP"
)

class MainViewModel(
    private val repository: LudoRepository,
    val currentUserId: String,
    private val soundManager: SoundEffectsManager
) : ViewModel() {

    val isAdminUser: Boolean = run {
        val user = Firebase.auth.currentUser
        user?.isEmailVerified == true &&
            user.email?.equals("shaikhumarsu2002@gmail.com", ignoreCase = true) == true
    }

    private val _prefs = MutableStateFlow(AppPreferencesState())
    val prefs: StateFlow<AppPreferencesState> = _prefs.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _practiceSession = MutableStateFlow<ActiveGameSession?>(null)
    val practiceSession: StateFlow<ActiveGameSession?> = _practiceSession.asStateFlow()

    private val _isDiceAnimating = MutableStateFlow(false)
    val isDiceAnimating: StateFlow<Boolean> = _isDiceAnimating.asStateFlow()

    private val _captureBurstColor = MutableStateFlow<PlayerColor?>(null)
    val captureBurstColor: StateFlow<PlayerColor?> = _captureBurstColor.asStateFlow()

    private val _localTurnSeconds = MutableStateFlow(25)
    val localTurnSeconds: StateFlow<Int> = _localTurnSeconds.asStateFlow()

    private var timerJob: Job? = null
    private var botTurnJob: Job? = null
    private var recordedRoomWins = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { firebaseUser ->
                repository.ensureUserAccount(firebaseUser).onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Failed to sync account"
                }
            }
        }
    }

    val userAccountState: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId)
            .toUiState("Failed to load profile")

    val walletTransactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeWalletTransactions(currentUserId)
            .toUiState("Failed to load transactions")

    val matchHistoryState: StateFlow<UiState<List<MatchHistoryEntry>>> =
        repository.observeMatchHistory(currentUserId)
            .toUiState("Failed to load match history")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard()
            .toUiState("Failed to load leaderboard")

    val openRoomsState: StateFlow<UiState<List<GameRoom>>> =
        repository.observeOpenRooms()
            .toUiState("Failed to load open rooms")

    val myRoomsState: StateFlow<UiState<List<GameRoom>>> =
        repository.observeMyRooms(currentUserId)
            .toUiState("Failed to load active rooms")

    val jurisdictionRulesState: StateFlow<UiState<List<JurisdictionRule>>> =
        repository.observeJurisdictionRules()
            .toUiState("Failed to load compliance rules")

    val auditLogsState: StateFlow<UiState<List<AuditLogEntry>>> =
        repository.observeAuditLogs(currentUserId, isAdminUser)
            .toUiState("Failed to load audit logs")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeMultiplayerRoomState: StateFlow<UiState<GameRoom?>> =
        _activeRoomId
            .flatMapLatest { roomId ->
                if (roomId == null) flowOf(null) else repository.observeRoom(roomId)
            }
            .toUiState("Failed to sync multiplayer room")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeRoomMovesState: StateFlow<UiState<List<GameMoveEvent>>> =
        _activeRoomId
            .flatMapLatest { roomId ->
                if (roomId == null) flowOf(emptyList()) else repository.observeRoomMoves(roomId)
            }
            .toUiState("Failed to sync room move log")

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("MainVM", fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundManager.soundEnabled = enabled
        _prefs.update { it.copy(soundEnabled = enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        soundManager.hapticsEnabled = enabled
        _prefs.update { it.copy(hapticsEnabled = enabled) }
    }

    fun setMusicAmbianceEnabled(enabled: Boolean) {
        _prefs.update { it.copy(musicAmbianceEnabled = enabled) }
    }

    fun setIsometric3DCamera(enabled: Boolean) {
        _prefs.update { it.copy(isometric3DCamera = enabled) }
    }

    fun setSelectedRegionCode(code: String) {
        _prefs.update { it.copy(selectedRegionCode = code) }
    }

    fun playTapSound() {
        soundManager.playButtonTap()
    }

    // --- Profile, Wallet, Rewards & Compliance Actions ---

    fun claimDailyReward() {
        viewModelScope.launch {
            soundManager.playButtonTap()
            repository.claimDailyReward(currentUserId)
                .onSuccess { amount ->
                    soundManager.playVictory()
                    _bannerMessage.value = "Claimed +$amount Promotional Royale Coins!"
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Daily reward already claimed." }
        }
    }

    fun claimAchievement(achievementId: String, reward: Long) {
        viewModelScope.launch {
            soundManager.playButtonTap()
            repository.claimAchievement(currentUserId, achievementId, reward)
                .onSuccess {
                    soundManager.playVictory()
                    _bannerMessage.value = "Achievement claimed: +$it Promo Coins!"
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Already claimed." }
        }
    }

    fun updateProfile(username: String, avatarId: String) {
        viewModelScope.launch {
            soundManager.playButtonTap()
            repository.updateProfile(currentUserId, username, avatarId)
                .onSuccess { _bannerMessage.value = "Royal profile updated!" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun updateResponsibleGamingLimits(
        dailyCoinLimit: Long,
        dailyTimeLimitMinutes: Long,
        selfExcludedDays: Int
    ) {
        viewModelScope.launch {
            soundManager.playButtonTap()
            val excludeUntil = if (selfExcludedDays > 0) {
                System.currentTimeMillis() + selfExcludedDays.toLong() * 24L * 3600_000L
            } else 0L
            repository.updateResponsibleGamingLimits(
                currentUserId,
                dailyCoinLimit,
                dailyTimeLimitMinutes,
                excludeUntil
            ).onSuccess {
                _bannerMessage.value = if (selfExcludedDays > 0) {
                    "Self-exclusion activated for $selfExcludedDays days."
                } else {
                    "Responsible gaming limits saved."
                }
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Failed to save limits."
            }
        }
    }

    fun submitKycRequest(ageConfirmed: Boolean) {
        viewModelScope.launch {
            soundManager.playButtonTap()
            repository.submitKycVerificationRequest(currentUserId, ageConfirmed)
                .onSuccess { _bannerMessage.value = "KYC verification request submitted for compliance review." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to submit verification." }
        }
    }

    // --- Admin Actions ---

    fun adminInitGlobalRule() {
        viewModelScope.launch {
            val defaultRule = JurisdictionRule(
                regionCode = "GLOBAL_FTP",
                regionName = "Global Free-to-Play Default",
                realMoneyEnabled = false,
                paidMatchesEnabled = false,
                withdrawalsEnabled = false,
                freeToPlayOnly = true,
                minAge = 18L,
                active = true,
                notes = "Real-money gaming, paid entries, and cash withdrawals disabled pending jurisdiction approval."
            )
            repository.adminUpsertJurisdictionRule(defaultRule)
                .onSuccess { _bannerMessage.value = "Compliance rule GLOBAL_FTP published." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Admin action failed." }
        }
    }

    fun adminToggleJurisdictionFreePlay(rule: JurisdictionRule, freeToPlayOnly: Boolean) {
        viewModelScope.launch {
            val updated = rule.copy(
                freeToPlayOnly = freeToPlayOnly,
                realMoneyEnabled = false,
                paidMatchesEnabled = false,
                withdrawalsEnabled = false,
                notes = if (freeToPlayOnly) {
                    "Strict Free-to-Play mode enforced."
                } else {
                    "Regulated preview flag enabled; payment processor integration required before real-money."
                }
            )
            repository.adminUpsertJurisdictionRule(updated)
                .onSuccess { _bannerMessage.value = "Updated ${rule.regionCode}." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun adminApproveVerification(targetUid: String, status: VerificationStatus) {
        viewModelScope.launch {
            repository.adminApproveVerification(targetUid, status)
                .onSuccess { _bannerMessage.value = "User verification updated to ${status.displayLabel}." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Verification update failed." }
        }
    }

    fun adminCancelRoom(roomId: String) {
        viewModelScope.launch {
            repository.adminCancelStalledRoom(roomId)
                .onSuccess { _bannerMessage.value = "Room $roomId cancelled." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Cancel failed." }
        }
    }

    // --- Matchmaking & Multiplayer Rooms ---

    fun createMultiplayerRoom(
        account: UserAccount,
        mode: GameMode,
        privateRoom: Boolean,
        maxPlayers: Int,
        fillWithBots: Boolean = false,
        onRoomReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            soundManager.playButtonTap()
            repository.createGameRoom(account, mode, privateRoom, maxPlayers, fillWithBots)
                .onSuccess { code ->
                    _practiceSession.value = null
                    _activeRoomId.value = code
                    onRoomReady(code)
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not create room." }
        }
    }

    fun joinMultiplayerRoom(account: UserAccount, roomCode: String, onRoomReady: (String) -> Unit) {
        viewModelScope.launch {
            soundManager.playButtonTap()
            repository.joinGameRoom(account, roomCode)
                .onSuccess { code ->
                    _practiceSession.value = null
                    _activeRoomId.value = code
                    onRoomReady(code)
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not join room." }
        }
    }

    fun openExistingRoom(roomId: String) {
        _practiceSession.value = null
        _activeRoomId.value = roomId
    }

    fun startMultiplayerRoomWithBots(roomId: String) {
        viewModelScope.launch {
            soundManager.playButtonTap()
            repository.startRoomWithBotsIfNeeded(roomId)
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to start room." }
        }
    }

    fun exitCurrentMatch() {
        timerJob?.cancel()
        botTurnJob?.cancel()
        _practiceSession.value = null
        _activeRoomId.value = null
    }

    // --- Practice Mode (Local 3D Engine + Smart AI Bots) ---

    fun startPracticeMatch(account: UserAccount, playerCount: Int) {
        soundManager.playButtonTap()
        _activeRoomId.value = null
        val seatUids = if (playerCount == 2) {
            listOf(currentUserId, "", "BOT_YELLOW", "")
        } else {
            listOf(currentUserId, "BOT_GREEN", "BOT_YELLOW", "BOT_BLUE")
        }
        val seatNames = if (playerCount == 2) {
            listOf(account.username, "", "Royal Bot", "")
        } else {
            listOf(account.username, "Emerald Bot", "Gold Bot", "Sapphire Bot")
        }
        val seatAvatars = if (playerCount == 2) {
            listOf(account.avatarId, "", "star_captain", "")
        } else {
            listOf(account.avatarId, "emerald_warden", "star_captain", "diamond_duke")
        }
        _practiceSession.value = ActiveGameSession(
            isPracticeMode = true,
            roomId = "PRAC_${System.currentTimeMillis()}",
            roomCode = "PRACTICE",
            mode = GameMode.PRACTICE,
            status = RoomStatus.ACTIVE,
            seatUids = seatUids,
            seatNames = seatNames,
            seatAvatars = seatAvatars,
            localPlayerColor = PlayerColor.RED,
            tokens = List(16) { -1 },
            currentTurnColor = PlayerColor.RED,
            turnPhase = TurnPhase.ROLL,
            lastActionBanner = "${account.username}'s turn — Roll the 3D Die!"
        )
        restartPracticeTimer()
    }

    private fun restartPracticeTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            _localTurnSeconds.value = 25
            while (_localTurnSeconds.value > 0) {
                delay(1000L)
                _localTurnSeconds.value = _localTurnSeconds.value - 1
            }
            val session = _practiceSession.value ?: return@launch
            if (session.status != RoomStatus.ACTIVE) return@launch
            val seatUid = session.seatUids.getOrNull(session.currentTurnColor.index) ?: ""
            if (seatUid == currentUserId && session.turnPhase == TurnPhase.ROLL) {
                rollDicePractice()
            } else if (seatUid == currentUserId && session.turnPhase == TurnPhase.MOVE) {
                session.validTokenIndices.firstOrNull()?.let { moveTokenPractice(it) }
            }
        }
    }

    fun rollDicePractice() {
        val session = _practiceSession.value ?: return
        if (session.status != RoomStatus.ACTIVE || session.turnPhase != TurnPhase.ROLL || _isDiceAnimating.value) return
        val currentSeatUid = session.seatUids.getOrNull(session.currentTurnColor.index) ?: ""
        if (currentSeatUid != currentUserId) return
        performPracticeRoll(session)
    }

    private fun performPracticeRoll(session: ActiveGameSession) {
        viewModelScope.launch {
            _isDiceAnimating.value = true
            soundManager.playDiceRoll()
            delay(520L)
            _isDiceAnimating.value = false

            val current = _practiceSession.value ?: return@launch
            val roll = LudoEngine.rollSecureDie(current.roomId, current.turnSequence)
            val activeColors = LudoEngine.activeColorsForSeats(current.seatUids)
            val validMoves = LudoEngine.getValidTokenIndices(current.tokens, current.currentTurnColor, roll.value)

            if (roll.value == 6 && current.consecutiveSixes >= 2) {
                val nextColor = LudoEngine.nextColor(current.currentTurnColor, activeColors)
                _practiceSession.value = current.copy(
                    lastDiceValue = roll.value,
                    diceHash = roll.digestHex,
                    consecutiveSixes = 0,
                    currentTurnColor = nextColor,
                    turnPhase = TurnPhase.ROLL,
                    validTokenIndices = emptyList(),
                    turnSequence = current.turnSequence + 1,
                    lastActionBanner = "Three 6s in a row! Turn forfeited to ${nextColor.label}."
                )
                triggerPracticeBotIfNeeded()
                return@launch
            }

            if (validMoves.isEmpty()) {
                val nextColor = LudoEngine.nextColor(current.currentTurnColor, activeColors)
                _practiceSession.value = current.copy(
                    lastDiceValue = roll.value,
                    diceHash = roll.digestHex,
                    consecutiveSixes = 0,
                    currentTurnColor = nextColor,
                    turnPhase = TurnPhase.ROLL,
                    validTokenIndices = emptyList(),
                    turnSequence = current.turnSequence + 1,
                    lastActionBanner = "${current.currentTurnColor.label} rolled ${roll.value} — No legal moves."
                )
                triggerPracticeBotIfNeeded()
                return@launch
            }

            // Auto-move if human has only 1 valid token? Better to let human tap if >1, or auto-move if bot!
            val updated = current.copy(
                lastDiceValue = roll.value,
                diceHash = roll.digestHex,
                turnPhase = TurnPhase.MOVE,
                validTokenIndices = validMoves,
                turnSequence = current.turnSequence + 1,
                lastActionBanner = "Rolled ${roll.value}! Select a glowing ${current.currentTurnColor.label} pawn."
            )
            _practiceSession.value = updated

            val seatUid = updated.seatUids.getOrNull(updated.currentTurnColor.index) ?: ""
            if (seatUid.startsWith("BOT_")) {
                delay(480L)
                val botChoice = LudoEngine.pickBestBotMove(
                    updated.tokens,
                    updated.currentTurnColor,
                    roll.value,
                    activeColors
                )
                if (botChoice != null) {
                    executePracticeMove(updated, botChoice)
                }
            } else if (validMoves.size == 1 && updated.tokens[updated.currentTurnColor.index * 4 + validMoves.first()] == -1) {
                // Smooth UX: still allow quick tap OR let player tap glowing token!
                restartPracticeTimer()
            } else {
                restartPracticeTimer()
            }
        }
    }

    fun moveTokenPractice(tokenIndex: Int) {
        val session = _practiceSession.value ?: return
        if (session.status != RoomStatus.ACTIVE || session.turnPhase != TurnPhase.MOVE) return
        val seatUid = session.seatUids.getOrNull(session.currentTurnColor.index) ?: ""
        if (seatUid != currentUserId) return
        if (tokenIndex !in session.validTokenIndices) return
        executePracticeMove(session, tokenIndex)
    }

    private fun executePracticeMove(session: ActiveGameSession, tokenIndex: Int) {
        val activeColors = LudoEngine.activeColorsForSeats(session.seatUids)
        val outcome = LudoEngine.applyMove(
            tokens = session.tokens,
            color = session.currentTurnColor,
            tokenIndex = tokenIndex,
            diceValue = session.lastDiceValue,
            consecutiveSixes = session.consecutiveSixes,
            activeColors = activeColors
        )

        if (outcome.capturedTokens.isNotEmpty()) {
            soundManager.playCapture()
            _captureBurstColor.value = outcome.capturedTokens.first().first
            viewModelScope.launch {
                delay(900L)
                _captureBurstColor.value = null
            }
        } else {
            soundManager.playTokenHop()
        }

        val won = outcome.winnerColor != null
        if (won) {
            soundManager.playVictory()
            timerJob?.cancel()
        }

        val newCaptures = session.capturesThisMatch +
            if (session.currentTurnColor == session.localPlayerColor) outcome.capturedTokens.size else 0

        val banner = when {
            won -> "${outcome.winnerColor.label} wins the Royal Crown!"
            outcome.capturedTokens.isNotEmpty() -> "${session.currentTurnColor.label} captured ${outcome.capturedTokens.first().first.label}! Bonus Roll!"
            outcome.reachedHomeGoal -> "${session.currentTurnColor.label} reached Home! Bonus Roll!"
            outcome.bonusTurn -> "${session.currentTurnColor.label} rolled 6! Bonus Roll!"
            else -> "${outcome.nextTurnColor.label}'s turn to roll."
        }

        val nextSession = session.copy(
            tokens = outcome.newTokens,
            currentTurnColor = outcome.nextTurnColor,
            turnPhase = if (won) TurnPhase.FINISHED else TurnPhase.ROLL,
            status = if (won) RoomStatus.FINISHED else RoomStatus.ACTIVE,
            consecutiveSixes = outcome.nextConsecutiveSixes,
            winnerColor = outcome.winnerColor,
            validTokenIndices = emptyList(),
            turnSequence = session.turnSequence + 1,
            capturesThisMatch = newCaptures,
            lastActionBanner = banner
        )
        _practiceSession.value = nextSession

        if (won) {
            viewModelScope.launch {
                repository.recordMatchCompletion(
                    userId = currentUserId,
                    roomId = nextSession.roomId,
                    mode = GameMode.PRACTICE,
                    playerColor = nextSession.localPlayerColor,
                    winnerColor = outcome.winnerColor,
                    totalTurns = nextSession.turnSequence.toInt(),
                    capturesMade = nextSession.capturesThisMatch
                ).onSuccess { (xp, coins) ->
                    _bannerMessage.value = "Match recorded: +$xp XP & +$coins Promo Coins!"
                }
            }
        } else {
            triggerPracticeBotIfNeeded()
        }
    }

    private fun triggerPracticeBotIfNeeded() {
        botTurnJob?.cancel()
        val session = _practiceSession.value ?: return
        if (session.status != RoomStatus.ACTIVE) return
        val seatUid = session.seatUids.getOrNull(session.currentTurnColor.index) ?: ""
        if (seatUid.startsWith("BOT_")) {
            botTurnJob = viewModelScope.launch {
                delay(650L)
                _practiceSession.value?.let { current ->
                    if (current.status == RoomStatus.ACTIVE && current.turnPhase == TurnPhase.ROLL) {
                        performPracticeRoll(current)
                    }
                }
            }
        } else {
            restartPracticeTimer()
        }
    }

    // --- Real-Time Multiplayer Actions (Firestore Transaction-Backed) ---

    fun rollDiceMultiplayer(room: GameRoom) {
        if (room.statusEnum != RoomStatus.ACTIVE || room.turnPhaseEnum != TurnPhase.ROLL || _isDiceAnimating.value) return
        val activeSeatUid = room.seatUids.getOrNull(room.turnColorEnum.index) ?: ""
        val canAct = activeSeatUid == currentUserId || (activeSeatUid.startsWith("BOT_") && room.hostUid == currentUserId)
        if (!canAct) return

        viewModelScope.launch {
            _isDiceAnimating.value = true
            soundManager.playDiceRoll()
            delay(480L)
            _isDiceAnimating.value = false

            val roll = LudoEngine.rollSecureDie(room.roomCode, room.turnSequence)
            val tokensInt = room.tokens.map { it.toInt() }
            val activeColors = LudoEngine.activeColorsForSeats(room.seatUids)
            val valid = LudoEngine.getValidTokenIndices(tokensInt, room.turnColorEnum, roll.value)

            if ((roll.value == 6 && room.consecutiveSixes >= 2L) || valid.isEmpty()) {
                val nextColor = LudoEngine.nextColor(room.turnColorEnum, activeColors)
                repository.commitMultiplayerTurnStep(
                    roomId = room.roomCode,
                    expectedSequence = room.turnSequence,
                    newTokens = tokensInt,
                    nextTurnColor = nextColor,
                    nextPhase = TurnPhase.ROLL,
                    diceValue = roll.value,
                    diceHash = roll.digestHex,
                    consecutiveSixes = 0,
                    winnerColor = null,
                    actionType = "PASS",
                    actorColor = room.turnColorEnum,
                    tokenIndex = -1,
                    fromPos = -1,
                    toPos = -1
                )
            } else {
                repository.commitMultiplayerTurnStep(
                    roomId = room.roomCode,
                    expectedSequence = room.turnSequence,
                    newTokens = tokensInt,
                    nextTurnColor = room.turnColorEnum,
                    nextPhase = TurnPhase.MOVE,
                    diceValue = roll.value,
                    diceHash = roll.digestHex,
                    consecutiveSixes = room.consecutiveSixes.toInt(),
                    winnerColor = null,
                    actionType = "ROLL",
                    actorColor = room.turnColorEnum,
                    tokenIndex = -1,
                    fromPos = -1,
                    toPos = -1
                )
            }
        }
    }

    fun moveTokenMultiplayer(room: GameRoom, tokenIndex: Int) {
        if (room.statusEnum != RoomStatus.ACTIVE || room.turnPhaseEnum != TurnPhase.MOVE) return
        val activeSeatUid = room.seatUids.getOrNull(room.turnColorEnum.index) ?: ""
        val canAct = activeSeatUid == currentUserId || (activeSeatUid.startsWith("BOT_") && room.hostUid == currentUserId)
        if (!canAct) return

        val tokensInt = room.tokens.map { it.toInt() }
        val activeColors = LudoEngine.activeColorsForSeats(room.seatUids)
        val valid = LudoEngine.getValidTokenIndices(tokensInt, room.turnColorEnum, room.lastDiceValue.toInt())
        if (tokenIndex !in valid) return

        val outcome = LudoEngine.applyMove(
            tokens = tokensInt,
            color = room.turnColorEnum,
            tokenIndex = tokenIndex,
            diceValue = room.lastDiceValue.toInt(),
            consecutiveSixes = room.consecutiveSixes.toInt(),
            activeColors = activeColors
        )

        if (outcome.capturedTokens.isNotEmpty()) {
            soundManager.playCapture()
            _captureBurstColor.value = outcome.capturedTokens.first().first
            viewModelScope.launch {
                delay(900L)
                _captureBurstColor.value = null
            }
        } else {
            soundManager.playTokenHop()
        }
        if (outcome.winnerColor != null) soundManager.playVictory()

        viewModelScope.launch {
            repository.commitMultiplayerTurnStep(
                roomId = room.roomCode,
                expectedSequence = room.turnSequence,
                newTokens = outcome.newTokens,
                nextTurnColor = outcome.nextTurnColor,
                nextPhase = if (outcome.winnerColor != null) TurnPhase.FINISHED else TurnPhase.ROLL,
                diceValue = room.lastDiceValue.toInt(),
                diceHash = room.diceHash,
                consecutiveSixes = outcome.nextConsecutiveSixes,
                winnerColor = outcome.winnerColor,
                actionType = if (outcome.winnerColor != null) "FINISH" else "MOVE",
                actorColor = room.turnColorEnum,
                tokenIndex = tokenIndex,
                fromPos = outcome.fromPos,
                toPos = outcome.toPos
            )
        }
    }

    fun handleBotOrFinishedMultiplayerRoom(room: GameRoom) {
        if (room.statusEnum == RoomStatus.FINISHED && room.winnerColor.isNotBlank() && room.roomCode !in recordedRoomWins) {
            recordedRoomWins.add(room.roomCode)
            val myColorIdx = room.seatUids.indexOf(currentUserId)
            val myColor = if (myColorIdx in 0..3) PlayerColor.entries[myColorIdx] else PlayerColor.RED
            val winColor = PlayerColor.fromRaw(room.winnerColor)
            viewModelScope.launch {
                repository.recordMatchCompletion(
                    userId = currentUserId,
                    roomId = room.roomCode,
                    mode = room.modeEnum,
                    playerColor = myColor,
                    winnerColor = winColor,
                    totalTurns = room.turnSequence.toInt(),
                    capturesMade = 0
                ).onSuccess { (xp, coins) ->
                    _bannerMessage.value = "Multiplayer Match Complete: +$xp XP & +$coins Promo Coins!"
                }
            }
            return
        }

        if (room.statusEnum == RoomStatus.ACTIVE && room.hostUid == currentUserId) {
            val activeSeatUid = room.seatUids.getOrNull(room.turnColorEnum.index) ?: ""
            if (activeSeatUid.startsWith("BOT_")) {
                botTurnJob?.cancel()
                botTurnJob = viewModelScope.launch {
                    delay(750L)
                    if (room.turnPhaseEnum == TurnPhase.ROLL) {
                        rollDiceMultiplayer(room)
                    } else if (room.turnPhaseEnum == TurnPhase.MOVE) {
                        val tokensInt = room.tokens.map { it.toInt() }
                        val activeColors = LudoEngine.activeColorsForSeats(room.seatUids)
                        val choice = LudoEngine.pickBestBotMove(
                            tokensInt,
                            room.turnColorEnum,
                            room.lastDiceValue.toInt(),
                            activeColors
                        )
                        if (choice != null) {
                            moveTokenMultiplayer(room, choice)
                        }
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        botTurnJob?.cancel()
    }
}
