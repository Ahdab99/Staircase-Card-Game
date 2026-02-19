package entity

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Tests for [KartentreppeGame].
 *
 * Purpose: Verify initial game state (staircase, stacks, flags), default players/current player,
 * log ordering, switching the current player, and toggling the removal flag.
 */
class KartentreppeGameTest {

    /**
     * Test instance of the game.
     */
    private lateinit var game: KartentreppeGame

    /**
     * Create a fresh game before each test.
     * Expectation: Player 1 starts the turn.
     */
    @BeforeTest
    fun setUp() {
        val p1 = Player("Player 1")
        val p2 = Player("Player 2")
        game = KartentreppeGame(
            player1 = p1,
            player2 = p2,
            currentPlayer = p1
        )
    }

    /**
     * Ensures the staircase has exactly 5 columns and all are empty initially.
     */
    @Test
    fun `init - staircase has 5 empty columns`() {
        assertEquals(5, game.staircase.size)
        assertTrue(game.staircase.all { it.isEmpty() })
    }

    /**
     * Ensures draw/discard stacks are empty, the log is empty,
     * and [hasRemoved] is false at the start.
     */
    @Test
    fun `init - stacks and flags`() {
        assertTrue(game.drawStack.isEmpty())
        assertTrue(game.discardStack.isEmpty())
        assertTrue(game.log.isEmpty())
        assertFalse(game.hasRemoved)
    }

    /**
     * Verifies the default player names and that [currentPlayer] starts as [player1].
     */
    @Test
    fun `init - players and current player`() {
        assertEquals("Player 1", game.player1.name)
        assertEquals("Player 2", game.player2.name)
        assertSame(game.player1, game.currentPlayer)
    }

    /**
     * Verifies that log entries preserve insertion order.
     */
    @Test
    fun `log collects messages in order`() {
        game.log += "Player 1 draws"
        game.log += "Player 2 discards"
        assertEquals(listOf("Player 1 draws", "Player 2 discards"), game.log)
    }

    /**
     * Ensures [currentPlayer] can be switched between [player1] and [player2].
     */
    @Test
    fun `currentPlayer can switch`() {
        assertSame(game.player1, game.currentPlayer)
        game.currentPlayer = game.player2
        assertSame(game.player2, game.currentPlayer)
    }

    /**
     * Ensures the [hasRemoved] flag can be set and reset.
     */
    @Test
    fun `hasRemoved flag toggles`() {
        assertFalse(game.hasRemoved)
        game.hasRemoved = true
        assertTrue(game.hasRemoved)
        game.hasRemoved = false
        assertFalse(game.hasRemoved)
    }
}