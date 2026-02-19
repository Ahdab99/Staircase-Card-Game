package service

import entity.*
import kotlin.test.*

/**
 * Tests for PlayerService.combineCard(handCard, stairCard).
 *
 * My Goal:
 *  Reject when the hand card isn't owned by the current player.
 *  Reject when the target stair card isn't on top of any column.
 *  Reject when neither suit nor value matches.
 *  Success path: score += handCard.value.numeric, both cards removed,
 *   combinedSinceShuffle = true, one replacement drawn, after-turn refresh.
 */
class PlayerServiceCombineCardTest {

    /** Hand card not owned → logged and ignored. */
    @Test
    fun combine_rejects_whenCardNotInHand() {
        // Given
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        // Make a known top card on column 0
        val top = Card(CardSuit.SPADES, CardValue.TWO)
        g.staircase[0].clear()
        g.staircase[0].addLast(top)

        val notOwned = Card(CardSuit.HEARTS, CardValue.TEN)
        var logRef = 0
        root.addRefreshable(object : Refreshable { override fun refreshLog() { logRef++ } })
        val beforeScore = g.currentPlayer.score
        val beforeHand = g.currentPlayer.handCards.toList()
        val beforeLogText = g.log.toString()

        // When
        root.playerService.combineCard(notOwned, top)

        // Then
        val afterLogText = g.log.toString()
        assertEquals(beforeScore, g.currentPlayer.score)
        assertContentEquals(beforeHand, g.currentPlayer.handCards)
        assertTrue(afterLogText.contains("not in the hand") || afterLogText != beforeLogText)
        assertTrue(logRef >= 1)
    }

    /** Target exists but is not on top → logged and ignored. */
    @Test
    fun combine_rejects_whenTargetIsNotTop() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        val inHand = Card(CardSuit.CLUBS, CardValue.FOUR)
        g.currentPlayer.handCards.clear()
        g.currentPlayer.handCards.add(inHand)

        val hidden = Card(CardSuit.DIAMONDS, CardValue.FIVE)
        val top = Card(CardSuit.SPADES, CardValue.SIX)
        g.staircase[1].clear()
        g.staircase[1].addLast(hidden)
        g.staircase[1].addLast(top) // top

        val beforeScore = g.currentPlayer.score
        val beforeLogText = g.log.toString()

        root.playerService.combineCard(inHand, hidden)

        val afterLogText = g.log.toString()
        assertEquals(beforeScore, g.currentPlayer.score)
        assertTrue(afterLogText.contains("is not on top") || afterLogText != beforeLogText)
        // Hand unchanged
        assertTrue(g.currentPlayer.handCards.contains(inHand))
    }

    /** Neither suit nor value matches → logged and ignored. */
    @Test
    fun combine_rejects_whenNoSuitOrValueMatch() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        val inHand = Card(CardSuit.HEARTS, CardValue.THREE)
        val top = Card(CardSuit.SPADES, CardValue.FIVE)
        g.currentPlayer.handCards.clear()
        g.currentPlayer.handCards.add(inHand)
        g.staircase[2].clear()
        g.staircase[2].addLast(top)

        val beforeScore = g.currentPlayer.score
        val beforeHand = g.currentPlayer.handCards.toList()
        val beforeLogText = g.log.toString()

        root.playerService.combineCard(inHand, top)

        val afterLogText = g.log.toString()
        assertEquals(beforeScore, g.currentPlayer.score)
        assertContentEquals(beforeHand, g.currentPlayer.handCards)
        assertTrue(afterLogText.contains("combination is not possible") || afterLogText != beforeLogText)
    }

    /** Success path: score up, remove both, draw one, after-turn refresh. */
    @Test
    fun combine_success_whenSuitOrValueMatches() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        // Matching by suit (both HEARTS)
        val inHand = Card(CardSuit.HEARTS, CardValue.SEVEN)
        val top =   Card(CardSuit.HEARTS, CardValue.KING)


        g.currentPlayer.handCards.clear()
        g.currentPlayer.handCards.add(inHand)

        g.staircase[3].clear()
        g.staircase[3].addLast(Card(CardSuit.CLUBS, CardValue.TWO)) // underneath
        g.staircase[3].addLast(top) // top

        // Ensure a draw is possible (avoid refill path)
        g.drawStack.clear()
        g.drawStack.addLast(Card(CardSuit.SPADES, CardValue.ACE))
        g.drawStack.addLast(Card(CardSuit.CLUBS,  CardValue.TWO))

        val gained = inHand.value.numeric + top.value.numeric
        val beforeScore = g.currentPlayer.score
        val beforeColSize = g.staircase[3].size
        val beforeHandSize = g.currentPlayer.handCards.size
        val beforeLogText = g.log.toString()

        var handRef = 0; var stairRef = 0; var logRef = 0; var afterTurn = 0
        root.addRefreshable(object : Refreshable {
            override fun refreshHand(index: Int) { handRef++ }
            override fun refreshStaircase(index: Int) { if (index == 3) stairRef++ }
            override fun refreshLog() { logRef++ }
            override fun refreshAfterTurn() { afterTurn++ }
        })

        val expectedAfterDraw = g.drawStack.last()
        root.playerService.combineCard(inHand, top)

        val afterLogText = g.log.toString()
        assertEquals(beforeScore + gained, g.currentPlayer.score)
        assertEquals(beforeColSize - 1, g.staircase[3].size) // top removed
        assertEquals(beforeHandSize, g.currentPlayer.handCards.size) // −1 + drawn 1
        assertTrue(g.combinedSinceShuffle)
        assertTrue(afterLogText.contains("combines") || afterLogText != beforeLogText)
        assertTrue(handRef >= 1 && stairRef >= 1 && logRef >= 1)
        assertTrue(afterTurn >= 1)
        assertEquals(
            expectedAfterDraw,
            g.currentPlayer.handCards.first(),
            "Replacement draw should land at index 0"
        )
    }

}

/**
 * Tests for PlayerService.discardCard(card).
 *
 * My Goal:
 *  Reject when card not in hand.
 *  Normal path: discard then draw (no refill) → hand size unchanged, discard +1, after-turn refresh.
 *  Refill path: draw stack empty before draw → refill occurs; if combinedSinceShuffle==false,
 *   game ends (refreshToEnd).
 */
class PlayerServiceDiscardCardTest {

    /** Not in hand → log only. */
    @Test
    fun discard_rejects_whenCardNotInHand() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        // Card that should NOT be in the hand
        val notOwned = Card(CardSuit.SPADES, CardValue.NINE)

        // Hand deterministisch setzen (ohne ♠9)
        g.currentPlayer.handCards.clear()
        g.currentPlayer.handCards.addAll(
            listOf(
                Card(CardSuit.HEARTS, CardValue.TWO),
                Card(CardSuit.CLUBS, CardValue.THREE)
            )
        )
        assertFalse(g.currentPlayer.handCards.contains(notOwned))

        val beforeDiscard = g.discardStack.size
        val beforeLogText = g.log.toString()

        var logRef = 0
        root.addRefreshable(object : Refreshable { override fun refreshLog() { logRef++ } })

        root.playerService.discardCard(notOwned)

        val afterLogText = g.log.toString()
        assertEquals(beforeDiscard, g.discardStack.size) // unverändert
        assertTrue(afterLogText.contains("not in the hand") || afterLogText != beforeLogText)
        assertTrue(logRef >= 1)
    }


    /** Normal path: −1 hand +1 draw → hand size unchanged, discard grows, after-turn refresh. */
    @Test
    fun discard_normal_noRefill_keepsHandSize_andAddsToDiscard() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        // Make a deterministic hand and draw
        val c = Card(CardSuit.DIAMONDS, CardValue.FOUR)
        g.currentPlayer.handCards.clear()
        g.currentPlayer.handCards.addAll(listOf(c, Card(CardSuit.CLUBS, CardValue.THREE)))

        g.drawStack.clear()
        g.drawStack.addLast(Card(CardSuit.HEARTS, CardValue.ACE)) // ensures no refill

        val beforeHand = g.currentPlayer.handCards.size
        val beforeDiscard = g.discardStack.size

        var handRef = 0; var discardRef = 0; var logRef = 0; var afterTurn = 0
        root.addRefreshable(object : Refreshable {
            override fun refreshHand(index: Int) { handRef++ }
            override fun refreshDiscardStack() { discardRef++ }
            override fun refreshLog() { logRef++ }
            override fun refreshAfterTurn() { afterTurn++ }
        })

        val expectedDrawn = g.drawStack.last()
        root.playerService.discardCard(c)

        assertEquals(beforeDiscard + 1, g.discardStack.size)
        assertEquals(beforeHand, g.currentPlayer.handCards.size, "−1 (discard) +1 (draw) → unchanged")
        assertTrue(handRef >= 1 && discardRef >= 1 && logRef >= 1)
        assertTrue(afterTurn >= 1)
        assertEquals(expectedDrawn, g.currentPlayer.handCards.first(), "Drawn card should be leftmost (index 0)")
    }

    /** Refill path → game ends . */
    @Test
    fun discard_withRefill_endsGame_whenCombinedSinceShuffleIsFalse() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        // Ensure draw empty (trigger refill) and discard has cards to refill from
        g.drawStack.clear()
        g.discardStack.clear()
        g.discardStack.addLast(Card(CardSuit.SPADES, CardValue.TWO))
        // Ensure hand has a card to discard
        val c = Card(CardSuit.HEARTS, CardValue.THREE)
        g.currentPlayer.handCards.clear()
        g.currentPlayer.handCards.add(c)
        // By default, assume no combination happened since last shuffle
        g.combinedSinceShuffle = false

        var toEnd = 0; var afterTurn = 0
        root.addRefreshable(object : Refreshable {
            override fun refreshToEnd() { toEnd++ }
            override fun refreshAfterTurn() { afterTurn++ }
        })

        root.playerService.discardCard(c)

        assertTrue(toEnd >= 1, "Game should end after refill if no combination since shuffle")
        assertEquals(0, afterTurn, "No after-turn when the game ends")
    }
}

/**
 * Tests for PlayerService.destroyCard(card).
 *
 * Make sure that:
 *  Already destroyed this turn → ignore and log.
 *  Target not on top → ignore and log.
 *  Not enough points <5 → ignore and log.
 *  Success: score −5, remove top from staircase, move to discard, hasDestroyed=true, after-turn refresh.
 */
class PlayerServiceDestroyCardTest {

    /** Already destroyed this turn → ignore & log. */
    @Test
    fun destroy_rejects_whenAlreadyDestroyedThisTurn() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        val top = Card(CardSuit.CLUBS, CardValue.KING)
        g.staircase[0].clear()
        g.staircase[0].addLast(top)

        g.currentPlayer.hasDestroyed = true
        val beforeLogText = g.log.toString()

        root.playerService.destroyCard(top)

        val afterLogText = g.log.toString()
        assertTrue(afterLogText.contains("already destroyed a card") || afterLogText != beforeLogText)
        // Card still there
        assertEquals(top, g.staircase[0].last())
    }

    /** Target exists but is not top → ignore & log. */
    @Test
    fun destroy_rejects_whenTargetIsNotTop() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        val hidden = Card(CardSuit.HEARTS, CardValue.FIVE)
        val top = Card(CardSuit.SPADES, CardValue.SIX)
        g.staircase[1].clear()
        g.staircase[1].addLast(hidden)
        g.staircase[1].addLast(top)
        g.currentPlayer.score = 10

        val beforeLogText = g.log.toString()
        root.playerService.destroyCard(hidden)

        val afterLogText = g.log.toString()
        assertTrue(afterLogText.contains("cannot be destroyed") || afterLogText != beforeLogText)
        assertEquals(top, g.staircase[1].last())
    }

    /** Not enough points <5 → ignore & log. */
    @Test
    fun destroy_rejects_whenScoreBelow5() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        val top = Card(CardSuit.DIAMONDS, CardValue.NINE)
        g.staircase[2].clear()
        g.staircase[2].addLast(top)
        g.currentPlayer.score = 4
        val beforeScore = g.currentPlayer.score
        val beforeLogText = g.log.toString()

        root.playerService.destroyCard(top)

        val afterLogText = g.log.toString()
        assertEquals(beforeScore, g.currentPlayer.score)
        assertTrue(afterLogText.contains("less than 5 points") || afterLogText != beforeLogText)
        assertEquals(top, g.staircase[2].last())
    }

    /** Success path: pay 5, move to discard, mark flag, after-turn refresh. */
    @Test
    fun destroy_success_whenEnoughScore() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        val underneath = Card(CardSuit.HEARTS, CardValue.TWO)
        val top = Card(CardSuit.HEARTS, CardValue.TEN)


        g.staircase[3].clear()
        g.staircase[3].addLast(underneath)
        g.staircase[3].addLast(top)


        g.currentPlayer.score = 9

        val beforeDiscard = g.discardStack.size
        val beforeColSize = g.staircase[3].size

        var stairRef = 0
        var discardRef = 0
        var handRef = 0
        var logRef = 0
        var afterTurn = 0

        root.addRefreshable(object : Refreshable {
            override fun refreshStaircase(index: Int) {
                if (index == 3) stairRef++
            }
            override fun refreshDiscardStack() { discardRef++ }
            override fun refreshHand(index: Int) { handRef++ }
            override fun refreshLog() { logRef++ }
            override fun refreshAfterTurn() { afterTurn++ }
        })

        root.playerService.destroyCard(top)

        // Assertions
        assertEquals(4, g.currentPlayer.score)
        assertEquals(beforeDiscard + 1, g.discardStack.size)
        assertEquals(beforeColSize - 1, g.staircase[3].size)
        assertTrue(g.currentPlayer.hasDestroyed)

        assertTrue(stairRef >= 1)
        assertTrue(discardRef >= 1)
        assertTrue(handRef >= 1)
        assertTrue(logRef >= 1)

        assertEquals(0, afterTurn)
    }

}

/**
 * Tests for PlayerService.startTurn().
 *
 * Make sure that:
 *  Switches current player.
 *  Resets hasDestroyed for the *new* current player.
 *  Logs and refreshes the new player's hand and the log.
 *  No-operation when no active game .
 */
class PlayerServiceStartTurnTest {

    /** Normal switch: Player1(P1) → Player2(P2), reset flag, hand+log refreshed. */
    @Test
    fun startTurn_switchesPlayer_resetsFlag_andRefreshes() {
        val root = RootService()
        root.gameService.startGame("A", "B")
        val g = requireNotNull(root.currentGame)

        //  mark P2 as already-destroyed to verify reset after switch
        g.player2.hasDestroyed = true

        var handRef = 0; var logRef = 0
        root.addRefreshable(object : Refreshable {
            override fun refreshHand(index: Int) { handRef++ }
            override fun refreshLog() { logRef++ }
        })

        root.playerService.startTurn()

        assertSame(g.player2, g.currentPlayer, "Should switch to player 2")
        assertFalse(g.currentPlayer.hasDestroyed, "New player's per-turn flag must be reset")
        assertTrue(handRef >= 1 && logRef >= 1)
        // Optional: log contains "Start turn"
        assertTrue(g.log.toString().contains("Start turn"))
    }

    /** No active game → should not crash. */
    @Test
    fun startTurn_noGame_doesNotCrash() {
        val root = RootService()
        try {
            root.playerService.startTurn()
        } catch (t: Throwable) {
            fail("startTurn() should be a no-op without an active game, but threw: $t")
        }
    }
}
