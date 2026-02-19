package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual

/**
 * Simple transition scene shown between two player turns.
 *
 * Hides the game board and shows who play next.
 * The next player confirms by pressing "Continue".
 */

class StartTurnScene(
    private val app: KartentreppeApplication,
    private val rootService: RootService
) : BoardGameScene(1920, 1080), Refreshable {

    /** Dark rounded panel centered on screen. */
    private val panel = Label(
        width = 500,
        height = 300,
        posX = 710.0,
        posY = 300.0,
        text = ""
    ).apply {
        visual = ColorVisual(0, 0, 0)
    }

    private val titleLabel = Label(
        width = 500,
        height = 70,
        posX = 710.0,
        posY = 330.0,
        text = "Next Player",
        font = Font(size = 34, fontWeight = Font.FontWeight.BOLD)
    ).apply {
        visual = ColorVisual(230, 230, 230)
        alignment = tools.aqua.bgw.core.Alignment.CENTER
    }


    /** Displays the upcoming player's name in a button-style UI element. */
    private val nextPlayerButton = Button(
        width = 300,
        height = 60,
        posX = 810.0,
        posY = 410.0,
        text = "PLAYER X",
        font = Font(size = 22)
    )

    /** Button used to confirm the next player and start their turn. */
    private val continueButton = Button(
        width = 220,
        height = 55,
        posX = 850.0,
        posY = 490.0,
        text = "CONTINUE",
        font = Font(size = 20)
    ).apply {
        onMouseClicked = {
            rootService.playerService.startTurn()
            app.showGameScene(app.gameScene)
        }
    }

    init {
        background = ColorVisual(58, 111, 74)

        addComponents(
            panel,
            titleLabel,
            nextPlayerButton,
            continueButton
        )
    }

    /** Updates the display after a turn ends. */
    override fun refreshAfterTurn() {
        updatePlayerName()
    }

    /** Updates the display when a new game starts. */
    override fun refreshAfterStartGame() {
        updatePlayerName()
    }

    /** Sets the correct next player's name on the button. */
    private fun updatePlayerName() {
        val game = rootService.currentGame ?: return
        val next =
            if (game.currentPlayer === game.player1) game.player2
            else game.player1

        nextPlayerButton.text = next.name.uppercase()
    }
}
