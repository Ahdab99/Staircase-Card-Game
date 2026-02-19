package entity

/**
 * Represents a player in the Kartentreppe game.
 *
 * Summary: A player has a name, a score, status flags, and card lists
 * (hand cards and collected cards).
 *
 * @constructor Creates a player with optional default values.
 * @property name Display name of the player (default: "Player").
 * @property score Current score.
 * @property hasDestroyed Flag indicating whether the player has already
 *                       “destroyed”/removed a card or combo this turn (rule check).
 * @property handCards Cards currently held in the player's hand.
 * @property collectedCards Cards collected by the player during the game
 *                          (for scoring/endgame evaluation).
 */
data class Player(
    val name: String = "Player",
    var score: Int = 0,
    var hasDestroyed: Boolean = false,
    val handCards: MutableList<Card> = mutableListOf(),
    val collectedCards: MutableList<Card> = mutableListOf()
)
