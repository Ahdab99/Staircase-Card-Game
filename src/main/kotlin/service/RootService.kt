package service

import entity.KartentreppeGame
/**
 * The root service class is responsible for managing services and the entity layer reference.
 * This class acts as a central hub for every other service within the application.
 *
 * What it does:
 * Keeps the mutable reference to the current game .
 * Creates and shares the services ([gameService], [playerService]).
 * Fans out UI/listener registrations to all services via [addRefreshable].
 *
 * @constructor Creates a root container and initializes its services bound to this root.
 * @property currentGame The game currently in progress; `null` when no game is running.
 * @property gameService Game-level actions (setup, draw/refill, end checks).
 * @property playerService Player actions (combine, discard, destroy, turn switching).
 */


class RootService {
    /**
     * The active game instance or `null` if no game is running.
     *
     * Note: Setter is `internal` to limit write-access to this module
     * (used by service [GameService] during setup/teardown).
     */
    var currentGame: KartentreppeGame? = null
        internal set

    /** Service for game lifecycle and deck/stack operations. */
    val gameService = GameService(this)

    /** Service for player moves and turn handling. */
    val playerService = PlayerService(this)

    /**
     * Register a UI/listener with **both** services so it receives refresh callbacks.
     *
     * @param r The refreshable to subscribe to service updates.
     */
    fun addRefreshable(r: Refreshable) {
        gameService.addRefreshable(r)
        playerService.addRefreshable(r)
    }
}