package entity

/**
 * Represents the **Kartentreppe** card game.
 *
 * Summary: Holds the complete game state (piles, players, log).
 * Details: Uses [ArrayDeque] for all piles (lightweight & fast). The
 *
 * Key parts: [staircase], [drawStack], [discardStack], [currentPlayer].
 */
class KartentreppeGame (
    /**
     * Chronological log of game actions.
     * @property log Text entries (e.g., "Player 1 draws a card").
     */
    val log: MutableList<String> = mutableListOf(),

    /**
     * The five columns of the staircase (top = last element).
     * @property staircase Playfield represented as a list of deques.
     */
    val staircase: List<ArrayDeque<Card>> = List(5) { ArrayDeque() },

    /**
     * Turn flag: has a card already been removed this turn?
     * @property hasRemoved Marks the rule state in the current turn.
     */
    var hasRemoved: Boolean = false,

    /**
     * First player of the match.
     * @property player1 Instance of [Player] named "Player 1".
     */
    val player1: Player,

    /**
     * Second player of the match.
     * @property player2 Instance of [Player] named "Player 2".
     */
    val player2: Player,

    /**
     * Currently active player.
     * @property currentPlayer Reference to the player whose turn it is.
     */
    var currentPlayer: Player,

    /**
     * Draw pile (top = last element).
     * @property drawStack Source for new [Card] objects.
     */
    val drawStack: ArrayDeque<Card> = ArrayDeque(),

    /**
     * Discard pile (top = last element).
     * @property discardStack Target for discarded [Card] objects.
     */
    val discardStack: ArrayDeque<Card> = ArrayDeque(),

    var combinedSinceShuffle: Boolean = false

)

