package gui

import entity.Card
import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.gamecomponentviews.CardView
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual

/**
 * Simple end-of-game scene.
 *
 * Shows both players, their scores and all collected cards.
 * Also highlights the winner and offers a restart button.
 */
class ResultScene(private val app: KartentreppeApplication,
    private val rootService: RootService
) : BoardGameScene(1920, 1080), Refreshable {

    private val cardImageLoader = CardImageLoader()

    /** All CardViews currently shown for player 1 and 2 (to remove on refresh). */
    private val p1CardViews = mutableListOf<CardView>()
    private val p2CardViews = mutableListOf<CardView>()

    /** Vertical divider between the two player areas. */
    private val divider = Label(
        width = 2,
        height = 700,
        posX = 960.0,
        posY = 150.0,
        text = ""
    ).apply {
        visual = ColorVisual(0, 0, 0)
    }

    /** Player 1 name label (left side). */
    private val p1NameLabel = Label(
        width = 350,
        height = 50,
        posX = 250.0,
        posY = 80.0,
        text = "PLAYER 1",
        font = Font(size = 26, fontWeight = Font.FontWeight.BOLD)
    ).apply {
        visual = ColorVisual(230, 230, 230)
        alignment = tools.aqua.bgw.core.Alignment.CENTER
    }

    /** Player 2 name label (right side). */
    private val p2NameLabel = Label(
        width = 350,
        height = 50,
        posX = 1070.0,
        posY = 80.0,
        text = "PLAYER 2",
        font = Font(size = 26, fontWeight = Font.FontWeight.BOLD)
    ).apply {
        visual = ColorVisual(230, 230, 230)
        alignment = tools.aqua.bgw.core.Alignment.CENTER
    }

    /** Score labels for both players. */
    private val p1ScoreLabel = Label(
        width = 200,
        height = 40,
        posX = 325.0,
        posY = 150.0,
        text = "Score: 0",
        font = Font(size = 20)
    ).apply {
        visual = ColorVisual(230, 230, 230)
        alignment = tools.aqua.bgw.core.Alignment.CENTER
    }

    private val p2ScoreLabel = Label(
        width = 200,
        height = 40,
        posX = 1345.0 - 200.0,
        posY = 150.0,
        text = "Score: 0",
        font = Font(size = 20)
    ).apply {
        visual = ColorVisual(230, 230, 230)
        alignment = tools.aqua.bgw.core.Alignment.CENTER
    }

    /** Button to start a new game with the same player names. */
    private val restartButton = Button(
        width = 200,
        height = 60,
        posX = 860.0,
        posY = 900.0,
        text = "RESTART",
        font = Font(size = 22)
    ).apply {
        onMouseClicked = {
            app.showGameScene(app.mainMenuScene)
        }
    }

    init {
        background = ColorVisual(58, 111, 74)

        addComponents(
            divider,
            p1NameLabel,
            p2NameLabel,
            p1ScoreLabel,
            p2ScoreLabel,
            restartButton
        )
    }

    /** Called when the game ends and the result screen should be updated. */
    override fun refreshToEnd() {
        updateFromGame()
    }

    /** Also update when a new game starts, to reset result view if reused. */
    override fun refreshAfterStartGame() {
        updateFromGame()
    }

    /** Reads data from the current game and updates labels and card grids. */
    private fun updateFromGame() {
        val game = rootService.currentGame ?: return

        // Names & scores
        val p1 = game.player1
        val p2 = game.player2

        p1NameLabel.text = p1.name
        p2NameLabel.text = p2.name

        p1ScoreLabel.text = "Score: ${p1.score}"
        p2ScoreLabel.text = "Score: ${p2.score}"

        // Winner highlight: simple yellow background for winner name
        val winnerColor = ColorVisual(255, 230, 150)
        val normalColor = ColorVisual(230, 230, 230)

        when {
            p1.score > p2.score -> {
                p1NameLabel.visual = winnerColor
                p2NameLabel.visual = normalColor
            }
            p2.score > p1.score -> {
                p2NameLabel.visual = winnerColor
                p1NameLabel.visual = normalColor
            }
            else -> { // tie
                p1NameLabel.visual = normalColor
                p2NameLabel.visual = normalColor
            }
        }

        // Rebuild collected card views
        clearCardViews()
        buildCardGridForPlayer(
            cards = p1.collectedCards,
            startX = 260.0,
            startY = 220.1,
            storeIn = p1CardViews
        )
        buildCardGridForPlayer(
            cards = p2.collectedCards,
            startX = 1040.0,
            startY = 220.0,
            storeIn = p2CardViews
        )
    }

    /** Removes all existing CardViews from the scene. */
    private fun clearCardViews() {
        p1CardViews.forEach { removeComponents(it) }
        p2CardViews.forEach { removeComponents(it) }
        p1CardViews.clear()
        p2CardViews.clear()
    }

    /**
     * Builds a grid of card pairs for one player.
     *
     * Cards are shown in pairs (2 cards next to each other) in several rows.
     */
    private fun buildCardGridForPlayer(
        cards: List<Card>,
        startX: Double,
        startY: Double,
        storeIn: MutableList<CardView>
    ) {
        // Group into pairs like [c1,c2]
        val pairs = cards.chunked(2)

        val pairWidth = 150.0  // space per pair (2 cards)
        val pairHeight = 110.0
        val cardsPerRow = 4

        pairs.forEachIndexed { index, pair ->
            val row = index / cardsPerRow
            val col = index % cardsPerRow

            val baseX = startX + col * pairWidth
            val baseY = startY + row * pairHeight

            pair.forEachIndexed { i, card ->
                val cardView = createCardView(card)
                cardView.posX = baseX + i * 60.0
                cardView.posY = baseY
                addComponents(cardView)
                storeIn += cardView
            }
        }
    }

    /** Creates a simple face-up CardView for the given card. */
    private fun createCardView(card: Card): CardView =
        CardView(
            width = 60.0,
            height = 90.0,
            front = cardImageLoader.frontImageFor(card.suit, card.value),
            back = cardImageLoader.backImage
        ).apply {
            showFront()
        }
}
