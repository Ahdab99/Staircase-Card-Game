package service

import kotlin.test.*

/**
 * Tests for [RootService].
 *
 * My Goal:
 * Verify service initialization and game wiring.
 * Verify that refresh listeners are fanned out via [RootService.addRefreshable].
 */
class RootServiceTest {

    /**
     * Given a fresh RootService
     * When we inspect it
     * Then it should have both services initialized and no running game yet.
     */
    @Test
    fun initialization_hasServices_andNoGame() {
        // Given
        val root = RootService()

        // Then
        assertNotNull(root.gameService, "GameService should be initialized")
        assertNotNull(root.playerService, "PlayerService should be initialized")
        assertNull(root.currentGame, "No game should be running initially")
    }

    /**
     * Given a RootService
     * When we start a game via GameService
     * Then currentGame should be non-null and wired to players.
     */
    @Test
    fun startGame_setsCurrentGame() {
        // Given
        val root = RootService()

        // When
        root.gameService.startGame("Alice", "Bob")

        // Then
        val game = root.currentGame
        assertNotNull(game, "Game should be created by startGame")
        assertEquals("Alice", game.player1.name)
        assertEquals("Bob",   game.player2.name)
    }

    /**
     * a RootService with a registered Refreshable
     * When we start a game (which triggers refresh events)
     * Then the Refreshable should have received at least one refresh callback.
     */
    @Test
    fun addRefreshable_registersToBothServices_andGetsNotified() {
        // Given
        val root = RootService()
        var afterStartCalled = false
        var handRefreshedForIndex: Int? = null

        val r = object : Refreshable {
            override fun refreshAfterStartGame() { afterStartCalled = true }
            override fun refreshHand(index: Int) { handRefreshedForIndex = index }
        }

        // When
        root.addRefreshable(r)
        root.gameService.startGame("Alice", "Bob") // should fan out callbacks

        // Then
        assertTrue(afterStartCalled, "refreshAfterStartGame should have been called")
        assertNotNull(handRefreshedForIndex, "At least one hand refresh should be triggered")
    }
}
