package service

import entity.*

/**
* Handles player actions: combining cards, discarding, destroying and ending turns.
*
* This service mutates the active game state in [RootService.currentGame] and notifies UI listeners
* via `onAllRefreshables` after each change (hand, stacks, staircase, log, etc.).
*
* Typical flow per turn:
*  The player either *combines* a hand card with a visible staircase card, *discards* a card,
*   or *destroys* a visible staircase card (once per turn, -5 points).
*  The game may *draw* replacement cards and possibly *end* if special conditions apply.
*
* @constructor Binds the service to the shared [root] that stores the current game and other services.
* @property root Root service that exposes the active [entity.KartentreppeGame] and sibling services.
*/
class PlayerService(private val root: RootService) : AbstractRefreshingService() {

    /**
     * Combine a hand card with the top card of a staircase column.
     *
     * Rules and effects after it:
     *  A combination is allowed when *suit or value* matches (checked via `GameService.compareCards`).
     *  On success, the player gains points equal to `handCard.value.numeric`.
     *  Both the hand card and the targeted staircase *top* card are removed.
     *  If another card lies underneath, it becomes visible .
     *  The player then *draws one card*.
     *  Finally, the game either *ends* (if end conditions are met) or the *turn ends* (refresh UI).
     *
     * Safety checks:
     *  If the hand card is not owned by the current player, the action is logged and ignored.
     *  If the target staircase card is not the current top card of any column, the action is logged and ignored.
     *
     * Side effects: Mutates hands, staircase, score, flags, log; triggers UI refresh callbacks.
     *
     * @param handCard The card from the current player's hand to play.
     * @param stairCard The **top** staircase card to combine with.
     */

    fun combineCard(handCard: Card, stairCard: Card) {
        val game = root.currentGame ?: return

        //  Validate hand card
        if (handCard !in game.currentPlayer.handCards) {
            game.log.add( "❗ ${game.currentPlayer.name} wanted $handCard to play ,but it is not in the hand.")
            onAllRefreshables { refreshLog() }
            return
        }

        //  Find the column where the target card is on top
        val colIndex = game.staircase.indexOfFirst { col -> col.lastOrNull() == stairCard }
        if (colIndex == -1) {
            game.log.add( "❗ target card $stairCard is not on top of the staircase.")
            onAllRefreshables { refreshLog() }
            return
        }

        // Check play rule (suit OR value)
        val cmp = root.gameService.compareCards(handCard, stairCard)
        if (cmp != 1) {
            game.log.add("❗ combination not allowed: $handCard does not match $stairCard.")
            onAllRefreshables { refreshLog() }
            return
        }

        //  Score points
        val handPoints = handCard.value.numeric
        val stairPoints = stairCard.value.numeric
        val gained = handPoints + stairPoints

        game.currentPlayer.score += gained

        //remember the won cards for the result screen
        game.currentPlayer.collectedCards.add(handCard)
        game.currentPlayer.collectedCards.add(stairCard)

        //  Remove cards (hand + staircase top)
        game.currentPlayer.handCards.remove(handCard)
        game.staircase[colIndex].removeLast()

        game.combinedSinceShuffle = true


        //  Reveal the underneath card (if any)
        val hasUnderneath = game.staircase[colIndex].isNotEmpty()
        if (hasUnderneath) {
            game.log.add("under $stairCard, the next card becomes visible.")
        }

        //  Log success
        game.log.add("${game.currentPlayer.name} combines $handCard (+$handPoints) " +
                "with $stairCard (+$stairPoints) => +$gained.")

        //  Refresh UI parts touched by the action
        val playerIdx = if (game.currentPlayer === game.player1) 0 else 1
        onAllRefreshables {
            refreshHand(playerIdx)
            refreshStaircase(colIndex)
            refreshScore(playerIdx)
            refreshLog()
        }

        //  Draw one replacement card
        root.gameService.drawCard()

        //  EndGame or end turn?
        if (root.gameService.shouldEndGame()) {
            root.gameService.endGame()
        } else { // triggers refreshToEnd()

            onAllRefreshables { refreshAfterTurn() }
        }
    }
    /**
     * Discard a hand card onto the discard stack and draw a replacement.
     *
     * Flow:
     *  Validates the card is in the current player's hand.
     *  Moves the card to the discard stack and logs the action.
     *  Refreshes hand/discard/log.
     *  Draws a replacement card (refill from discard if draw stack is empty).
     *  If a *refill* happened and *no* combination occurred since the last shuffle
     *   (`combinedSinceShuffle == false`), the *game ends* .
     *  Otherwise, the turn ends and UI is refreshed.
     *
     * Notes:
     *  Refill is handled by `GameService.drawCard()`/`refillDrawStack()`.
     *  This method relies on the `combinedSinceShuffle` flag to decide post-refill termination.
     *
     * Side effects: Mutates hand/discard, may refill/draw, updates log, may end the game.
     *
     * @param card The hand card to discard.
     */
    fun discardCard(card: Card) {
        val game = root.currentGame ?: return

        //  Validate: card must be in hand
        if (card !in game.currentPlayer.handCards) {
            game.log.add("❗ ${game.currentPlayer.name} wanted to discard $card , but it is not in the hand.")
            onAllRefreshables { refreshLog() }
            return
        }

        //  Put card onto the discard stack
        game.currentPlayer.handCards.remove(card)
        game.discardStack.addLast(card)
        game.log.add( "${game.currentPlayer.name} places $card on the discard pile.")

        // Refresh hand/discard/log
        val idx = if (game.currentPlayer === game.player1) 0 else 1
        onAllRefreshables {
            refreshHand(idx)
            refreshDiscardStack()
            refreshLog()
        }

        // Record whether we were about to refill (draw stack empty before draw)
        val hadToRefill = game.drawStack.isEmpty()
        // Draw a replacement (may trigger refill)
        root.gameService.drawCard()

        // If a refill occurred AND no combination since last shuffle → game ends
        if (hadToRefill && !game.combinedSinceShuffle) {
            root.gameService.endGame(); return
        }

        // Normal end of turn
        onAllRefreshables { refreshAfterTurn() }
    }

    /**
     * Destroy the top card of a staircase column at a cost of 5 points (once per turn).
     *
     * Rules:
     *  The target card must be *on top* of some staircase column.
     *  The current player must have at least *5 points*.
     *  A player can destroy at most one card per turn.
     *
     * Effects:
     *  Deducts 5 points, moves the destroyed card to the discard stack,
     *   sets `hasDestroyed = true`, logs, and refreshes the UI.
     *  If another card lies underneath, it becomes visible .
     *  If the game meets an end condition afterward, it will end; otherwise the turn ends.
     *
     * Side effects: Mutates score, staircase, discard, flags, log; may end the game.
     *
     * @param card The staircase card to destroy (must be currently visible/top).
     */
    fun destroyCard(card: Card) {
        val game = root.currentGame ?: return
        val player = game.currentPlayer

        //  Already destroyed this turn?
        if (player.hasDestroyed) {
            game.log.add("❗ ${player.name} has already destroyed a card in this turn.")
            onAllRefreshables { refreshLog() }
            return
        }

        //  Must be a top-of-column staircase card (face up)
        val colIndex = game.staircase.indexOfFirst { col -> col.lastOrNull() === card }
        if (colIndex == -1) {
            game.log.add( "❗ card $card cannot be destroyed (it is not on top of the staircase).")
            onAllRefreshables { refreshLog() }
            return
        }

        //  Must have enough points (min 5)
        if (player.score < 5) {
            game.log.add( "❗ destruction not possible: ${player.name} has less than 5 points.")
            onAllRefreshables { refreshLog() }
            return
        }

        //  Pay cost and move card to discard
        player.score -= 5
        game.staircase[colIndex].removeLast()
        game.discardStack.addLast(card)

        //  Mark that destruction has been used this turn
        player.hasDestroyed = true

        //  Reveal underneath card, if any
        val hasUnderneath = game.staircase[colIndex].isNotEmpty()
        if (hasUnderneath) {
            game.log.add("under $card, the next card becomes visible.")
        }

        //  Log
        game.log.add("${player.name} destroys $card (-5 points).")

        //  Refresh affected areas
        val idx = if (player === game.player1) 0 else 1
        onAllRefreshables {
            refreshStaircase(colIndex)
            refreshDiscardStack()
            refreshHand(idx)
            refreshScore(idx)
            refreshLog()
        }

        //  End check
        if (root.gameService.shouldEndGame()) {
            root.gameService.endGame()   //-> refreshToEnd()
            return
        }
    }
    /**
     * Switch to the next player and start their turn.
     *
     * What it does:
     *  Toggles `currentPlayer` between player1 and player2,
     *  Resets per-turn flags for the *new* current player ,
     *  Logs the turn start and refreshes the new player's hand and the log.
     */
    fun startTurn() {
        val game = root.currentGame ?: return

        //  Switch player
        game.currentPlayer = if (game.currentPlayer === game.player1) {
            game.player2
        } else {
            game.player1
        }

        //  Reset turn flags for the new player
        game.currentPlayer.hasDestroyed = false

        //  Log
        game.log.add("— Start turn: ${game.currentPlayer.name} —")

        //  Show the new player's cards
        val idx = if (game.currentPlayer === game.player1) 0 else 1
        onAllRefreshables {
            refreshHand(idx)
            refreshLog()
        }
    }

}
