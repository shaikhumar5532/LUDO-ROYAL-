package com.example

import com.example.engine.LudoEngine
import com.example.model.PlayerColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoEngineTest {

    @Test
    fun sixRequiredToLeaveYard() {
        val tokens = List(16) { -1 }
        assertTrue(LudoEngine.getValidTokenIndices(tokens, PlayerColor.RED, 5).isEmpty())
        assertEquals(listOf(0, 1, 2, 3), LudoEngine.getValidTokenIndices(tokens, PlayerColor.RED, 6))
    }

    @Test
    fun captureOpponentOnNonSafeCellAndGrantBonusTurn() {
        val tokens = MutableList(16) { -1 }
        // Red token 0 at progress 1 (global 1 -> not safe!)
        tokens[0] = 1
        // Green start offset is 13; progress 41 -> (13 + 41) % 52 = 2 (global 2 -> not safe!)
        tokens[4] = 40 // moving +2 puts Green at 42? Wait: (13 + 40) % 52 = 1 -> global 1!
        tokens[4] = 39 // (13 + 39) % 52 = 0 (safe!)
        // Put Green at progress 41 -> global (13+41)%52 = 2; Red at progress 0 -> global 0, roll 2 -> progress 2 (global 2)
        tokens[0] = 0
        tokens[4] = 41

        val outcome = LudoEngine.applyMove(
            tokens = tokens,
            color = PlayerColor.RED,
            tokenIndex = 0,
            diceValue = 2,
            consecutiveSixes = 0,
            activeColors = listOf(PlayerColor.RED, PlayerColor.GREEN)
        )
        assertEquals(2, outcome.newTokens[0])
        assertEquals(-1, outcome.newTokens[4]) // Green captured back to yard!
        assertTrue(outcome.bonusTurn)
        assertEquals(PlayerColor.RED, outcome.nextTurnColor)
    }

    @Test
    fun safeZonePreventsCapture() {
        val tokens = MutableList(16) { -1 }
        // Global index 8 is a star safe zone!
        // Red progress 8 -> global 8. Green progress 47 -> (13 + 47) % 52 = 8!
        tokens[0] = 6
        tokens[4] = 47

        val outcome = LudoEngine.applyMove(
            tokens = tokens,
            color = PlayerColor.RED,
            tokenIndex = 0,
            diceValue = 2,
            consecutiveSixes = 0,
            activeColors = listOf(PlayerColor.RED, PlayerColor.GREEN)
        )
        assertEquals(8, outcome.newTokens[0])
        assertEquals(47, outcome.newTokens[4]) // Protected on safe star!
        assertTrue(outcome.capturedTokens.isEmpty())
        assertFalse(outcome.bonusTurn)
        assertEquals(PlayerColor.GREEN, outcome.nextTurnColor)
    }

    @Test
    fun tripleSixForfeitsTurn() {
        val tokens = MutableList(16) { -1 }
        tokens[0] = 4
        val outcome = LudoEngine.applyMove(
            tokens = tokens,
            color = PlayerColor.RED,
            tokenIndex = 0,
            diceValue = 6,
            consecutiveSixes = 2,
            activeColors = listOf(PlayerColor.RED, PlayerColor.YELLOW)
        )
        assertTrue(outcome.forfeitedTripleSix)
        assertEquals(4, outcome.newTokens[0])
        assertEquals(PlayerColor.YELLOW, outcome.nextTurnColor)
        assertEquals(0, outcome.nextConsecutiveSixes)
    }

    @Test
    fun exactHomeEntryDetectsWinner() {
        val tokens = MutableList(16) { -1 }
        tokens[0] = 56
        tokens[1] = 56
        tokens[2] = 56
        tokens[3] = 54

        // Roll 3 cannot overshoot 56
        assertTrue(LudoEngine.getValidTokenIndices(tokens, PlayerColor.RED, 3).isEmpty())

        // Roll 2 wins!
        val outcome = LudoEngine.applyMove(
            tokens = tokens,
            color = PlayerColor.RED,
            tokenIndex = 3,
            diceValue = 2,
            consecutiveSixes = 0,
            activeColors = listOf(PlayerColor.RED, PlayerColor.YELLOW)
        )
        assertEquals(56, outcome.newTokens[3])
        assertEquals(PlayerColor.RED, outcome.winnerColor)
        assertNotNull(outcome.winnerColor)
    }

    @Test
    fun secureDieRollRangeAndDigest() {
        repeat(50) { seq ->
            val roll = LudoEngine.rollSecureDie("LR9999AA", seq.toLong())
            assertTrue(roll.value in 1..6)
            assertEquals(24, roll.digestHex.length)
        }
        val emptyTokens = List(16) { -1 }
        assertNull(LudoEngine.pickBestBotMove(emptyTokens, PlayerColor.YELLOW, 4, listOf(PlayerColor.RED, PlayerColor.YELLOW)))
    }
}
