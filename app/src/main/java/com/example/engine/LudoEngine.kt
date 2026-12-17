package com.example.engine

import com.example.model.PlayerColor
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Authoritative 4-player classic Ludo engine.
 *
 * Token progress encoding per player (4 tokens each, 16 total in list):
 *  -1     = In starting yard/base
 *  0..50  = Main 52-cell outer loop (offset by player's start index)
 *  51..55 = Private 5-cell colored home stretch
 *  56     = Center Royal Home Goal (finished!)
 */
object LudoEngine {

    private val secureRandom = SecureRandom()

    /**
     * Global outer-track indices (0..51) that are star/start safe zones.
     * Start squares: Red=0, Green=13, Yellow=26, Blue=39
     * Star squares: 8, 21, 34, 47
     */
    val SAFE_GLOBAL_CELLS: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    /**
     * 52 outer-track cells mapped as (row, col) on a 15x15 grid (0..14).
     * Index 0 = Red start (6, 1), moving clockwise around the cross.
     */
    val OUTER_TRACK_COORDS: List<Pair<Int, Int>> = listOf(
        // Red arm top row moving right (0..4) -> (6,1)..(6,5)
        6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5,
        // Up into Green arm left column (5..10) -> (5,6)..(0,6)
        5 to 6, 4 to 6, 3 to 6, 2 to 6, 1 to 6, 0 to 6,
        // Top middle turn (11)
        0 to 7,
        // Down Green arm right column (12..17) -> (0,8)..(5,8)
        0 to 8, 1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8,
        // Right into Yellow arm top row (18..23) -> (6,9)..(6,14)
        6 to 9, 6 to 10, 6 to 11, 6 to 12, 6 to 13, 6 to 14,
        // Right middle turn (24)
        7 to 14,
        // Left along Yellow arm bottom row (25..30) -> (8,14)..(8,9)
        8 to 14, 8 to 13, 8 to 12, 8 to 11, 8 to 10, 8 to 9,
        // Down into Blue arm right column (31..36) -> (9,8)..(14,8)
        9 to 8, 10 to 8, 11 to 8, 12 to 8, 13 to 8, 14 to 8,
        // Bottom middle turn (37)
        14 to 7,
        // Up Blue arm left column (38..43) -> (14,6)..(9,6)
        14 to 6, 13 to 6, 12 to 6, 11 to 6, 10 to 6, 9 to 6,
        // Left along Red arm bottom row (44..49) -> (8,5)..(8,0)
        8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0,
        // Left middle turn (50) and Red entry before start (51)
        7 to 0, 6 to 0
    )

    private val START_OFFSETS = mapOf(
        PlayerColor.RED to 0,
        PlayerColor.GREEN to 13,
        PlayerColor.YELLOW to 26,
        PlayerColor.BLUE to 39
    )

    val HOME_STRETCH_COORDS: Map<PlayerColor, List<Pair<Int, Int>>> = mapOf(
        PlayerColor.RED to listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),
        PlayerColor.GREEN to listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),
        PlayerColor.YELLOW to listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9),
        PlayerColor.BLUE to listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7)
    )

    val HOME_GOAL_COORDS: Map<PlayerColor, Pair<Float, Float>> = mapOf(
        PlayerColor.RED to (7f to 6.15f),
        PlayerColor.GREEN to (6.15f to 7f),
        PlayerColor.YELLOW to (7f to 7.85f),
        PlayerColor.BLUE to (7.85f to 7f)
    )

    val YARD_COORDS: Map<PlayerColor, List<Pair<Float, Float>>> = mapOf(
        PlayerColor.RED to listOf(1.6f to 1.6f, 1.6f to 3.4f, 3.4f to 1.6f, 3.4f to 3.4f),
        PlayerColor.GREEN to listOf(1.6f to 10.6f, 1.6f to 12.4f, 3.4f to 10.6f, 3.4f to 12.4f),
        PlayerColor.YELLOW to listOf(10.6f to 10.6f, 10.6f to 12.4f, 12.4f to 10.6f, 12.4f to 12.4f),
        PlayerColor.BLUE to listOf(10.6f to 1.6f, 10.6f to 3.4f, 12.4f to 1.6f, 12.4f to 3.4f)
    )

    data class DiceRollResult(
        val value: Int,
        val digestHex: String
    )

    data class MoveOutcome(
        val newTokens: List<Int>,
        val fromPos: Int,
        val toPos: Int,
        val capturedTokens: List<Pair<PlayerColor, Int>>,
        val reachedHomeGoal: Boolean,
        val bonusTurn: Boolean,
        val nextTurnColor: PlayerColor,
        val nextConsecutiveSixes: Int,
        val winnerColor: PlayerColor?,
        val forfeitedTripleSix: Boolean = false
    )

    fun rollSecureDie(roomId: String, turnSequence: Long): DiceRollResult {
        val value = secureRandom.nextInt(6) + 1
        val nonce = secureRandom.nextLong()
        val raw = "$roomId:$turnSequence:$value:$nonce"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(24)
        return DiceRollResult(value = value, digestHex = digest)
    }

    fun startOffset(color: PlayerColor): Int = START_OFFSETS[color] ?: 0

    fun toGlobalOuterIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in 0..50) return null
        return (startOffset(color) + progress) % 52
    }

    fun tokenBoardCoord(color: PlayerColor, tokenIndex: Int, progress: Int): Pair<Float, Float> {
        return when {
            progress < 0 -> YARD_COORDS[color]!![tokenIndex]
            progress in 0..50 -> {
                val globalIdx = toGlobalOuterIndex(color, progress)!!
                val (r, c) = OUTER_TRACK_COORDS[globalIdx]
                r.toFloat() to c.toFloat()
            }
            progress in 51..55 -> {
                val (r, c) = HOME_STRETCH_COORDS[color]!![progress - 51]
                r.toFloat() to c.toFloat()
            }
            else -> HOME_GOAL_COORDS[color]!!
        }
    }

    fun activeColorsForSeats(seatUids: List<String>): List<PlayerColor> {
        val active = PlayerColor.entries.filterIndexed { idx, _ ->
            seatUids.getOrNull(idx)?.isNotBlank() == true
        }
        return active.ifEmpty { listOf(PlayerColor.RED, PlayerColor.YELLOW) }
    }

    fun nextColor(current: PlayerColor, activeColors: List<PlayerColor>): PlayerColor {
        if (activeColors.isEmpty()) return PlayerColor.RED
        val idx = activeColors.indexOf(current)
        return if (idx == -1) activeColors.first() else activeColors[(idx + 1) % activeColors.size]
    }

    fun getValidTokenIndices(tokens: List<Int>, color: PlayerColor, diceValue: Int): List<Int> {
        if (diceValue !in 1..6 || tokens.size < 16) return emptyList()
        val base = color.index * 4
        val valid = mutableListOf<Int>()
        for (i in 0 until 4) {
            val pos = tokens[base + i]
            when {
                pos == -1 && diceValue == 6 -> valid.add(i)
                pos in 0..55 && pos + diceValue <= 56 -> valid.add(i)
            }
        }
        return valid
    }

    fun applyMove(
        tokens: List<Int>,
        color: PlayerColor,
        tokenIndex: Int,
        diceValue: Int,
        consecutiveSixes: Int,
        activeColors: List<PlayerColor>
    ): MoveOutcome {
        require(tokens.size == 16) { "Board must contain 16 token slots" }
        require(tokenIndex in 0..3) { "Token index must be 0..3" }
        val base = color.index * 4
        val currentPos = tokens[base + tokenIndex]
        val validIndices = getValidTokenIndices(tokens, color, diceValue)
        require(tokenIndex in validIndices) { "Illegal token move for $color token=$tokenIndex dice=$diceValue" }

        // Classic rule: 3rd consecutive six forfeits the turn
        if (diceValue == 6 && consecutiveSixes >= 2) {
            return MoveOutcome(
                newTokens = tokens,
                fromPos = currentPos,
                toPos = currentPos,
                capturedTokens = emptyList(),
                reachedHomeGoal = false,
                bonusTurn = false,
                nextTurnColor = nextColor(color, activeColors),
                nextConsecutiveSixes = 0,
                winnerColor = null,
                forfeitedTripleSix = true
            )
        }

        val updated = tokens.toMutableList()
        val targetPos = if (currentPos == -1) 0 else currentPos + diceValue
        updated[base + tokenIndex] = targetPos

        val captured = mutableListOf<Pair<PlayerColor, Int>>()
        val targetGlobal = toGlobalOuterIndex(color, targetPos)
        if (targetGlobal != null && targetGlobal !in SAFE_GLOBAL_CELLS) {
            for (otherColor in activeColors) {
                if (otherColor == color) continue
                val otherBase = otherColor.index * 4
                for (j in 0 until 4) {
                    val otherPos = updated[otherBase + j]
                    val otherGlobal = toGlobalOuterIndex(otherColor, otherPos)
                    if (otherGlobal == targetGlobal) {
                        updated[otherBase + j] = -1
                        captured.add(otherColor to j)
                    }
                }
            }
        }

        val reachedHomeGoal = targetPos == 56
        val won = (0 until 4).all { updated[base + it] == 56 }
        val bonusTurn = !won && (diceValue == 6 || captured.isNotEmpty() || reachedHomeGoal)
        val nextConsecutive = if (diceValue == 6 && bonusTurn) consecutiveSixes + 1 else 0
        val nextPlayer = if (won) color else if (bonusTurn) color else nextColor(color, activeColors)

        return MoveOutcome(
            newTokens = updated,
            fromPos = currentPos,
            toPos = targetPos,
            capturedTokens = captured,
            reachedHomeGoal = reachedHomeGoal,
            bonusTurn = bonusTurn,
            nextTurnColor = nextPlayer,
            nextConsecutiveSixes = nextConsecutive,
            winnerColor = if (won) color else null
        )
    }

    /**
     * Tactical bot decision for Practice Mode and optional AI-filled seats.
     */
    fun pickBestBotMove(
        tokens: List<Int>,
        color: PlayerColor,
        diceValue: Int,
        activeColors: List<PlayerColor>
    ): Int? {
        val valid = getValidTokenIndices(tokens, color, diceValue)
        if (valid.isEmpty()) return null
        if (valid.size == 1) return valid.first()

        val base = color.index * 4
        return valid.maxByOrNull { idx ->
            val pos = tokens[base + idx]
            val nextPos = if (pos == -1) 0 else pos + diceValue
            var score = 0
            if (nextPos == 56) score += 1000 // Exact finish
            if (pos == -1 && diceValue == 6) score += 500 // Bring token out
            val global = toGlobalOuterIndex(color, nextPos)
            if (global != null && global !in SAFE_GLOBAL_CELLS) {
                val hitsOpponent = activeColors.any { other ->
                    other != color && (0 until 4).any { j ->
                        toGlobalOuterIndex(other, tokens[other.index * 4 + j]) == global
                    }
                }
                if (hitsOpponent) score += 750
            }
            if (global != null && global in SAFE_GLOBAL_CELLS) score += 180
            if (nextPos in 51..55) score += 300
            score += nextPos
            score
        }
    }
}
