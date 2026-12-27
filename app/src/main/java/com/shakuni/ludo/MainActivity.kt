package com.shakuni.ludo

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import kotlin.random.Random

class MainActivity : Activity() {

    private val gold = Color.rgb(220, 175, 75)
    private val dark = Color.rgb(12, 12, 18)
    private lateinit var root: LinearLayout
    private var dice = 1
    private var turn = 0
    private var moves = IntArray(4) { -1 }
    private var players = 4
    private var computer = false
    private var soundOn = true
    private var shakuniEnabled = false
    private var chosenDice = 6
    private lateinit var shakuniToggle: TextView
    private lateinit var shakuniNumber: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        showSplash()
    }

    private fun background(): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(25, 22, 30), dark)
        ).apply { cornerRadius = 24f }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int = Color.WHITE
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            typeface = Typeface.create("serif", Typeface.BOLD)
            setPadding(12, 12, 12, 12)
        }
    }

    private fun button(value: String, action: () -> Unit): TextView {
        return text(value, 18f, gold).apply {
            background = GradientDrawable().apply {
                setColor(Color.rgb(35, 31, 40))
                setStroke(2, gold)
                cornerRadius = 18f
            }
            setPadding(20, 17, 20, 17)
            setOnClickListener { action() }
        }
    }

    private fun showSplash() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(dark)
        }

        val crown = text("♛", 75f, gold)
        val title = text("SHAKUNI LUDO", 32f, gold)
        val subtitle = text("THE ROYAL EDITION", 14f)

        root.addView(crown)
        root.addView(title)
        root.addView(subtitle)
        setContentView(root)

        root.alpha = 0f
        root.animate().alpha(1f).setDuration(1200).start()

        Handler(Looper.getMainLooper()).postDelayed({
            showHome()
        }, 2200)
    }

    private fun showHome() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            background = background()
        }

        root.addView(text("♛", 65f, gold))
        root.addView(text("SHAKUNI LUDO", 30f, gold))
        root.addView(text("ROYAL BOARD GAME", 14f))

        val space = View(this)
        root.addView(space, LinearLayout.LayoutParams(1, 25))

        root.addView(button("♟  PLAY GAME") {
            players = 4
            computer = false
            showGame()
        })

        root.addView(button("🤖  PLAY VS COMPUTER") {
            players = 2
            computer = true
            showGame()
        }, marginParams())

        root.addView(button("♛  OFFLINE MULTIPLAYER") {
            showPlayerSelection()
        }, marginParams())

        root.addView(button("⚙  SETTINGS") {
            showSettings()
        }, marginParams())

        root.addView(button("HOW TO PLAY") {
            showInstructions()
        }, marginParams())

        root.addView(text("© SHAKUNI LUDO", 12f, gold))
        setContentView(root)
        root.alpha = 0f
        root.animate().alpha(1f).setDuration(700).start()
    }

    private fun marginParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 12, 0, 0)
        }
    }

    private fun showPlayerSelection() {
        root = newScreen("OFFLINE MULTIPLAYER")

        for (count in 2..4) {
            root.addView(button("$count PLAYERS") {
                players = count
                computer = false
                showGame()
            }, marginParams())
        }

        root.addView(button("BACK") { showHome() }, marginParams())
        setContentView(root)
    }

    private fun showSettings() {
        root = newScreen("SETTINGS")

        root.addView(button("SOUND: ${if (soundOn) "ON" else "OFF"}") {
            soundOn = !soundOn
            showSettings()
        }, marginParams())

        root.addView(button("BACK TO HOME") {
            showHome()
        }, marginParams())

        setContentView(root)
    }

    private fun showInstructions() {
        root = newScreen("HOW TO PLAY")

        root.addView(text(
            "1. Roll the dice.\n\n" +
            "2. Roll a SIX to start a token.\n\n" +
            "3. Move your token using MOVE TOKEN.\n\n" +
            "4. Reach the finish to win.\n\n" +
            "This version contains basic gameplay. " +
            "Full Ludo rules are being developed.",
            17f
        ))

        root.addView(button("BACK") { showHome() }, marginParams())
        setContentView(root)
    }

    private fun newScreen(title: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(22, 30, 22, 22)
            background = background()
            addView(text(title, 28f, gold))
        }
    }

    private lateinit var board: BoardView
    private lateinit var diceText: TextView
    private lateinit var statusText: TextView

    private fun showGame() {
        dice = 1
        turn = 0
        moves = IntArray(4) { -1 }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 12)
            setBackgroundColor(dark)
        }

        root.addView(text("♛ SHAKUNI LUDO ♛", 25f, gold))
        root.addView(text("$players PLAYERS", 13f))

        statusText = text("PLAYER 1 TURN", 16f, gold)
        root.addView(statusText)

        board = BoardView()
        root.addView(
            board,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        diceText = text("🎲  $dice", 34f, gold)
        root.addView(diceText)

        shakuniToggle = button("♛ SHAKUNI PLAN: OFF") {
            shakuniEnabled = !shakuniEnabled
            shakuniToggle.text =
                "♛ SHAKUNI PLAN: ${if (shakuniEnabled) "ON" else "OFF"}"
        }
        root.addView(shakuniToggle, marginParams())

        shakuniNumber = button("MY DICE NUMBER: 6") {
            chosenDice = chosenDice % 6 + 1
            shakuniNumber.text = "MY DICE NUMBER: $chosenDice"
        }
        root.addView(shakuniNumber, marginParams())

        root.addView(button("ROLL DICE") {
            rollDice()
        }, marginParams())

        root.addView(button("MOVE TOKEN") {
            moveToken()
        }, marginParams())

        root.addView(button("🏠 HOME") {
            showHome()
        }, marginParams())

        setContentView(root)
    }

    private fun rollDice() {
        dice = if (shakuniEnabled && turn == 0) chosenDice else Random.nextInt(1, 7)
        diceText.text = "🎲  $dice"

        statusText.text =
            if (moves[turn] == -1 && dice != 6) {
                "PLAYER ${turn + 1} NEEDS A SIX"
            } else {
                "PLAYER ${turn + 1} ROLLED $dice"
            }
    }

    private fun moveToken() {
        if (moves[turn] == -1) {
            if (dice != 6) {
                statusText.text = "ROLL A SIX TO START!"
                return
            }
            moves[turn] = 0
        } else {
            moves[turn] = (moves[turn] + dice).coerceAtMost(51)
        }

        board.invalidate()

        if (moves[turn] >= 51) {
            statusText.text = "PLAYER ${turn + 1} WINS!"
            Toast.makeText(this, "PLAYER ${turn + 1} WINS!", Toast.LENGTH_LONG).show()
            return
        }

        if (dice != 6) {
            turn = (turn + 1) % players
        }

        statusText.text =
            if (computer && turn == 1) "🤖 SHAKUNI AI TURN"
            else "PLAYER ${turn + 1} TURN"

        if (computer && turn == 1) {
            runComputerTurn()
        }
    }

    private fun runComputerTurn() {
        if (!computer || turn != 1) return

        statusText.text = "🤖 SHAKUNI AI THINKING..."

        Handler(Looper.getMainLooper()).postDelayed({
            if (!computer || turn != 1) return@postDelayed

            dice = Random.nextInt(1, 7)
            diceText.text = "🎲 $dice"

            if (moves[1] == -1) {
                if (dice == 6) {
                    moves[1] = 0
                } else {
                    turn = 0
                }
            } else {
                val remaining = 51 - moves[1]

                if (dice <= remaining) {
                    moves[1] += dice
                }

                if (moves[1] >= 51) {
                    board.invalidate()
                    statusText.text = "👑 SHAKUNI AI WINS!"
                    Toast.makeText(
                        this,
                        "SHAKUNI AI WINS!",
                        Toast.LENGTH_LONG
                    ).show()
                    return@postDelayed
                }

                if (dice != 6) turn = 0
            }

            board.invalidate()

            statusText.text =
                if (turn == 0) "PLAYER 1 TURN" else "🤖 SHAKUNI AI TURN"

            if (turn == 1) runComputerTurn()
        }, 1000)
    }

    inner class BoardView : View(this@MainActivity) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private val colors = intArrayOf(
            Color.rgb(220, 65, 65),
            Color.rgb(60, 180, 100),
            Color.rgb(70, 130, 230),
            Color.rgb(245, 195, 55)
        )

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val side = minOf(width, height).toFloat()
            val cell = side / 15f
            val left = (width - side) / 2f
            val top = (height - side) / 2f

            canvas.drawRoundRect(
                RectF(left, top, left + side, top + side),
                16f, 16f,
                Paint().apply { color = Color.WHITE }
            )

            drawHome(canvas, left, top, cell, 0, 0, colors[0])
            drawHome(canvas, left, top, cell, 9, 0, colors[1])
            drawHome(canvas, left, top, cell, 0, 9, colors[2])
            drawHome(canvas, left, top, cell, 9, 9, colors[3])

            paint.color = Color.LTGRAY
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f

            for (i in 0..15) {
                canvas.drawLine(
                    left + i * cell, top,
                    left + i * cell, top + side, paint
                )
                canvas.drawLine(
                    left, top + i * cell,
                    left + side, top + i * cell, paint
                )
            }

            paint.style = Paint.Style.FILL
            drawTokens(canvas, left, top, cell)
        }

        private fun drawHome(
            canvas: Canvas,
            left: Float,
            top: Float,
            cell: Float,
            x: Int,
            y: Int,
            color: Int
        ) {
            paint.color = color
            canvas.drawRect(
                left + x * cell,
                top + y * cell,
                left + (x + 6) * cell,
                top + (y + 6) * cell,
                paint
            )

            paint.color = Color.WHITE
            canvas.drawRoundRect(
                RectF(
                    left + (x + 1) * cell,
                    top + (y + 1) * cell,
                    left + (x + 5) * cell,
                    top + (y + 5) * cell
                ),
                12f, 12f, paint
            )
        }

        private fun drawTokens(
            canvas: Canvas,
            left: Float,
            top: Float,
            cell: Float
        ) {
            val positions = arrayOf(
                floatArrayOf(6f, 1f),
                floatArrayOf(13f, 6f),
                floatArrayOf(8f, 13f),
                floatArrayOf(1f, 8f)
            )

            for (p in 0 until players) {
                val x: Float
                val y: Float

                if (moves[p] < 0) {
                    x = positions[p][0]
                    y = positions[p][1]
                } else {
                    val step = moves[p].toFloat()
                    x = (6f + (step % 7f))
                    y = (6f + ((step * 3f) % 7f))
                }

                paint.color = colors[p]
                canvas.drawCircle(
                    left + (x + 0.5f) * cell,
                    top + (y + 0.5f) * cell,
                    cell * 0.34f,
                    paint
                )

                paint.color = Color.WHITE
                paint.textSize = cell * 0.4f
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText(
                    "♟",
                    left + (x + 0.5f) * cell,
                    top + (y + 0.65f) * cell,
                    paint
                )
            }
        }
    }
}
