package service

import entity.*
import kotlin.random.Random

/**
 * Runs the Kartentreppe game : set up, draw/refill and finish.
 *
 * This service:
 *  Creates a new game with two players.
 *  Builds/shuffles a 52-card deck, deals starting hands, and builds the staircase (1..5 cards).
 *  Updates UI after each change via refresh callbacks.
 *
 * @constructor Creates a game controller bound to the shared [root] services/state.
 * @property root Provides access to the current game and other services.
 */
class GameService(private val root: RootService) : AbstractRefreshingService() {
    /**
     * Start a fresh game.
     *
     * What it does:
     *  Normalizes player names (defaults to "Player 1"/"Player 2"),
     * Creates the game with Player 1 to start,
     *  Builds and shuffles a standard 52-card deck,
     *  Deals 5 cards to each player,
     *  Builds the staircase: columns 0..4 get 1..5 cards,
     *  Resets flags, logs a start message, assigns [RootService.currentGame],
     *  Refreshes UI (hands, stacks, log, staircase).
     *
     * @param player1Name Name for player 1 (trimmed, falls back to "Player 1").
     * @param player2Name Name for player 2 (trimmed, falls back to "Player 2").
     */
    fun startGame(player1Name: String, player2Name: String) {
        val n1 = player1Name.trim().ifEmpty { "Player 1" }
        val n2 = player2Name.trim().ifEmpty { "Player 2" }

        val p1 = Player(n1)
        val p2 = Player(n2)
        val game = KartentreppeGame(
            player1 = p1,
            player2 = p2,
            currentPlayer = p1
        )

        // Build & shuffle the 52-card deck
        val deck = CardSuit.entries.flatMap { s ->
            CardValue.entries.map { v -> Card(s, v) }
        }.shuffled(Random.Default)
        deck.forEach { game.drawStack.addLast(it) }

        // Deal 5 cards to each player
        repeat(5) { game.player1.handCards += drawInternal(game) }
        repeat(5) { game.player2.handCards += drawInternal(game) }

        // Staircase: column i contains i+1 cards
        for (col in 0 until 5) {
            repeat(col + 1) { game.staircase[col].addLast(drawInternal(game)) }
        }

        game.hasRemoved = false
        game.log.add("Game started: ${p1.name} vs. ${p2.name}. ${p1.name} begins.")
        root.currentGame = game

        // Let listeners update
        onAllRefreshables {
            refreshAfterStartGame()
            refreshHand(0); refreshHand(1)
            refreshScore(0); refreshScore(1)
            refreshDrawStack(); refreshDiscardStack(); refreshLog()
            for (i in game.staircase.indices) {
                refreshStaircase(i)
            }
        }
    }

    /**
     * Check if two cards can follow each other.
     *
     * Cards are compatible if they share the same suit *or* the same value.
     *
     * @param card1 First card.
     * @param card2 Second card.
     * @return `1` if compatible, otherwise `0`.
     */
    internal fun compareCards(card1: Card, card2: Card): Int =
        if (card1.suit == card2.suit || card1.value == card2.value) 1 else 0

    /**
     * Draw exactly one card for the current player.
     *
     * What it should do:
     *  If no game is active → no-operation.
     *  If the draw stack is empty, it triggers a refill from the discard stack .
     *  If the stack is still empty after the refill → no-operation.
     *  Otherwise, removes one card from the draw stack and adds it to the current player's hand.
     *
     * Side effects after drawing the card:
     *  Appends a log entry for the draw.
     *  Refreshes hand, draw stack, and log listeners.
     *  May indirectly reset `combinedSinceShuffle` to `false` if a refill occurred.
     */
    internal fun drawCard() {
        val game = root.currentGame ?: return
        val current = game.currentPlayer
        if (current.handCards.size >= 5) {
            game.log.add("${current.name} cannot draw: already has 5 cards.")
            onAllRefreshables {
                refreshLog()
            }
            return
        }
        if (game.drawStack.isEmpty()) refillDrawStack()
        if (game.drawStack.isEmpty()) return

        val drawn = drawInternal(game)
        current.handCards.add(0, drawn)
        game.log.add("${current.name} draws a card.")
        val idx = if (current === game.player1) 0 else 1
        onAllRefreshables {
            refreshHand(idx)
            refreshDrawStack()
            refreshLog()
        }
    }


    /**
     * Rebuild the draw stack from the discard stack and shuffle it.
     *
     * Moves all discard cards back to the draw stack, shuffles,
     * resets `combinedSinceShuffle = false`, logs the action,
     * and refreshes related UI parts.
     *
     * No-operation if there is no active game or the discard stack is empty.
     */
    private fun refillDrawStack() {
        val g = root.currentGame ?: return
        if (g.discardStack.isEmpty()) return
        while (g.discardStack.isNotEmpty()) {
            g.drawStack.addLast(g.discardStack.removeLast())
        }
        g.drawStack.shuffle(Random.Default)
        g.combinedSinceShuffle = false
        g.log.add("discard pile shuffled and used as the draw pile.")
        onAllRefreshables { refreshDrawStack(); refreshDiscardStack(); refreshLog() }
    }


    /**
     * Finish the game and trigger end-screen updates.
     *
     * If no game is active, the call is ignored.
     */
    internal fun endGame() {
        val g = root.currentGame ?: return
        g.log.add( "Endgame.")
        onAllRefreshables { refreshToEnd() }
    }

    /**
     * Decide whether the game is over.
     *
     * The game ends when all staircase columns are empty.
     * @return `true` if the game should end; otherwise `false`.
     */
    internal fun shouldEndGame(): Boolean {
        val g = root.currentGame ?: return true
        val allStairsEmpty = g.staircase.all { it.isEmpty() }
        return allStairsEmpty
    }


    /**
     * Remove and return the top card from the draw stack (no refill).
     *
     * Precondition:
     *  The draw stack must be non-empty.
     *
     * What does the function do:
     *  Internal helper for setup/draw operations.
     * @param game The active game state.
     * @return The drawn card (never null).
     * @throws IllegalStateException if the draw stack is empty.
     */
    private fun drawInternal(game: KartentreppeGame): Card {
        check(game.drawStack.isNotEmpty()) { "draw stack unexpectedly empty." }
        return game.drawStack.removeLast()
    }
}