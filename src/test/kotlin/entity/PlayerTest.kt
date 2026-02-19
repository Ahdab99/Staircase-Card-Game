package entity

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Tests for the [Player] data class.
 */
class PlayerTest {

    /**
     * Tests that the default values of [Player] are initialized correctly.
     */
    @Test
    fun `defaults are initialized correctly`() {
        val p = Player()
        assertEquals("Player", p.name)
        assertEquals(0, p.score)
        assertFalse(p.hasDestroyed)
        assertTrue(p.handCards.isEmpty())
        assertTrue(p.collectedCards.isEmpty())
        // don't assert full toString (brittle), just a sanity check:
        assertTrue(p.toString().startsWith("Player(name="))
    }

    /**
     * Tests that custom initialization values are respected when creating a [Player].
     */
    @Test
    fun `custom init values are respected`() {
        val hand = mutableListOf(Card(CardSuit.HEARTS, CardValue.SEVEN))
        val collected = mutableListOf(Card(CardSuit.SPADES, CardValue.ACE))
        val p = Player(name = "Alice", score = 5, hasDestroyed = true, handCards = hand, collectedCards = collected)

        assertEquals("Alice", p.name)
        assertEquals(5, p.score)
        assertTrue(p.hasDestroyed)
        assertContentEquals(hand, p.handCards)
        assertContentEquals(collected, p.collectedCards)
    }

    /**
     * Tests that the [score] and [hasDestroyed] properties can be updated.
     */
    @Test
    fun `score and hasDestroyed can be updated`() {
        val p = Player(name = "Bob")
        p.score += 10
        assertEquals(10, p.score)
        p.score -= 3
        assertEquals(7, p.score)

        assertFalse(p.hasDestroyed)
        p.hasDestroyed = true
        assertTrue(p.hasDestroyed)
        p.hasDestroyed = false
        assertFalse(p.hasDestroyed)
    }

    /**
     * Tests that [handCards] can be modified by adding and removing cards.
     */
    @Test
    fun `handCards can be modified`() {
        val p = Player(name = "Carol")
        val c1 = Card(CardSuit.CLUBS, CardValue.NINE)
        val c2 = Card(CardSuit.DIAMONDS, CardValue.TEN)

        p.handCards += c1
        p.handCards += c2
        assertEquals(2, p.handCards.size)
        assertTrue(p.handCards.containsAll(listOf(c1, c2)))

        p.handCards.remove(c1)
        assertEquals(listOf(c2), p.handCards)
    }

    /**
     * Tests that [collectedCards] can be modified by adding new cards.
     */
    @Test
    fun `collectedCards can be modified`() {
        val p = Player(name = "Dave")
        val won = Card(CardSuit.HEARTS, CardValue.ACE)
        p.collectedCards += won
        assertEquals(1, p.collectedCards.size)
        assertEquals(won, p.collectedCards.first())
    }

    /**
     * Tests that [Player] equality is based on its properties.
     */
    @Test
    fun `data class equality is by properties`() {
        val p1 = Player(name = "Eve", score = 0, hasDestroyed = false)
        val p2 = Player(name = "Eve", score = 0, hasDestroyed = false)
        assertEquals(p1, p2) // lists equal (both empty), so objects equal

        val p3 = p2.copy(score = 1) // change one property
        assertNotEquals(p2, p3)
    }
}