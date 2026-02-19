package service

/**
 * This interface provides a mechanism for the service layer classes to communicate
 * (usually to the GUI classes) that certain changes have been made to the entity
 * layer, so that the user interface can be updated accordingly.
 *
 * Default (empty) implementations are provided for all methods, so that implementing
 * GUI classes only need to react to events relevant to them.
 *
 * @see AbstractRefreshingService
 */
interface Refreshable {

    /** Game just started. Initialize the screen (hands, stacks, staircase, log). */
    fun refreshAfterStartGame() {}

    /**
     * A single staircase column changed (top card revealed/removed, destroy, etc.).
     *
     * @param index Column index to update (typically 0..4).
     */
    fun refreshStaircase(index: Int) {}

    /**
     * A player's hand changed (draw, combine, discard).
     *
     * @param index Player index: `0` for player 1, `1` for player 2.
     */
    fun refreshHand(index: Int) {}

    /** The game log gained new entries. Re-render the log view. */
    fun refreshLog() {}

    /** The discard stack changed (card added/moved). Re-render discard area. */
    fun refreshDiscardStack() {}

    /** The draw stack changed (refill/shuffle/draw). Re-render draw area. */
    fun refreshDrawStack() {}

    /** A regular turn finished. Update turn-related UI */
    fun refreshAfterTurn() {}

    /** The game ended. Show end screen/results and final state. */
    fun refreshToEnd() {}

    /** A player's score changed. Use 0 for player 1 and 1 for player 2. */
    fun refreshScore(index: Int) {}

}