package entity

/**
 * Represents a playing card with suit and value.
 *
 * Summary: A card consists of [suit] and [value].
 * Details: Defined as a `data class` to get structural equality,
 * convenient copying, and readable output.
 *
 * @property suit The card suit, see [CardSuit].
 * @property value The card value, see [CardValue].
 */
data class Card(
    val suit: CardSuit,
    val value: CardValue
) {
    /**
     * Returns a human-readable representation of the card.
     *
     * @return A string in the format "`VALUE of SUIT`".
     */
    override fun toString(): String = "${value.name} of ${suit.name}"
}
