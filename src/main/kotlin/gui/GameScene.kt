package gui

import entity.Card
import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.container.LinearLayout
import tools.aqua.bgw.components.gamecomponentviews.CardView
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.BidirectionalMap
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.components.uicomponents.ListView


/**
 * Main in-game scene.
 *
 * Shows hands, staircase, draw/discard stacks, score and log
 * and updates itself through [Refreshable] callbacks.
 *
 * @constructor Creates a new scene bound to the given [rootService].
 * @property rootService Access to game state and services.
 */
class GameScene(
    private val rootService: RootService
) : BoardGameScene(1920, 1080, background = ColorVisual(Color(58, 111, 74))), Refreshable {

    /** Maps entity [Card]s to their [CardView]s and back. */
    private val cardMap: BidirectionalMap<Card, CardView> = BidirectionalMap()

    /** Object creation */
    private val cardImageLoader = CardImageLoader()

    /** Currently selected hand card, if any. */
    private var selectedHandCard: Card? = null

    /** Currently selected staircase card, if any. */
    private var selectedStairCard: Card? = null

    /** Column index of the selected staircase card, if any. */
    private var selectedStairColumn: Int? = null

    private val infoPanel = Label(
        width = 260,
        height = 120,
        posX = 1400,
        posY = 800,
        text = ""
    ).apply {
        visual = ColorVisual(240, 240, 240)
    }

    private val logView = ListView<String>(
        width = 500,
        height = 250,
        posX = 40,
        posY = 760
    ).apply {
        visual = ColorVisual(240, 240, 240)
        font = Font(size = 14)
    }


    private val scoreLabel = Label(
        width = 200,
        height = 40,
        posX = 1430,
        posY = 810,
        text = "Score: 0",
        font = Font(size = 22)
    )

    private val currentPlayerLabel = Label(
        width = 200,
        height = 40,
        posX = 1430,
        posY = 870,
        text = "Player",
        font = Font(size = 20)
    )

    private val combineButton = Button(
        width = 140,
        height = 40,
        posX = 200,
        posY = 260.0,
        text = "Combine",
        font = Font(size = 20)
    ).apply {
        onMouseClicked = {
            val hand = selectedHandCard
            val stair = selectedStairCard

            if (selectedHandCard == null || selectedStairCard == null) {
                rootService.currentGame?.log?.add("❗ You must select 1 hand card and 1 staircase card.")
                updateLog()
            }

            if (hand != null && stair != null) {
                rootService.playerService.combineCard(hand, stair)

                selectedHandCard = null
                selectedStairCard = null
                selectedStairColumn = null
            }
        }
    }

    private val discardButton = Button(
        width = 140,
        height = 40,
        posX = 200,
        posY = 320.0,
        text = "Discard",
        font = Font(size = 20)
    ).apply {
        onMouseClicked = {
            val card = selectedHandCard ?: selectedStairCard
            if (card != null) {
                rootService.playerService.discardCard(card)

                selectedHandCard = null
                selectedStairCard = null
                selectedStairColumn = null
            }
        }
    }

    private val destroyButton = Button(
        width = 140,
        height = 40,
        posX = 200.0,
        posY = 380.0,
        text = "Destroy",
        font = Font(size = 20)
    ).apply {
        onMouseClicked = {
            val card = selectedStairCard
            if (card != null) {
                rootService.playerService.destroyCard(card)

                selectedStairCard = null
                selectedStairColumn = null
            }
        }
    }

    private val drawStackView = CardView(
        width =100,
        height =150,
        posX = 1500.0,
        posY = 380.0,
        front = cardImageLoader.backImage,
        back = cardImageLoader.backImage
    ).apply {
        showBack()
    }

    private val discardStackView = CardView(
        width = 100,
        height = 150.0,
        posX = 1600.0,
        posY = 380.0,
        front = cardImageLoader.blankImage,
        back = cardImageLoader.blankImage
    ).apply {
        showFront()
    }

    private val currentHandLayout = LinearLayout<CardView>(
        posX = 0.0,
        posY = 830.0,
        width = 1920.0,
        height = 200.0,
        alignment = Alignment.CENTER,
        spacing = -40.0
    )

    private val opponentHandLayout = LinearLayout<CardView>(
        posX = 0.0,
        posY = 20.0,
        width = 1920.0,
        height = 200.0,
        alignment = Alignment.CENTER,
        spacing = -40.0
    )

    /** Holds the CardViews for each staircase column (0..4). */
    private val staircaseColumns: List<MutableList<CardView>> =
        List(5) { mutableListOf() }

    init {
        addComponents(
            infoPanel,
            logView,
            scoreLabel,
            currentPlayerLabel,
            drawStackView,
            discardStackView,
            currentHandLayout,
            opponentHandLayout,
            combineButton,
            discardButton,
            destroyButton
        )
    }

    /**
     * X-coordinate of the staircase baseline.
     * This defines where the bottom card of the central column is placed.
     */
    private val staircaseBaseX = 820.0

    /**
     * Y-coordinate of the staircase baseline.
     * All columns align their bottom card at this vertical position.
     */
    private val staircaseBaseY = 700.0

    /**
     * Horizontal distance between adjacent staircase columns.
     */
    private val staircaseXStep = 110.0

    /**
     * Vertical distance between stacked cards within the same column.
     */
    private val staircaseYStep = 140.0



    /**
     * Clears all current card selections (hand and staircase).
     */
    private fun clearSelection() {
        selectedHandCard = null
        selectedStairCard = null
        selectedStairColumn = null
    }

    /**
     * Rebuilds both hands and updates player name and score labels.
     */
    private fun updateCurrentAndOpponent() {
        val game = rootService.currentGame ?: return

        val currentPlayer = game.currentPlayer
        val opponent = if (currentPlayer === game.player1) game.player2 else game.player1

        currentPlayerLabel.text = "Player: ${currentPlayer.name}"
        scoreLabel.text = "Score: ${currentPlayer.score}"

        currentHandLayout.clear()
        currentPlayer.handCards.forEach { card ->
            currentHandLayout.add(createHandCardView(card))
        }

        opponentHandLayout.clear()
        opponent.handCards.forEach { card ->
            opponentHandLayout.add(createOpponentHandCardView(card))
        }
    }

    /**
     * Rebuilds a single staircase column by placing each card at its correct
     * horizontal and vertical offset.
     *
     * The bottom card of each column aligns on the staircase baseline. Higher
     * cards are stacked upward with a fixed vertical step. Columns are mirrored
     * horizontally so the tallest column appears on the left.
     *
     * @param col The staircase column index (0–4).
     */
    private fun updateStaircaseColumn(col: Int) {
        val game = rootService.currentGame ?: return
        val cards = game.staircase[col]

        staircaseColumns[col].forEach { removeComponents(it) }
        staircaseColumns[col].clear()

        if (cards.isEmpty()) return

        val columnBaseX = staircaseBaseX + (2 - col) * staircaseXStep
        val columnBaseY = staircaseBaseY


        cards.forEachIndexed { idx, card ->
            val isTop = idx == cards.lastIndex

            val view = if (isTop) {
                // oberste Karte: offen & klickbar
                createStairCardView(card, col)
            } else {
                // alle anderen: verdeckt, nicht klickbar
                val v = createCardView(card, faceUp = false)
                v.onMouseClicked = { }
                v
            }
            view.posX = columnBaseX
            view.posY = columnBaseY - idx * staircaseYStep

            staircaseColumns[col].add(view)
            addComponents(view)
        }
    }


    /**
     * Redraws all staircase columns.
     */
    private fun updateAllStaircase() {
        val game = rootService.currentGame ?: return
        game.staircase.indices.forEach { updateStaircaseColumn(it) }
    }

    /**
     * Updates the draw stack view based on remaining cards.
     */
    private fun updateDrawStack() {
        val game = rootService.currentGame ?: return
        if (game.drawStack.isEmpty()) {
            drawStackView.frontVisual = cardImageLoader.blankImage
            drawStackView.backVisual = cardImageLoader.blankImage
            drawStackView.showFront()
        } else {
            drawStackView.frontVisual = cardImageLoader.backImage
            drawStackView.backVisual = cardImageLoader.backImage
            drawStackView.showBack()
        }
    }

    /**
     * Updates the discard stack view to show the top card or a blank slot.
     */
    private fun updateDiscardStack() {
        val game = rootService.currentGame ?: return
        if (game.discardStack.isEmpty()) {
            discardStackView.frontVisual = cardImageLoader.blankImage
            discardStackView.backVisual = cardImageLoader.blankImage
            discardStackView.showFront()
        } else {
            val top = game.discardStack.last()
            discardStackView.frontVisual =
                cardImageLoader.frontImageFor(top.suit, top.value)
            discardStackView.backVisual = cardImageLoader.backImage
            discardStackView.showFront()
        }
    }

    /**
     * Renders the last log entries into the log label.
     */
    private fun updateLog() {
        val game = rootService.currentGame ?: return

        // letzte 6 Log-Einträge
        val logLines = game.log.takeLast(6)

        logView.items.clear()

        if (logLines.isEmpty()) {
            logView.items.add("LOG")
        } else {
            logView.items.addAll(logLines)
        }
    }


    /**
     * Updates the score label if the given player is currently active.
     *
     * @param index 0 for player1, 1 for player2.
     */
    private fun updateScore(index: Int) {
        val game = rootService.currentGame ?: return
        val player = if (index == 0) game.player1 else game.player2
        if (player == game.currentPlayer) {
            scoreLabel.text = "Score: ${player.score}"
        }
    }

    /**
     * Rebuilds the whole scene after a new game is started.
     */
    override fun refreshAfterStartGame() {
        cardMap.clear()
        clearSelection()
        updateCurrentAndOpponent()
        updateAllStaircase()
        updateDrawStack()
        updateDiscardStack()
        updateLog()
    }

    /**
     * Called when one staircase column has changed.
     *
     * @param index Column index to refresh.
     */
    override fun refreshStaircase(index: Int) {
        updateStaircaseColumn(index)
    }

    /**
     * Called when a player's hand changes.
     *
     * @param index Player index (0 or 1).
     */
    override fun refreshHand(index: Int) {
        updateCurrentAndOpponent()
    }

    /**
     * Called when new log messages are available.
     */
    override fun refreshLog() {
        updateLog()
    }

    /**
     * Called when the discard stack changes.
     */
    override fun refreshDiscardStack() {
        updateDiscardStack()
    }

    /**
     * Called when the draw stack changes.
     */
    override fun refreshDrawStack() {
        updateDrawStack()
    }

    /**
     * Called when a player's score has changed.
     *
     * @param index Player index whose score changed.
     */
    override fun refreshScore(index: Int) {
        updateScore(index)
    }

    /**
     * Creates a [CardView] for the given [card] and registers it in [cardMap].
     *
     * @param card The model card.
     * @param faceUp Whether the card is initially shown face-up.
     * @return The created [CardView].
     */
    private fun createCardView(card: Card, faceUp: Boolean): CardView {
        val view = CardView(
            width = 90,
            height = 130,
            front = cardImageLoader.frontImageFor(card.suit, card.value),
            back = cardImageLoader.backImage
        )

        if (faceUp) view.showFront() else view.showBack()

        cardMap.add(card to view)
        return view
    }

    /**
     * Creates a clickable [CardView] for a hand card of the current player.
     *
     * @param card The hand card.
     * @return A clickable [CardView] for this card.
     */
    private fun createHandCardView(card: Card): CardView {
        val view = createCardView(card, faceUp = true)

        view.onMouseClicked = {
            selectedHandCard = card
        }

        return view
    }

    /**
     * Creates a face-down, non-clickable [CardView] for an opponent card.
     *
     * @param card The opponent's card.
     * @return A face-down [CardView].
     */
    private fun createOpponentHandCardView(card: Card): CardView {
        return createCardView(card, faceUp = false)
    }

    /**
     * Creates a clickable [CardView] for a visible staircase card.
     *
     * @param card The staircase card.
     * @param columnIndex Column index where this card is located.
     * @return A clickable [CardView] for the staircase card.
     */
    private fun createStairCardView(card: Card, columnIndex: Int): CardView {
        val view = createCardView(card, faceUp = true)

        view.onMouseClicked = {
            selectedStairCard = card
            selectedStairColumn = columnIndex
        }

        return view
    }
}
