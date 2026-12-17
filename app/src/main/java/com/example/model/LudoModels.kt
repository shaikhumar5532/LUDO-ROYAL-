package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PlayerColor(val index: Int, val label: String) {
    RED(0, "Red"),
    GREEN(1, "Green"),
    YELLOW(2, "Yellow"),
    BLUE(3, "Blue");

    companion object {
        fun fromRaw(raw: String?): PlayerColor =
            entries.firstOrNull { it.name == raw } ?: RED
    }
}

enum class GameMode(val label: String) {
    QUICK_MATCH("Quick Match"),
    FRIENDS("Play With Friends"),
    PRIVATE("Private Room"),
    PRACTICE("Practice Mode");

    companion object {
        fun fromRaw(raw: String?): GameMode =
            entries.firstOrNull { it.name == raw } ?: QUICK_MATCH
    }
}

enum class TurnPhase {
    ROLL, MOVE, FINISHED;

    companion object {
        fun fromRaw(raw: String?): TurnPhase =
            entries.firstOrNull { it.name == raw } ?: ROLL
    }
}

enum class RoomStatus {
    WAITING, ACTIVE, FINISHED, CANCELLED;

    companion object {
        fun fromRaw(raw: String?): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

enum class VerificationStatus(val displayLabel: String) {
    UNVERIFIED("Unverified"),
    EMAIL_VERIFIED("Email Verified"),
    KYC_PENDING("KYC Pending Review"),
    VERIFIED("Verified 18+");

    companion object {
        fun fromRaw(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: UNVERIFIED
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "RoyalePlayer",
    val email: String = "",
    val avatarId: String = "crown_gold",
    val level: Long = 1L,
    val xp: Long = 0L,
    val totalGames: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val promotionalCoins: Long = 250L,
    val verificationStatus: String = VerificationStatus.EMAIL_VERIFIED.name,
    val ageConfirmed: Boolean = true,
    val dailyCoinLimit: Long = 2000L,
    val dailyTimeLimitMinutes: Long = 120L,
    val selfExcludedUntilEpochMs: Long = 0L,
    val lastDailyClaimDay: String = "",
    val dailyStreak: Long = 0L,
    val unlockedAchievements: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val winRatePercent: Int
        get() = if (totalGames <= 0L) 0 else ((wins * 100L) / totalGames).toInt()

    val xpInCurrentLevel: Long
        get() = xp % 500L

    val xpForNextLevel: Long
        get() = 500L

    val verificationEnum: VerificationStatus
        get() = VerificationStatus.fromRaw(verificationStatus)

    val selfExcludedActive: Boolean
        get() = selfExcludedUntilEpochMs > System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val idempotencyKey: String = "",
    val type: String = "PROMO_GRANT",
    val amount: Long = 0L,
    val balanceAfter: Long = 0L,
    val currency: String = "PROMO_COINS",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomId: String = "",
    val mode: String = GameMode.PRACTICE.name,
    val playerColor: String = PlayerColor.RED.name,
    val winnerColor: String = PlayerColor.RED.name,
    val won: Boolean = false,
    val xpEarned: Long = 0L,
    val coinsEarned: Long = 0L,
    val totalTurns: Long = 0L,
    val capturesMade: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val avatarId: String = "crown_gold",
    val level: Long = 1L,
    val xp: Long = 0L,
    val wins: Long = 0L,
    val totalGames: Long = 0L,
    val dailyXp: Long = 0L,
    val weeklyXp: Long = 0L,
    val monthlyXp: Long = 0L,
    val publicProfile: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val mode: String = GameMode.QUICK_MATCH.name,
    val privateRoom: Boolean = false,
    val maxPlayers: Long = 4L,
    val status: String = RoomStatus.WAITING.name,
    val memberUids: List<String> = emptyList(),
    val seatUids: List<String> = listOf("", "", "", ""),
    val seatNames: List<String> = listOf("", "", "", ""),
    val seatAvatars: List<String> = listOf("", "", "", ""),
    val tokens: List<Long> = List(16) { -1L },
    val currentTurnColor: String = PlayerColor.RED.name,
    val turnPhase: String = TurnPhase.ROLL.name,
    val lastDiceValue: Long = 0L,
    val diceHash: String = "",
    val consecutiveSixes: Long = 0L,
    val turnSequence: Long = 0L,
    val winnerColor: String = "",
    val turnDeadlineEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val turnColorEnum: PlayerColor get() = PlayerColor.fromRaw(currentTurnColor)
    val turnPhaseEnum: TurnPhase get() = TurnPhase.fromRaw(turnPhase)
    val statusEnum: RoomStatus get() = RoomStatus.fromRaw(status)
    val modeEnum: GameMode get() = GameMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class GameMoveEvent(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val actorUid: String = "",
    val memberUids: List<String> = emptyList(),
    val moveNumber: Long = 0L,
    val playerColor: String = PlayerColor.RED.name,
    val actionType: String = "ROLL",
    val diceValue: Long = 0L,
    val diceHash: String = "",
    val tokenIndex: Long = -1L,
    val fromPos: Long = -1L,
    val toPos: Long = -1L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JurisdictionRule(
    @DocumentId val id: String = "",
    val regionCode: String = "GLOBAL_FTP",
    val regionName: String = "Global Free-to-Play",
    val realMoneyEnabled: Boolean = false,
    val paidMatchesEnabled: Boolean = false,
    val withdrawalsEnabled: Boolean = false,
    val freeToPlayOnly: Boolean = true,
    val minAge: Long = 18L,
    val active: Boolean = true,
    val notes: String = "Real-money gaming, paid entries, and cash withdrawals are disabled pending regulatory approval.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "COMPLIANCE",
    val action: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val coinReward: Long,
    val requirementLabel: String,
    val isEligible: (UserAccount) -> Boolean
)

val RoyaleAchievements = listOf(
    AchievementDef(
        id = "first_match",
        title = "First Royal Roll",
        description = "Complete your first Ludo Royale 3D match.",
        coinReward = 100L,
        requirementLabel = "1 Match",
        isEligible = { it.totalGames >= 1L }
    ),
    AchievementDef(
        id = "first_victory",
        title = "Crown Victor",
        description = "Claim victory in any 2P or 4P Ludo match.",
        coinReward = 200L,
        requirementLabel = "1 Win",
        isEligible = { it.wins >= 1L }
    ),
    AchievementDef(
        id = "royal_veteran",
        title = "Royal Veteran",
        description = "Win 5 matches across Quick Match, Friends, or Practice.",
        coinReward = 400L,
        requirementLabel = "5 Wins",
        isEligible = { it.wins >= 5L }
    ),
    AchievementDef(
        id = "level_five",
        title = "Grand Strategist",
        description = "Reach Crown Level 5 through XP progression.",
        coinReward = 350L,
        requirementLabel = "Level 5",
        isEligible = { it.level >= 5L }
    ),
    AchievementDef(
        id = "fair_play_verified",
        title = "Compliance Guardian",
        description = "Confirm 18+ eligibility and configure responsible gaming limits.",
        coinReward = 150L,
        requirementLabel = "18+ & Limits",
        isEligible = { it.ageConfirmed && it.dailyCoinLimit > 0L }
    )
)

val DailyStreakRewards = listOf(100L, 150L, 200L, 250L, 300L, 400L, 600L)
