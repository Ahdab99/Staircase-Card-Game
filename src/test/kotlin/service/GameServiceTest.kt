package service

import entity.Card
import entity.CardSuit
import entity.CardValue
import kotlin.test.*

/**
 * Tests for GameService.startGame(...)
 *
 * My Goals:
 *  Normalize blank names to "Player 1"/"Player 2"
 *  Player 1 starts
 *  Each player gets 5 cards
 *  Staircase columns have sizes 1..5
 *  Draw stack left = 52 - (10 + 15) = 27
 * `hasRemoved` is reset to false
 *  Refresh callbacks are given
 */
class GameServiceStartGameTest {

    /** Given blank names, when starting, then defaults are used and Player 1 begins. */
    @Test
    fun givenBlankNames_whenStart_thenDefaultsAndP1Begins() {
        // Given
        val root = RootService()

        // When
        root.gameService.startGame("   ", "\t")

        // Then
        val g = requireNotNull(root.currentGame)
        assertEquals("Player 1", g.player1.name)
        assertEquals("Player 2", g.player2.name)
        assertSame(g.player1, g.currentPlayer, "Player 1 should start")
        assertFalse(g.hasRemoved, "hasRemoved must be reset at start")
    }

    /** Given a fresh root, when startGame is called, then sizes and callbacks match expectations. */
    @Test
    fun givenFreshRoot_whenStart_thenHandsStairAndDeckSizesAndCallbacksOk() {
        // Given
        val root = RootService()
        var afterStart = false
        val handIdxs = mutableListOf<Int>()
        var drawRef = 0
        var discardRef = 0
        var logRef = 0
        val stairRef = IntArray(5)

        val r = object : Refreshable {
            override fun refreshAfterStartGame() { afterStart = true }
            override fun refreshHand(index: Int) { handIdxs += index }
            override fun refreshDrawStack() { drawRef++ }
            override fun refreshDiscardStack() { discardRef++ }
            override fun refreshLog() { logRef++ }
            override fun refreshStaircase(index: Int) { stairRef[index]++ }
        }
        root.addRefreshable(r)

        // When
        root.gameService.startGame("Alice", "Bob")

        // Then
        val g = requireNotNull(root.currentGame)
        assertEquals(5, g.player1.handCards.size)
        assertEquals(5, g.player2.handCards.size)

        val expected = listOf(1, 2, 3, 4, 5)
        expected.forEachIndexed { col, size ->
            assertEquals(size, g.staircase[col].size, "Column $col should have $size cards")
        }

        val totalDealt = 5 + 5 + expected.sum()
        assertEquals(52 - totalDealt, g.drawStack.size, "Draw stack should have 27 cards left")

        // callbacks
        assertTrue(afterStart, "refreshAfterStartGame should be called")
        assertContentEquals(listOf(0, 1), handIdxs.sorted())
        assertTrue(drawRef >= 1)
        assertTrue(discardRef >= 1)
        assertTrue(logRef >= 1)
        (0..4).forEach { i -> assertTrue(stairRef[i] >= 1) }
    }
}

/**
 * Tests for GameService.compareCards(card1, card2)
 *
 * Cards are compatible if they share the same suit OR the same value and it should return 1 else 0.
 */
class GameServiceCompareCardsTest {

    /** Same suit, different value → compatible (1). */
    @Test
    fun whenSameSuit_then1() {
        val root = RootService()
        val a = Card(CardSuit.HEARTS, CardValue.TWO)
        val b = Card(CardSuit.HEARTS, CardValue.KING)
        assertEquals(1, root.gameService.compareCards(a, b))
    }

    /** Same value, different suit → compatible (1). */
    @Test
    fun whenSameValue_then1() {
        val root = RootService()
        val a = Card(CardSuit.SPADES, CardValue.SEVEN)
        val b = Card(CardSuit.CLUBS,  CardValue.SEVEN)
        assertEquals(1, root.gameService.compareCards(a, b))
    }

    /** Different suit and different value → not compatible (0). */
    @Test
    fun whenDifferentSuitAndValue_then0() {
        val root = RootService()
        val a = Card(CardSuit.DIAMONDS, CardValue.THREE)
        val b = Card(CardSuit.SPADES,   CardValue.FIVE)
        assertEquals(0, root.gameService.compareCards(a, b))
    }
}

/**
 * Tests for GameService.drawCard()
 *
 * It covers:
 *  Normal draw path (draw stack has cards)
 *  Refill path (draw empty, discard non-empty) resets combinedSinceShuffle=false and draws
 *  No-operation path (no active game → nothing happens)
 *  No-operation path (draw & discard empty → nothing drawn)
 */
class GameServiceDrawCardTest {

    /** Given normal deck, when drawing, then hand +1, draw -1, callbacks fire. */
    @Test
    fun givenCardsInDraw_whenDraw_thenHandIncreasesAndDrawDecreases() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        g.currentPlayer.handCards.removeLast()

        val beforeHand = g.currentPlayer.handCards.size
        val beforeDraw = g.drawStack.size

        var handRef = 0
        var drawRef = 0
        var logRef = 0
        val r = object : Refreshable {
            override fun refreshHand(index: Int) { handRef++ }
            override fun refreshDrawStack() { drawRef++ }
            override fun refreshLog() { logRef++ }
        }
        root.addRefreshable(r)

        val expectedTop = g.drawStack.last()
        root.gameService.drawCard()

        assertEquals(beforeHand + 1, g.currentPlayer.handCards.size)
        assertEquals(beforeDraw - 1, g.drawStack.size)
        assertTrue(handRef >= 1 && drawRef >= 1 && logRef >= 1)
        assertEquals(expectedTop, g.currentPlayer.handCards.first())
    }


    /** Given empty draw and non-empty discard, when drawing, then refill happens and flag is reset. */
    @Test
    fun givenEmptyDraw_andDiscardHasCards_whenDraw_thenRefillAndFlagReset() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)


        g.currentPlayer.handCards.removeLast()

        g.drawStack.clear()
        g.discardStack.clear()
        g.discardStack.addLast(Card(CardSuit.HEARTS, CardValue.ACE))
        g.discardStack.addLast(Card(CardSuit.CLUBS,  CardValue.TWO))
        g.combinedSinceShuffle = true

        root.gameService.drawCard()

        assertFalse(g.combinedSinceShuffle, "Flag should be reset to false after refill")
        assertTrue(g.currentPlayer.handCards.isNotEmpty())
        assertTrue(g.discardStack.size <= 1)
    }


    /** No active game: calling drawCard should do nothing . */
    @Test
    fun givenNoGame_whenDraw_thenNoCrash() {
        val root = RootService()
        try {
            root.gameService.drawCard()
        } catch (e: Throwable) {
            fail("drawCard() should be a no-op without an active game, but threw: $e")
        }
    }

    /** Draw and discard empty: drawing is a no-operation. */
    @Test
    fun givenEmptyDrawAndDiscard_whenDraw_thenNoCardDrawn_noCrash() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)
        g.drawStack.clear()
        g.discardStack.clear()
        val before = g.currentPlayer.handCards.size

        try {
            root.gameService.drawCard()
        } catch (e: Throwable) {
            fail("drawCard() should handle empty stacks gracefully, but threw: $e")
        }
        assertEquals(before, g.currentPlayer.handCards.size, "No card should be drawn")
    }
}

/**
 * Tests for GameService.shouldEndGame().
 *
 * Returns true if no game exists or all staircase columns are empty,
 * otherwise false.
 */

class GameServiceShouldEndGameTest {

    /** No game → shouldEndGame returns true. */
    @Test
    fun whenNoGame_thenTrue() {
        val root = RootService()
        assertTrue(root.gameService.shouldEndGame())
    }

    /** All staircase columns empty → true. */
    @Test
    fun whenAllStairsEmpty_thenTrue() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)
        g.staircase.forEach { it.clear() }
        assertTrue(root.gameService.shouldEndGame())
    }

    /** Normal fresh game state → false. */
    @Test
    fun whenNormalFreshGame_thenFalse() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        assertFalse(root.gameService.shouldEndGame())
    }
}


/**
 * Tests for GameService.endGame()
 *
 * What it should do exactly :
 *  Adds an entry to the log
 *  Triggers refreshToEnd()
 *  No-operation if no game
 */
class GameServiceEndGameTest {

    /** With a game running, endGame triggers refreshToEnd and logs. */
    @Test
    fun whenEndGame_thenRefreshToEndCalled_andLogUpdated() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        var toEnd = false
        val r = object : Refreshable {
            override fun refreshToEnd() { toEnd = true }
        }
        root.addRefreshable(r)
        val beforeLogSize = g.log.size

        root.gameService.endGame()

        assertTrue(toEnd, "End-screen refresh should be triggered")
        assertTrue(g.log.size >= beforeLogSize + 1, "Log should get an end entry")
    }

    /** No game: calling endGame is a no-operation . */
    @Test
    fun givenNoGame_whenEndGame_thenNoCrash() {
        val root = RootService()
        try {
            root.gameService.endGame()
        } catch (e: Throwable) {
            fail("endGame() should be a no-op without an active game, but threw: $e")
        }
    }
}
