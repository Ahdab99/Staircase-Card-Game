package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual

/**
 * Main menu scene shown when the application starts.
 *
 * Allows players to enter their names and begin a new game.
 *
 * @param rootService Central [RootService] used to start the game.
 */
class MainMenuScene(private val rootService: RootService) :
    BoardGameScene(1920, 1080), Refreshable {

    private val titleLabel = Label(
        width = 800,
        height = 100,
        posX = 560.0,
        posY = 80.0,
        text = "KARTENTREPPE",
        font = Font(size = 48, fontWeight = Font.FontWeight.BOLD)
    ).apply {
        visual = ColorVisual(230, 230, 230)
        alignment = tools.aqua.bgw.core.Alignment.CENTER
    }


    private val menuPanel = Label(
        width = 700,
        height = 500,
        posX = 610,
        posY = 230,
        text = ""
    ).apply {
        visual = ColorVisual(240, 240, 240)
    }

    private val player1Label = Label(
        width = 200,
        height = 45,
        posX = 720,
        posY = 300,
        text = "Player 1:",
        font = Font(size = 28)
    )

    private val player1Field = TextField(
        width = 380,
        height = 50,
        posX = 880,
        posY = 300,
        prompt = "Name"
    )

    private val player2Label = Label(
        width = 200,
        height = 45,
        posX = 720,
        posY = 380,
        text = "Player 2:",
        font = Font(size = 28)
    )

    private val player2Field = TextField(
        width = 380,
        height = 50,
        posX = 880,
        posY = 380,
        prompt = "Name"
    )

    /**
     * Button that starts a new game using the entered player names.
     * The scene switch is handled by the application via refresh callbacks.
     */
    private val startButton = Button(
        width = 200,
        height = 60,
        posX = 860,
        posY = 550,
        text = "Start",
        font = Font(size = 26)
    ).apply {
        onMouseClicked = {
            val n1 = player1Field.text
            val n2 = player2Field.text

            rootService.gameService.startGame(n1, n2)
        }
    }

    init {
        background = ColorVisual(58,111,74)
        addComponents(
            titleLabel,
            menuPanel,
            player1Label, player1Field,
            player2Label, player2Field,
            startButton
        )
    }
}
