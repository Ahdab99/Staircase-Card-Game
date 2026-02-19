package entity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * Tests for the [Card] data class.
 */
class CardTest {

    /**
     * Tests that two [Card] instances with the same suit and value are structurally equal.
     */
    @Test
    fun `structural equality - same suit and value`() {
        val a = Card(CardSuit.HEARTS, CardValue.SEVEN)
        val b = Card(CardSuit.HEARTS, CardValue.SEVEN)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    /**
     * Tests that [Card] instances with different suits or values are not equal.
     */
    @Test
    fun `inequality - different suit or value`() {
        val base = Card(CardSuit.HEARTS, CardValue.SEVEN)
        val diffSuit = Card(CardSuit.SPADES, CardValue.SEVEN)
        val diffValue = Card(CardSuit.HEARTS, CardValue.EIGHT)
        assertNotEquals(base, diffSuit)
        assertNotEquals(base, diffValue)
    }

    /**
     * Tests the [toString] method for a [Card], ensuring it follows the "VALUE of SUIT" format.
     */
    @Test
    fun `toString has VALUE of SUIT format`() {
        val c = Card(CardSuit.SPADES, CardValue.ACE)
        assertEquals("ACE of SPADES", c.toString())
    }

    /**
     * Tests that destructuring a [Card] follows the constructor order (suit, then value).
     */
    @Test
    fun `destructuring follows constructor order (suit then value)`() {
        val card = Card(CardSuit.CLUBS, CardValue.QUEEN)
        val (suit, value) = card
        assertEquals(CardSuit.CLUBS, suit)
        assertEquals(CardValue.QUEEN, value)
    }
}