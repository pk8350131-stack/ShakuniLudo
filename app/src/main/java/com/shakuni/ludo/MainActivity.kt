package com.shakuni.ludo

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import kotlin.random.Random
import kotlin.math.abs
import kotlin.math.hypot

class MainActivity : Activity() {

    private val gold = Color.rgb(225, 183, 85)
    private val dark = Color.rgb(15, 13, 21)

    private val colors = intArrayOf(
        Color.rgb(220, 55, 65),
        Color.rgb(45, 170, 95),
        Color.rgb(65, 115, 225),
        Color.rgb(235, 185, 45)
    )

    private val names = arrayOf("RED", "GREEN", "BLUE", "YELLOW")
    private val starts = intArrayOf(1, 14, 27, 40)
    private val safe = setOf(1, 9, 14, 22, 27, 35, 40, 48)

    private lateinit var root: LinearLayout
    private lateinit var board: BoardView
    private lateinit var status: TextView
    private lateinit var diceLabel: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var playerCount = 2
    private var vsComputer = true
    private var turn = 0
    private var dice = 0
    private var pendingRoll = false
    private var gameOver = false
    private var computerThinking = false

    // -1 = yard, 0..50 = track, 51..55 = home lane, 56 = finished
    private var tokens = Array(4) { IntArray(4) { -1 } }

    private val track = buildList {
        for (c in 0..13) add(0 to c)
        for (r in 1..13) add(r to 13)
        for (c in 12 downTo 0) add(13 to c)
        for (r in 12 downTo 1) add(r to 0)
    }

    private val lanes = arrayOf(
        (1..6).map { it to 6 },
        (1..6).map { 6 to (13 - it) },
        (1..6).map { (13 - it) to 7 },
        (1..6).map { 7 to it }
    )

    private val yards = arrayOf(
        listOf(2f to 2f, 2f to 4f, 4f to 2f, 4f to 4f),
        listOf(2f to 10f, 2f to 12f, 4f to 10f, 4f to 12f),
        listOf(10f to 10f, 10f to 12f, 12f to 10f, 12f to 12f),
        listOf(10f to 2f, 10f to 4f, 12f to 2f, 12f to 4f)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        showHome()
    }

    private fun makeText(value: String, size: Float, color: Int = Color.WHITE) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            setPadding(8, 10, 8, 10)
            typeface = Typeface.create("serif", Typeface.BOLD)
        }

    private fun makeButton(value: String, action: () -> Unit) =
        makeText(value, 17f, gold).apply {
            background = GradientDrawable().apply {
                setColor(Color.rgb(35, 30, 42))
                setStroke(2, gold)
                cornerRadius = 18f
            }
            setOnClickListener { action() }
        }

    private fun params() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { setMargins(0, 6, 0, 6) }

    private fun screen() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(14, 12, 14, 12)
        setBackgroundColor(dark)
    }

    private fun showHome() {
        val layout = screen()
        layout.addView(makeText("♛", 72f, gold))
        layout.addView(makeText("SHAKUNI LUDO", 31f, gold))
        layout.addView(makeText("THE ROYAL BOARD GAME", 14f))

        layout.addView(makeButton("🤖 PLAY VS COMPUTER") {
            playerCount = 2
            vsComputer = true
            startGame()
        }, params())

        layout.addView(makeButton("♟ TWO PLAYERS") {
            playerCount = 2
            vsComputer = false
            startGame()
        }, params())

        layout.addView(makeButton("♟ THREE PLAYERS") {
            playerCount = 3
            vsComputer = false
            startGame()
        }, params())

        layout.addView(makeButton("♟ FOUR PLAYERS") {
            playerCount = 4
            vsComputer = false
            startGame()
        }, params())

        layout.addView(makeText("ROYAL EDITION • 2026", 12f, gold))
        setContentView(layout)
    }

    private fun startGame() {
        tokens = Array(4) { IntArray(4) { -1 } }
        turn = 0
        dice = 0
        pendingRoll = false
        gameOver = false
        computerThinking = false

        val layout = screen()

        layout.addView(makeText("♛ SHAKUNI LUDO ♛", 24f, gold))

        status = makeText("RED PLAYER TURN", 15f, gold)
        layout.addView(status)

        board = BoardView()
        layout.addView(
            board,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        )

        diceLabel = makeText("🎲  -", 29f, gold)
        layout.addView(diceLabel)

        layout.addView(makeButton("🎲 ROLL DICE") {
            rollDice()
        }, params())

        layout.addView(makeButton("🏠 HOME") {
            handler.removeCallbacksAndMessages(null)
            showHome()
        }, params())

        setContentView(layout)
        updateStatus()
    }

    private fun legalTokens(player: Int, value: Int): List<Int> {
        return (0..3).filter { i ->
            val step = tokens[player][i]
            if (step == -1) value == 6
            else step + value <= 56
        }
    }

    private fun rollDice() {
        if (gameOver || pendingRoll || computerThinking) return
        if (vsComputer && turn == 1) return

        dice = Random.nextInt(1, 7)
        pendingRoll = true
        diceLabel.text = "🎲  $dice"

        val legal = legalTokens(turn, dice)

        if (legal.isEmpty()) {
            status.text = "${names[turn]} HAS NO LEGAL MOVE"
            pendingRoll = false

            handler.postDelayed({
                if (!gameOver && dice != 6) nextTurn()
                else updateStatus()
            }, 900)
            return
        }

        status.text = "${names[turn]} ROLLED $dice • SELECT TOKEN"
        board.invalidate()
    }

    private fun moveToken(index: Int) {
        if (gameOver || !pendingRoll) return
        if (index !in legalTokens(turn, dice)) {
            status.text = "NOT A VALID MOVE"
            return
        }

        val player = turn
        val rolled = dice
        val oldStep = tokens[player][index]

        tokens[player][index] =
            if (oldStep == -1) 0 else oldStep + rolled

        var captured = false
        val newStep = tokens[player][index]

        if (newStep in 0..50) {
            val landing = (starts[player] + newStep) % 52

            if (landing !in safe) {
                for (opponent in 0 until playerCount) {
                    if (opponent == player) continue

                    for (t in 0..3) {
                        val opponentStep = tokens[opponent][t]

                        if (opponentStep in 0..50) {
                            val opponentPosition =
                                (starts[opponent] + opponentStep) % 52

                            if (opponentPosition == landing) {
                                tokens[opponent][t] = -1
                                captured = true
                            }
                        }
                    }
                }
            }
        }

        pendingRoll = false
        board.invalidate()

        if (tokens[player].all { it == 56 }) {
            gameOver = true
            status.text = "👑 ${names[player]} WINS!"
            Toast.makeText(
                this,
                "${names[player]} WINS!",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        status.text = when {
            newStep == 56 -> "TOKEN REACHED HOME!"
            captured -> "⚔ TOKEN CAPTURED!"
            oldStep == -1 -> "TOKEN ENTERED THE BOARD"
            else -> "TOKEN MOVED"
        }

        if (rolled != 6 && !captured) {
            nextTurn()
        } else {
            updateStatus()
            if (vsComputer && turn == 1) startComputerTurn()
        }
    }

    private fun nextTurn() {
        if (gameOver) return
        turn = (turn + 1) % playerCount
        pendingRoll = false
        updateStatus()

        if (vsComputer && turn == 1) startComputerTurn()
    }

    private fun updateStatus() {
        if (gameOver) return
        status.text = if (vsComputer && turn == 1) {
            "🤖 SHAKUNI AI TURN"
        } else {
            "${names[turn]} PLAYER TURN"
        }
    }

    private fun startComputerTurn() {
        if (!vsComputer || turn != 1 || gameOver || computerThinking) return

        computerThinking = true
        status.text = "🤖 SHAKUNI IS THINKING..."

        handler.postDelayed({
            if (gameOver || turn != 1) {
                computerThinking = false
                return@postDelayed
            }

            dice = Random.nextInt(1, 7)
            pendingRoll = true
            diceLabel.text = "🎲  $dice"

            val legal = legalTokens(1, dice)

            if (legal.isEmpty()) {
                pendingRoll = false
                computerThinking = false

                if (dice != 6) {
                    nextTurn()
                } else {
                    updateStatus()
                    startComputerTurn()
                }
                return@postDelayed
            }

            val chosen = legal.maxByOrNull { token ->
                val step = tokens[1][token]
                var score: Double = if (step == -1) 20.0 else step.toDouble()

                if (step >= 0 && step + dice == 56) score += 1000.0

                val nextStep = if (step == -1) 0 else step + dice

                if (nextStep in 0..50) {
                    val landing = (starts[1] + nextStep) % 52
                    if (landing !in safe) {
                        for (t in 0..3) {
                            val enemy = tokens[0][t]
                            if (enemy in 0..50 &&
                                (starts[0] + enemy) % 52 == landing
                            ) {
                                score += 500.0
                            }
                        }
                    }
                }
                score
            } ?: legal.first()

            computerThinking = false
            moveToken(chosen)
        }, 1100)
    }

    private fun tokenPosition(player: Int, token: Int): Pair<Float, Float> {
        val step = tokens[player][token]

        if (step == -1) return yards[player][token]

        if (step == 56) return 7f to 7f

        if (step in 51..55) {
            val p = lanes[player][step - 51]
            return p.first.toFloat() to p.second.toFloat()
        }

        val index = (starts[player] + step) % 52
        val p = track[index]
        return p.first.toFloat() to p.second.toFloat()
    }

    inner class BoardView : View(this@MainActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var boardLeft = 0f
        private var boardTop = 0f
        private var cell = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val side = minOf(width, height).toFloat()
            cell = side / 15f
            boardLeft = (width - side) / 2f
            boardTop = (height - side) / 2f

            canvas.drawColor(dark)

            p.color = Color.WHITE
            canvas.drawRoundRect(
                boardLeft, boardTop,
                boardLeft + side, boardTop + side,
                12f, 12f, p
            )

            drawBase(canvas, 0, 0, colors[0])
            drawBase(canvas, 0, 10, colors[1])
            drawBase(canvas, 10, 10, colors[2])
            drawBase(canvas, 10, 0, colors[3])

            for (i in track.indices) {
                val (r, c) = track[i]
                p.color = when (i) {
                    in 0..12 -> Color.rgb(245, 220, 220)
                    in 13..25 -> Color.rgb(220, 245, 225)
                    in 26..38 -> Color.rgb(220, 230, 250)
                    else -> Color.rgb(250, 240, 205)
                }

                if (i in safe) p.color = Color.rgb(245, 215, 125)

                canvas.drawRect(
                    boardLeft + c * cell,
                    boardTop + r * cell,
                    boardLeft + (c + 1) * cell,
                    boardTop + (r + 1) * cell,
                    p
                )

                p.color = Color.LTGRAY
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1f
                canvas.drawRect(
                    boardLeft + c * cell,
                    boardTop + r * cell,
                    boardLeft + (c + 1) * cell,
                    boardTop + (r + 1) * cell,
                    p
                )
                p.style = Paint.Style.FILL
            }

            for (player in 0 until 4) {
                for ((r, c) in lanes[player]) {
                    p.color = colors[player]
                    canvas.drawRect(
                        boardLeft + c * cell,
                        boardTop + r * cell,
                        boardLeft + (c + 1) * cell,
                        boardTop + (r + 1) * cell,
                        p
                    )
                }
            }

            p.color = gold
            canvas.drawRect(
                boardLeft + 6 * cell,
                boardTop + 6 * cell,
                boardLeft + 9 * cell,
                boardTop + 9 * cell,
                p
            )

            p.color = Color.BLACK
            p.textSize = cell * 0.65f
            p.textAlign = Paint.Align.CENTER
            canvas.drawText(
                "♛",
                boardLeft + 7.5f * cell,
                boardTop + 8f * cell,
                p
            )

            drawTokens(canvas)
        }

        private fun drawBase(
            canvas: Canvas,
            row: Int,
            col: Int,
            color: Int
        ) {
            p.color = color
            canvas.drawRect(
                boardLeft + col * cell,
                boardTop + row * cell,
                boardLeft + (col + 4) * cell,
                boardTop + (row + 4) * cell,
                p
            )

            p.color = Color.WHITE
            canvas.drawRoundRect(
                boardLeft + (col + 0.5f) * cell,
                boardTop + (row + 0.5f) * cell,
                boardLeft + (col + 3.5f) * cell,
                boardTop + (row + 3.5f) * cell,
                12f, 12f, p
            )
        }

        private fun drawTokens(canvas: Canvas) {
            val offsets = arrayOf(
                0f to 0f, 0.18f to 0f,
                0f to 0.18f, 0.18f to 0.18f
            )

            for (player in 0 until playerCount) {
                for (t in 0..3) {
                    val (r, c) = tokenPosition(player, t)
                    val (dr, dc) = offsets[t]

                    val x = boardLeft + (c + 0.5f + dc) * cell
                    val y = boardTop + (r + 0.5f + dr) * cell

                    p.color = colors[player]
                    canvas.drawCircle(x, y, cell * 0.31f, p)

                    p.color = Color.WHITE
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 2f
                    canvas.drawCircle(x, y, cell * 0.31f, p)
                    p.style = Paint.Style.FILL

                    p.textAlign = Paint.Align.CENTER
                    p.textSize = cell * 0.32f
                    canvas.drawText(
                        "♟", x, y + cell * 0.12f, p
                    )
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action != MotionEvent.ACTION_DOWN) return true
            if (!pendingRoll || gameOver || (vsComputer && turn == 1)) return true

            var best = -1
            var bestDistance = Float.MAX_VALUE

            for (t in 0..3) {
                if (t !in legalTokens(turn, dice)) continue

                val (r, c) = tokenPosition(turn, t)
                val x = boardLeft + (c + 0.5f) * cell
                val y = boardTop + (r + 0.5f) * cell
                val distance = hypot(event.x - x, event.y - y)

                if (distance < bestDistance) {
                    bestDistance = distance
                    best = t
                }
            }

            if (best >= 0 && bestDistance < cell * 0.8f) {
                moveToken(best)
            } else {
                status.text = "TAP ONE OF YOUR HIGHLIGHTED TOKENS"
            }

            return true
        }
    }
}
