package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.BoardGameApplication

/**
 * The application owns the shared [RootService],creates all scenes, registers itself and these scenes as refreshable,
 * controls scene switching based on events triggered from the service layer.
 */
class KartentreppeApplication :
    BoardGameApplication("Kartentreppe"), Refreshable {

    /** Central service container giving access to game and player services. */
    val rootService: RootService = RootService()

    /** Menu shown at the start of the game for entering player names. */
    val mainMenuScene = MainMenuScene(rootService)

    /** Main gameplay scene where the card interactions take place. */
    val gameScene = GameScene( rootService)

    /** Scene shown between turns to confirm the next player. */
    val startTurnScene = StartTurnScene(this, rootService)

    /** Scene shown once the game has ended to display the results. */
    val resultScene = ResultScene(this,rootService)

    init {
        // Register application + scenes as refresh listeners,
        // so they react to service-layer events.
        rootService.addRefreshable(this)
        rootService.addRefreshable(mainMenuScene)
        rootService.addRefreshable(gameScene)
        rootService.addRefreshable(startTurnScene )
        rootService.addRefreshable(resultScene)

        // The application begins with the main menu.
        showGameScene(mainMenuScene)
    }

    /**
     * Triggered when a new game has been initialized in the service layer.
     * Switches from the menu to the main gameplay scene.
     */
    override fun refreshAfterStartGame() {
        showGameScene(gameScene)
    }

    /**
     * Triggered after a player finishes their turn.
     * Shows the intermediate screen before the next player begins.
     */
    override fun refreshAfterTurn() {
        showGameScene(startTurnScene)
    }

    /**
     * Triggered when the game has ended.
     * Displays the result screen with final scores.
     */
    override fun refreshToEnd() {
        showGameScene(resultScene)
    }
}
