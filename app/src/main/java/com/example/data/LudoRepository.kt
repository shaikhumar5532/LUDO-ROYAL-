package com.example.data

import com.example.engine.LudoEngine
import com.example.model.AuditLogEntry
import com.example.model.DailyStreakRewards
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

class LudoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun utcDayString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun safeUsername(raw: String?): String {
        val cleaned = (raw ?: "RoyalePlayer").trim().replace(Regex("\\s+"), " ")
        return when {
            cleaned.length < 2 -> "RoyalePlayer"
            cleaned.length > 30 -> cleaned.take(30)
            else -> cleaned
        }
    }

    suspend fun ensureUserAccount(firebaseUser: FirebaseUser): Result<UserAccount> {
        val uid = firebaseUser.uid
        val userDoc = db.collection("users").document(uid)
        return try {
            val existing = userDoc.get().await()
            if (existing.exists()) {
                val account = existing.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserAccount(userId = uid, username = safeUsername(firebaseUser.displayName), email = firebaseUser.email ?: "")
                return Result.success(account)
            }

            val username = safeUsername(firebaseUser.displayName ?: firebaseUser.email?.substringBefore("@"))
            val email = firebaseUser.email ?: ""
            val verStatus = if (firebaseUser.isEmailVerified) {
                VerificationStatus.EMAIL_VERIFIED.name
            } else {
                VerificationStatus.UNVERIFIED.name
            }

            val userPayload = mapOf(
                "userId" to uid,
                "username" to username,
                "email" to email,
                "avatarId" to "crown_gold",
                "level" to 1L,
                "xp" to 0L,
                "totalGames" to 0L,
                "wins" to 0L,
                "losses" to 0L,
                "promotionalCoins" to 250L,
                "verificationStatus" to verStatus,
                "ageConfirmed" to true,
                "dailyCoinLimit" to 2000L,
                "dailyTimeLimitMinutes" to 120L,
                "selfExcludedUntilEpochMs" to 0L,
                "lastDailyClaimDay" to "",
                "dailyStreak" to 0L,
                "unlockedAchievements" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val lbPayload = mapOf(
                "userId" to uid,
                "username" to username,
                "avatarId" to "crown_gold",
                "level" to 1L,
                "xp" to 0L,
                "wins" to 0L,
                "totalGames" to 0L,
                "dailyXp" to 0L,
                "weeklyXp" to 0L,
                "monthlyXp" to 0L,
                "publicProfile" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val welcomeTxPayload = mapOf(
                "userId" to uid,
                "idempotencyKey" to "welcome_$uid",
                "type" to "PROMO_GRANT",
                "amount" to 250L,
                "balanceAfter" to 250L,
                "currency" to "PROMO_COINS",
                "description" to "Welcome Promotional Royale Coins (Non-Withdrawable)",
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(userDoc, userPayload)
            batch.set(db.collection("leaderboards").document(uid), lbPayload)
            batch.set(userDoc.collection("wallet_transactions").document("welcome_$uid"), welcomeTxPayload)
            batch.commit().await()

            Result.success(
                UserAccount(
                    id = uid,
                    userId = uid,
                    username = username,
                    email = email,
                    promotionalCoins = 250L,
                    verificationStatus = verStatus
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, userId); throw error }
        )
    }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val path = "users/$userId/wallet_transactions"
        emitAll(
            db.collection("users").document(userId).collection("wallet_transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchHistoryEntry>> = flow {
        val path = "users/$userId/match_history"
        emitAll(
            db.collection("users").document(userId).collection("match_history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(MatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboards"
        emitAll(
            db.collection("leaderboards")
                .whereEqualTo("publicProfile", true)
                .orderBy("xp", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { it.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeOpenRooms(): Flow<List<GameRoom>> = flow {
        val uid = requireUserId()
        val path = "game_rooms"
        emitAll(
            db.collection("game_rooms")
                .whereEqualTo("privateRoom", false)
                .whereEqualTo("status", RoomStatus.WAITING.name)
                .limit(20)
                .snapshots()
                .map { it.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeMyRooms(userId: String): Flow<List<GameRoom>> = flow {
        val path = "game_rooms"
        emitAll(
            db.collection("game_rooms")
                .whereArrayContains("memberUids", userId)
                .limit(15)
                .snapshots()
                .map { it.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeRoom(roomId: String): Flow<GameRoom?> = flow {
        val uid = requireUserId()
        val path = "game_rooms/$roomId"
        emitAll(
            db.collection("game_rooms").document(roomId)
                .snapshots()
                .map { it.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid); throw error }
        )
    }

    fun observeRoomMoves(roomId: String): Flow<List<GameMoveEvent>> = flow {
        val uid = requireUserId()
        val path = "game_rooms/$roomId/moves"
        emitAll(
            db.collection("game_rooms").document(roomId).collection("moves")
                .whereArrayContains("memberUids", uid)
                .orderBy("moveNumber", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { it.toObjects(GameMoveEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeJurisdictionRules(): Flow<List<JurisdictionRule>> = flow {
        val uid = requireUserId()
        val path = "jurisdiction_rules"
        emitAll(
            db.collection("jurisdiction_rules")
                .whereEqualTo("active", true)
                .snapshots()
                .map { it.toObjects(JurisdictionRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeAuditLogs(userId: String, isAdmin: Boolean): Flow<List<AuditLogEntry>> = flow {
        val path = "audit_logs"
        val query = if (isAdmin) {
            db.collection("audit_logs").orderBy("createdAt", Query.Direction.DESCENDING).limit(40)
        } else {
            db.collection("audit_logs").whereEqualTo("userId", userId).orderBy("createdAt", Query.Direction.DESCENDING).limit(20)
        }
        emitAll(
            query.snapshots()
                .map { it.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    suspend fun updateProfile(userId: String, username: String, avatarId: String): Result<Unit> {
        val cleanName = safeUsername(username)
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile update" }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf("username" to cleanName, "avatarId" to avatarId, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("leaderboards").document(uid),
                mapOf("username" to cleanName, "avatarId" to avatarId, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(userId: String): Result<Long> {
        val today = utcDayString()
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("wallet_transactions").document("daily_${today}_$uid")

            val reward = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val lastDay = snap.getString("lastDailyClaimDay") ?: ""
                if (lastDay == today) {
                    throw IllegalStateException("Today's daily reward has already been claimed.")
                }
                val currentStreak = (snap.getLong("dailyStreak") ?: 0L).toInt()
                val nextStreak = (currentStreak % 7) + 1
                val amount = DailyStreakRewards[(nextStreak - 1).coerceIn(0, 6)]
                val currentCoins = snap.getLong("promotionalCoins") ?: 0L
                val newBalance = currentCoins + amount

                tx.update(
                    userRef,
                    mapOf(
                        "promotionalCoins" to newBalance,
                        "lastDailyClaimDay" to today,
                        "dailyStreak" to nextStreak.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to "daily_${today}_$uid",
                        "type" to "DAILY_REWARD",
                        "amount" to amount,
                        "balanceAfter" to newBalance,
                        "currency" to "PROMO_COINS",
                        "description" to "Daily Streak Day $nextStreak Reward (Free Promo Coins)",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                amount
            }.await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimAchievement(userId: String, achievementId: String, coinReward: Long): Result<Long> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("wallet_transactions").document("ach_${achievementId}_$uid")

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val unlocked = (snap.get("unlockedAchievements") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: emptyList()
                if (achievementId in unlocked) {
                    throw IllegalStateException("Achievement reward already claimed.")
                }
                val currentCoins = snap.getLong("promotionalCoins") ?: 0L
                val newBalance = currentCoins + coinReward
                tx.update(
                    userRef,
                    mapOf(
                        "promotionalCoins" to newBalance,
                        "unlockedAchievements" to (unlocked + achievementId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to "ach_${achievementId}_$uid",
                        "type" to "ACHIEVEMENT_BONUS",
                        "amount" to coinReward,
                        "balanceAfter" to newBalance,
                        "currency" to "PROMO_COINS",
                        "description" to "Achievement unlocked: $achievementId",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(coinReward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateResponsibleGamingLimits(
        userId: String,
        dailyCoinLimit: Long,
        dailyTimeLimitMinutes: Long,
        selfExcludedUntilEpochMs: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clampedCoins = dailyCoinLimit.coerceIn(0L, 100000L)
            val clampedTime = dailyTimeLimitMinutes.coerceIn(15L, 480L)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "dailyCoinLimit" to clampedCoins,
                    "dailyTimeLimitMinutes" to clampedTime,
                    "selfExcludedUntilEpochMs" to selfExcludedUntilEpochMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logRef = db.collection("audit_logs").document()
            batch.set(
                logRef,
                mapOf(
                    "userId" to uid,
                    "category" to "COMPLIANCE",
                    "action" to "RESPONSIBLE_GAMING_UPDATE",
                    "details" to "Daily coin limit=$clampedCoins, time limit=${clampedTime}m, selfExclusionUntil=$selfExcludedUntilEpochMs",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitKycVerificationRequest(userId: String, ageConfirmed: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "ageConfirmed" to ageConfirmed,
                    "verificationStatus" to VerificationStatus.KYC_PENDING.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "userId" to uid,
                    "category" to "COMPLIANCE",
                    "action" to "KYC_SUBMISSION",
                    "details" to "User submitted 18+ age attestation & KYC verification request.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            append("LR")
            repeat(6) { append(chars[Random.nextInt(chars.length)]) }
        }
    }

    suspend fun createGameRoom(
        account: UserAccount,
        mode: GameMode,
        privateRoom: Boolean,
        maxPlayers: Int,
        fillWithBots: Boolean = false
    ): Result<String> {
        val uid = requireUserId()
        if (account.selfExcludedActive) {
            return Result.failure(IllegalStateException("Self-exclusion cool-off is active on your account."))
        }
        val roomCode = generateRoomCode()
        val roomRef = db.collection("game_rooms").document(roomCode)
        return try {
            val seatUids = mutableListOf(uid, "", "", "")
            val seatNames = mutableListOf(account.username, "", "", "")
            val seatAvatars = mutableListOf(account.avatarId, "", "", "")
            var status = RoomStatus.WAITING.name

            if (fillWithBots) {
                if (maxPlayers == 2) {
                    seatUids[2] = "BOT_YELLOW"
                    seatNames[2] = "Royal Bot"
                    seatAvatars[2] = "sapphire_knight"
                } else {
                    seatUids[1] = "BOT_GREEN"
                    seatNames[1] = "Emerald Bot"
                    seatAvatars[1] = "emerald_warden"
                    seatUids[2] = "BOT_YELLOW"
                    seatNames[2] = "Gold Bot"
                    seatAvatars[2] = "star_captain"
                    seatUids[3] = "BOT_BLUE"
                    seatNames[3] = "Sapphire Bot"
                    seatAvatars[3] = "diamond_duke"
                }
                status = RoomStatus.ACTIVE.name
            }

            val payload = mapOf(
                "roomCode" to roomCode,
                "hostUid" to uid,
                "mode" to mode.name,
                "privateRoom" to privateRoom,
                "maxPlayers" to maxPlayers.toLong(),
                "status" to status,
                "memberUids" to listOf(uid),
                "seatUids" to seatUids,
                "seatNames" to seatNames,
                "seatAvatars" to seatAvatars,
                "tokens" to List(16) { -1L },
                "currentTurnColor" to PlayerColor.RED.name,
                "turnPhase" to TurnPhase.ROLL.name,
                "lastDiceValue" to 0L,
                "diceHash" to "",
                "consecutiveSixes" to 0L,
                "turnSequence" to 0L,
                "winnerColor" to "",
                "turnDeadlineEpochMs" to (System.currentTimeMillis() + 25000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(payload).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "game_rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun joinGameRoom(account: UserAccount, roomCodeInput: String): Result<String> {
        val uid = requireUserId()
        if (account.selfExcludedActive) {
            return Result.failure(IllegalStateException("Self-exclusion cool-off is active on your account."))
        }
        val roomCode = roomCodeInput.trim().uppercase(Locale.US)
        if (roomCode.length < 4 || !roomCode.matches(Regex("^[A-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid room code."))
        }
        val roomRef = db.collection("game_rooms").document(roomCode)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) throw IllegalStateException("Room $roomCode not found.")
                val status = snap.getString("status") ?: RoomStatus.WAITING.name
                val memberUids = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                if (uid in memberUids) return@runTransaction roomCode
                if (status != RoomStatus.WAITING.name) throw IllegalStateException("Match already started or finished.")
                val maxPlayers = (snap.getLong("maxPlayers") ?: 4L).toInt()
                if (memberUids.size >= maxPlayers) throw IllegalStateException("Room $roomCode is already full.")

                val seatUids = ((snap.get("seatUids") as? List<*>)?.filterIsInstance<String>() ?: listOf("", "", "", "")).toMutableList()
                val seatNames = ((snap.get("seatNames") as? List<*>)?.filterIsInstance<String>() ?: listOf("", "", "", "")).toMutableList()
                val seatAvatars = ((snap.get("seatAvatars") as? List<*>)?.filterIsInstance<String>() ?: listOf("", "", "", "")).toMutableList()

                val preferredOrder = if (maxPlayers == 2) listOf(2, 1, 3) else listOf(1, 2, 3)
                val targetSeat = preferredOrder.firstOrNull { seatUids.getOrNull(it).isNullOrBlank() }
                    ?: throw IllegalStateException("No available seats.")

                seatUids[targetSeat] = uid
                seatNames[targetSeat] = account.username
                seatAvatars[targetSeat] = account.avatarId

                val newMembers = memberUids + uid
                val newStatus = if (newMembers.size >= maxPlayers) RoomStatus.ACTIVE.name else RoomStatus.WAITING.name

                tx.update(
                    roomRef,
                    mapOf(
                        "memberUids" to newMembers,
                        "seatUids" to seatUids,
                        "seatNames" to seatNames,
                        "seatAvatars" to seatAvatars,
                        "status" to newStatus,
                        "currentTurnColor" to PlayerColor.RED.name,
                        "turnDeadlineEpochMs" to (System.currentTimeMillis() + 25000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                roomCode
            }.await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "game_rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun startRoomWithBotsIfNeeded(roomId: String): Result<Unit> {
        val uid = requireUserId()
        val roomRef = db.collection("game_rooms").document(roomId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) throw IllegalStateException("Room not found")
                if (snap.getString("hostUid") != uid) throw IllegalStateException("Only the room host can start.")
                val maxPlayers = (snap.getLong("maxPlayers") ?: 4L).toInt()
                val seatUids = ((snap.get("seatUids") as? List<*>)?.filterIsInstance<String>() ?: listOf("", "", "", "")).toMutableList()
                val seatNames = ((snap.get("seatNames") as? List<*>)?.filterIsInstance<String>() ?: listOf("", "", "", "")).toMutableList()
                val seatAvatars = ((snap.get("seatAvatars") as? List<*>)?.filterIsInstance<String>() ?: listOf("", "", "", "")).toMutableList()
                val seatsToFill = if (maxPlayers == 2) listOf(0, 2) else listOf(0, 1, 2, 3)
                val botLabels = listOf("Royal Bot", "Emerald Bot", "Gold Bot", "Sapphire Bot")
                val botAvatars = listOf("crown_gold", "emerald_warden", "star_captain", "diamond_duke")
                for (seat in seatsToFill) {
                    if (seatUids[seat].isBlank()) {
                        seatUids[seat] = "BOT_${PlayerColor.entries[seat].name}"
                        seatNames[seat] = botLabels[seat]
                        seatAvatars[seat] = botAvatars[seat]
                    }
                }
                tx.update(
                    roomRef,
                    mapOf(
                        "seatUids" to seatUids,
                        "seatNames" to seatNames,
                        "seatAvatars" to seatAvatars,
                        "status" to RoomStatus.ACTIVE.name,
                        "currentTurnColor" to PlayerColor.RED.name,
                        "turnDeadlineEpochMs" to (System.currentTimeMillis() + 25000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "game_rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun commitMultiplayerTurnStep(
        roomId: String,
        expectedSequence: Long,
        newTokens: List<Int>,
        nextTurnColor: PlayerColor,
        nextPhase: TurnPhase,
        diceValue: Int,
        diceHash: String,
        consecutiveSixes: Int,
        winnerColor: PlayerColor?,
        actionType: String,
        actorColor: PlayerColor,
        tokenIndex: Int,
        fromPos: Int,
        toPos: Int
    ): Result<Unit> {
        val uid = requireUserId()
        val roomRef = db.collection("game_rooms").document(roomId)
        val moveRef = roomRef.collection("moves").document("seq_${expectedSequence + 1}")
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) throw IllegalStateException("Room does not exist")
                val currentSeq = snap.getLong("turnSequence") ?: 0L
                if (currentSeq != expectedSequence) {
                    throw IllegalStateException("Turn already processed; syncing latest board state.")
                }
                val members = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val newStatus = if (winnerColor != null) RoomStatus.FINISHED.name else RoomStatus.ACTIVE.name

                tx.update(
                    roomRef,
                    mapOf(
                        "tokens" to newTokens.map { it.toLong() },
                        "currentTurnColor" to nextTurnColor.name,
                        "turnPhase" to nextPhase.name,
                        "lastDiceValue" to diceValue.toLong(),
                        "diceHash" to diceHash,
                        "consecutiveSixes" to consecutiveSixes.toLong(),
                        "turnSequence" to (currentSeq + 1L),
                        "winnerColor" to (winnerColor?.name ?: ""),
                        "status" to newStatus,
                        "turnDeadlineEpochMs" to (System.currentTimeMillis() + 25000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    moveRef,
                    mapOf(
                        "roomId" to roomId,
                        "actorUid" to uid,
                        "memberUids" to members,
                        "moveNumber" to (currentSeq + 1L),
                        "playerColor" to actorColor.name,
                        "actionType" to actionType,
                        "diceValue" to diceValue.toLong(),
                        "diceHash" to diceHash,
                        "tokenIndex" to tokenIndex.toLong(),
                        "fromPos" to fromPos.toLong(),
                        "toPos" to toPos.toLong(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "game_rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun recordMatchCompletion(
        userId: String,
        roomId: String,
        mode: GameMode,
        playerColor: PlayerColor,
        winnerColor: PlayerColor,
        totalTurns: Int,
        capturesMade: Int
    ): Result<Pair<Long, Long>> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val won = playerColor == winnerColor
            val xpEarned = if (won) 180L + (capturesMade * 25L) else 65L + (capturesMade * 15L)
            val coinsEarned = if (won) 150L else 35L

            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboards").document(uid)
            val historyRef = userRef.collection("match_history").document("match_${roomId}_$uid")
            val txRef = userRef.collection("wallet_transactions").document("match_${roomId}_$uid")

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val existingMatch = tx.get(historyRef)
                if (existingMatch.exists()) return@runTransaction

                val currentXp = userSnap.getLong("xp") ?: 0L
                val newXp = currentXp + xpEarned
                val newLevel = (newXp / 500L) + 1L
                val totalGames = (userSnap.getLong("totalGames") ?: 0L) + 1L
                val wins = (userSnap.getLong("wins") ?: 0L) + (if (won) 1L else 0L)
                val losses = (userSnap.getLong("losses") ?: 0L) + (if (won) 0L else 1L)
                val coins = (userSnap.getLong("promotionalCoins") ?: 0L) + coinsEarned
                val username = userSnap.getString("username") ?: "RoyalePlayer"
                val avatarId = userSnap.getString("avatarId") ?: "crown_gold"

                tx.update(
                    userRef,
                    mapOf(
                        "xp" to newXp,
                        "level" to newLevel,
                        "totalGames" to totalGames,
                        "wins" to wins,
                        "losses" to losses,
                        "promotionalCoins" to coins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    lbRef,
                    mapOf(
                        "userId" to uid,
                        "username" to username,
                        "avatarId" to avatarId,
                        "level" to newLevel,
                        "xp" to newXp,
                        "wins" to wins,
                        "totalGames" to totalGames,
                        "dailyXp" to xpEarned,
                        "weeklyXp" to newXp,
                        "monthlyXp" to newXp,
                        "publicProfile" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    historyRef,
                    mapOf(
                        "userId" to uid,
                        "roomId" to roomId,
                        "mode" to mode.name,
                        "playerColor" to playerColor.name,
                        "winnerColor" to winnerColor.name,
                        "won" to won,
                        "xpEarned" to xpEarned,
                        "coinsEarned" to coinsEarned,
                        "totalTurns" to totalTurns.toLong(),
                        "capturesMade" to capturesMade.toLong(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to "match_${roomId}_$uid",
                        "type" to "MATCH_REWARD",
                        "amount" to coinsEarned,
                        "balanceAfter" to coins,
                        "currency" to "PROMO_COINS",
                        "description" to "${mode.label} ${if (won) "Victory" else "Participation"} Promo Bonus",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(xpEarned to coinsEarned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Admin & Compliance Governance Actions ---

    suspend fun adminUpsertJurisdictionRule(rule: JurisdictionRule): Result<Unit> {
        val uid = requireUserId()
        val path = "jurisdiction_rules/${rule.regionCode}"
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("jurisdiction_rules").document(rule.regionCode),
                mapOf(
                    "regionCode" to rule.regionCode,
                    "regionName" to rule.regionName,
                    "realMoneyEnabled" to rule.realMoneyEnabled,
                    "paidMatchesEnabled" to rule.paidMatchesEnabled,
                    "withdrawalsEnabled" to rule.withdrawalsEnabled,
                    "freeToPlayOnly" to rule.freeToPlayOnly,
                    "minAge" to rule.minAge,
                    "active" to rule.active,
                    "notes" to rule.notes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "userId" to uid,
                    "category" to "ADMIN",
                    "action" to "JURISDICTION_RULE_UPSERT",
                    "details" to "Updated ${rule.regionCode}: freeToPlayOnly=${rule.freeToPlayOnly}, realMoney=${rule.realMoneyEnabled}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminApproveVerification(targetUserId: String, status: VerificationStatus): Result<Unit> {
        val adminUid = requireUserId()
        val path = "users/$targetUserId"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUserId),
                mapOf(
                    "verificationStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "userId" to adminUid,
                    "category" to "ADMIN",
                    "action" to "KYC_STATUS_SET",
                    "details" to "Admin set verification=$status for targetUid=$targetUserId",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCancelStalledRoom(roomId: String): Result<Unit> {
        val adminUid = requireUserId()
        val path = "game_rooms/$roomId"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("game_rooms").document(roomId),
                mapOf(
                    "status" to RoomStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "userId" to adminUid,
                    "category" to "ADMIN",
                    "action" to "ROOM_MODERATION_CANCEL",
                    "details" to "Cancelled stalled room $roomId (dice/outcome untouched).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
