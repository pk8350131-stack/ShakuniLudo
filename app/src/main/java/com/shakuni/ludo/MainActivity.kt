package com.shakuni.ludo

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.*
import android.widget.*
import kotlin.random.Random
import kotlin.math.hypot

class MainActivity : Activity() {

    private val gold = Color.rgb(230, 190, 95)
    private val dark = Color.rgb(13, 11, 19)
    private val panel = Color.rgb(31, 26, 39)

    private val colors = intArrayOf(
        Color.rgb(220, 55, 65),
        Color.rgb(45, 170, 95),
        Color.rgb(65, 115, 225),
        Color.rgb(235, 185, 45)
    )

    private val names = arrayOf("RED", "GREEN", "BLUE", "YELLOW")
    private val starts = intArrayOf(1, 14, 27, 40)
    private val safe = setOf(1, 9, 14, 22, 27, 35, 40, 48)

    private val track = buildList<Pair<Int, Int>> {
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

    private lateinit var status: TextView
    private lateinit var diceLabel: TextView
    private lateinit var board: BoardView
    private lateinit var shakuniButton: TextView
    private var playerDiceButtons = arrayOfNulls<TextView>(4)

    private val handler = Handler(Looper.getMainLooper())
    private val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 55)

    private var playerCount = 2
    private var vsComputer = true
    private var turn = 0
    private var dice = 0
    private var pendingRoll = false
    private var gameOver = false
    private var computerThinking = false

    private var shakuniEnabled = false
    private var chosenDice = 6

    // -1 yard, 0..50 track, 51..55 home lane, 56 finished
    private var tokens = Array(4) { IntArray(4) { -1 } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        window.decorView.systemUiVisibility = 0
        showHome()
    }

    private fun text(
        value: String,
        size: Float,
        color: Int = Color.WHITE
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        typeface = Typeface.create("serif", Typeface.BOLD)
        setPadding(8, 9, 8, 9)
    }

    private fun button(value: String, action: () -> Unit) =
        text(value, 16f, gold).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.rgb(48, 37, 45),
                    Color.rgb(25, 21, 32)
                )
            ).apply {
                cornerRadius = 20f
                setStroke(2, gold)
            }
            setOnClickListener {
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
                action()
            }
        }

    private fun params() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply {
        setMargins(0, 5, 0, 5)
    }

    private fun screen() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(12, 8, 12, 8)
        setBackgroundColor(dark)
    }

    private fun showHome() {
        val layout = screen()

        layout.addView(text("♛", 65f, gold))
        layout.addView(text("PRAVEEN TECH", 31f, gold))
        layout.addView(text("ROYAL LUDO EDITION", 14f))
        layout.addView(text("━━━━━━━━━━━━━━━━", 14f, gold))

        layout.addView(button("🤖  PLAY VS SHAKUNI AI") {
            playerCount = 2
            vsComputer = true
            startGame()
        }, params())

        layout.addView(button("♟  TWO PLAYERS") {
            playerCount = 2
            vsComputer = false
            startGame()
        }, params())

        layout.addView(button("♟  THREE PLAYERS") {
            playerCount = 3
            vsComputer = false
            startGame()
        }, params())

        layout.addView(button("♟  FOUR PLAYERS") {
            playerCount = 4
            vsComputer = false
            startGame()
        }, params())

        layout.addView(text("♛ STRATEGY • ROYAL • VICTORY ♛", 12f, gold))
        setContentView(layout)
    }

    private fun startGame() {
        handler.removeCallbacksAndMessages(null)

        tokens = Array(4) { IntArray(4) { -1 } }
        turn = 0
        dice = 0
        pendingRoll = false
        gameOver = false
        computerThinking = false

        val layout = screen()

        layout.addView(text("♛ PRAVEEN TECH ♛", 23f, gold))

        status = text("RED PLAYER TURN", 14f, gold)
        layout.addView(status)

        board = BoardView()
        layout.addView(
            board,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        diceLabel = text("🎲  -", 29f, gold)
        layout.addView(diceLabel)

        shakuniButton = button("♛ SHAKUNI MODE: OFF") {
            shakuniEnabled = !shakuniEnabled
            updateShakuniControls()
            board.invalidate()
        }
        layout.addView(shakuniButton, params())

        val diceRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        for (number in 1..6) {
            val item = text("$number", 17f, gold)
            item.background = diceBackground(number == chosenDice)
            item.setOnClickListener {
                chosenDice = number
                updateShakuniControls()
            }
            diceRow.addView(
                item,
                LinearLayout.LayoutParams(0, 48, 1f).apply {
                    setMargins(3, 2, 3, 2)
                }
            )
        }

        layout.addView(diceRow)
        layout.addView(
            text("SELECT YOUR DICE NUMBER • PLAYER RED", 10f, gold)
        )

        playerDiceButtons = arrayOfNulls(4)

        for (rowStart in 0 until playerCount step 2) {
            val diceRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            for (player in rowStart until minOf(rowStart + 2, playerCount)) {
                val control = button("🎲 ${names[player]} DICE") {
                    if (turn == player && !(vsComputer && player == 1)) {
                        rollDice()
                    }
                }

                control.setTextColor(colors[player])
                control.background = GradientDrawable().apply {
                    cornerRadius = 16f
                    setColor(panel)
                    setStroke(3, this@MainActivity.colors[player])
                }

                playerDiceButtons[player] = control

                diceRow.addView(
                    control,
                    LinearLayout.LayoutParams(0, 54, 1f).apply {
                        setMargins(4, 3, 4, 3)
                    }
                )
            }

            layout.addView(diceRow, params())
        }

        layout.addView(button("⌂  HOME") {
            handler.removeCallbacksAndMessages(null)
            computerThinking = false
            showHome()
        }, params())

        setContentView(layout)
        updateShakuniControls()
        updateStatus()
    }

    private fun diceBackground(selected: Boolean) =
        GradientDrawable().apply {
            cornerRadius = 12f
            setColor(if (selected) Color.rgb(91, 65, 27) else panel)
            setStroke(if (selected) 3 else 1, gold)
        }

    private fun updateShakuniControls() {
        shakuniButton.text =
            if (shakuniEnabled) "♛ SHAKUNI MODE: ON"
            else "♛ SHAKUNI MODE: OFF"

        shakuniButton.background = GradientDrawable().apply {
            cornerRadius = 20f
            setColor(if (shakuniEnabled) Color.rgb(75, 48, 19) else panel)
            setStroke(2, gold)
        }

        // Refresh dice selector row.
        val layout = shakuniButton.parent as LinearLayout
        val rowIndex = layout.indexOfChild(shakuniButton) + 1
        val row = layout.getChildAt(rowIndex) as? LinearLayout
        if (row != null) {
            for (i in 0..5) {
                val item = row.getChildAt(i) as TextView
                item.background = diceBackground(i + 1 == chosenDice)
            }
        }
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

        // Shakuni custom dice applies ONLY to player RED.
        dice = if (turn == 0 && shakuniEnabled) {
            chosenDice
        } else {
            Random.nextInt(1, 7)
        }

        pendingRoll = true
        for (control in playerDiceButtons) {
            control?.isEnabled = false
            control?.alpha = 0.45f
        }
        diceLabel.text = "🎲  $dice"
        diceLabel.animate()
            .rotationBy(360f)
            .setDuration(350)
            .start()

        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 160)

        val legal = legalTokens(turn, dice)

        if (legal.isEmpty()) {
            status.text = "${names[turn]} HAS NO LEGAL MOVE"
            pendingRoll = false

            handler.postDelayed({
                if (!gameOver) {
                    if (dice != 6) nextTurn()
                    else updateStatus()
                }
            }, 800)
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

        val newStep = tokens[player][index]
        var captured = false

        if (newStep in 0..50) {
            val landing = (starts[player] + newStep) % 52

            if (landing !in safe) {
                for (opponent in 0 until playerCount) {
                    if (opponent == player) continue

                    for (t in 0..3) {
                        val enemyStep = tokens[opponent][t]

                        if (enemyStep in 0..50) {
                            val enemyPosition =
                                (starts[opponent] + enemyStep) % 52

                            if (enemyPosition == landing) {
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
            status.text = "♛ ${names[player]} WINS! ♛"
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 500)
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

        if (vsComputer && turn == 1) {
            startComputerTurn()
        }
    }

    private fun updateStatus() {
        if (gameOver) return

        status.text = if (vsComputer && turn == 1) {
            "🤖 SHAKUNI AI TURN"
        } else {
            "♛ ${names[turn]} PLAYER TURN ♛"
        }

        for (player in 0 until playerCount) {
            val control = playerDiceButtons[player] ?: continue
            val active = player == turn &&
                !gameOver && !pendingRoll && !computerThinking &&
                !(vsComputer && player == 1)

            control.isEnabled = active
            control.alpha = if (active) 1f else 0.45f

            control.text = if (vsComputer && player == 1) {
                "🤖 SHAKUNI AI"
            } else {
                "🎲 ${names[player]} DICE"
            }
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

            // AI and opponents always use random dice.
            dice = Random.nextInt(1, 7)
            pendingRoll = true
            diceLabel.text = "🎲  $dice"

            diceLabel.animate()
                .rotationBy(360f)
                .setDuration(350)
                .start()

            val legal = legalTokens(1, dice)

            if (legal.isEmpty()) {
                pendingRoll = false
                computerThinking = false

                if (dice != 6) {
                    nextTurn()
                } else {
                    handler.postDelayed({
                        startComputerTurn()
                    }, 600)
                }
                return@postDelayed
            }

            val chosen = legal.maxByOrNull { token ->
                val step = tokens[1][token]
                var score: Double =
                    if (step == -1) 20.0 else step.toDouble()

                if (step >= 0 && step + dice == 56) {
                    score += 1000.0
                }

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
        }, 1000)
    }

    private fun tokenPosition(
        player: Int,
        token: Int
    ): Pair<Float, Float> {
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
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var left = 0f
        private var top = 0f
        private var cell = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val side = minOf(width, height).toFloat()
            if (side <= 0f) return

            cell = side / 15f
            left = (width - side) / 2f
            top = (height - side) / 2f

            canvas.drawColor(dark)

            paint.color = gold
            canvas.drawRoundRect(
                left - 2, top - 2,
                left + side + 2, top + side + 2,
                12f, 12f, paint
            )

            paint.color = Color.rgb(35, 29, 40)
            canvas.drawRoundRect(
                left, top, left + side, top + side,
                10f, 10f, paint
            )

            drawBase(canvas, 0, 0, colors[0])
            drawBase(canvas, 0, 10, colors[1])
            drawBase(canvas, 10, 10, colors[2])
            drawBase(canvas, 10, 0, colors[3])

            for (i in track.indices) {
                val (r, c) = track[i]

                val tileColor = when {
                    i in safe -> Color.rgb(226, 177, 76)
                    i in 0..12 -> Color.rgb(125, 43, 55)
                    i in 13..25 -> Color.rgb(32, 112, 72)
                    i in 26..38 -> Color.rgb(43, 72, 145)
                    else -> Color.rgb(157, 111, 34)
                }

                paint.shader = LinearGradient(
                    left + c * cell,
                    top + r * cell,
                    left + (c + 1) * cell,
                    top + (r + 1) * cell,
                    intArrayOf(
                        Color.rgb(250, 226, 170),
                        tileColor,
                        Color.rgb(35, 27, 35)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )

                canvas.drawRoundRect(
                    left + c * cell + 1,
                    top + r * cell + 1,
                    left + (c + 1) * cell - 1,
                    top + (r + 1) * cell - 1,
                    cell * 0.10f,
                    cell * 0.10f,
                    paint
                )
                paint.shader = null

                paint.color = Color.rgb(95, 85, 85)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1f

                canvas.drawRect(
                    left + c * cell,
                    top + r * cell,
                    left + (c + 1) * cell,
                    top + (r + 1) * cell,
                    paint
                )

                paint.style = Paint.Style.FILL

                if (i in safe) {
                    paint.color = Color.rgb(120, 80, 20)
                    paint.textSize = cell * 0.45f
                    paint.textAlign = Paint.Align.CENTER
                    canvas.drawText(
                        "★",
                        left + (c + 0.5f) * cell,
                        top + (r + 0.68f) * cell,
                        paint
                    )
                }
            }

            for (player in 0..3) {
                for ((r, c) in lanes[player]) {
                    paint.color = colors[player]
                    canvas.drawRect(
                        left + c * cell,
                        top + r * cell,
                        left + (c + 1) * cell,
                        top + (r + 1) * cell,
                        paint
                    )
                }
            }

            drawCenter(canvas)
            drawTokens(canvas)
        }

        private fun drawBase(
            canvas: Canvas,
            row: Int,
            col: Int,
            color: Int
        ) {
            paint.shader = LinearGradient(
                left + col * cell,
                top + row * cell,
                left + (col + 4) * cell,
                top + (row + 4) * cell,
                intArrayOf(
                    Color.WHITE,
                    color,
                    Color.rgb(35, 25, 35)
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(
                left + col * cell,
                top + row * cell,
                left + (col + 4) * cell,
                top + (row + 4) * cell,
                14f, 14f, paint
            )
            paint.shader = null

            paint.color = Color.rgb(247, 240, 220)
            canvas.drawRoundRect(
                left + (col + 0.45f) * cell,
                top + (row + 0.45f) * cell,
                left + (col + 3.55f) * cell,
                top + (row + 3.55f) * cell,
                9f, 9f, paint
            )

            paint.color = color
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            canvas.drawRoundRect(
                left + (col + 0.45f) * cell,
                top + (row + 0.45f) * cell,
                left + (col + 3.55f) * cell,
                top + (row + 3.55f) * cell,
                9f, 9f, paint
            )
            paint.style = Paint.Style.FILL
        }

        private fun drawCenter(canvas: Canvas) {
            val cx = left + 7.5f * cell
            val cy = top + 7.5f * cell

            paint.color = Color.argb(100, 0, 0, 0)
            canvas.drawCircle(cx, cy + cell * 0.12f, cell * 1.5f, paint)

            paint.shader = LinearGradient(
                cx - cell,
                cy - cell,
                cx + cell,
                cy + cell,
                intArrayOf(
                    Color.rgb(255, 231, 160),
                    gold,
                    Color.rgb(125, 77, 25)
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, cell * 1.45f, paint)
            paint.shader = null

            paint.color = Color.rgb(30, 23, 32)
            canvas.drawCircle(cx, cy, cell * 1.25f, paint)

            paint.color = gold
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = cell * 1.1f
            paint.typeface = Typeface.create("serif", Typeface.BOLD)

            canvas.drawText("♛", cx, cy + cell * 0.35f, paint)
        }

        private fun drawTokens(canvas: Canvas) {
            val offsets = arrayOf(
                0f to 0f,
                0.18f to 0f,
                0f to 0.18f,
                0.18f to 0.18f
            )

            for (player in 0 until playerCount) {
                for (t in 0..3) {
                    val (r, c) = tokenPosition(player, t)
                    val (dr, dc) = offsets[t]

                    val x = left + (c + 0.5f + dc) * cell
                    val y = top + (r + 0.5f + dr) * cell
                    val radius = cell * 0.29f

                    val isLegal = pendingRoll &&
                        turn == player &&
                        t in legalTokens(player, dice)

                    if (isLegal) {
                        paint.color = gold
                        canvas.drawCircle(x, y, radius * 1.35f, paint)
                    }

                    // Premium token shadow
                    paint.color = Color.argb(100, 0, 0, 0)
                    canvas.drawCircle(
                        x + cell * 0.07f,
                        y + cell * 0.09f,
                        radius * 1.12f,
                        paint
                    )

                    paint.shader = RadialGradient(
                        x - radius * 0.3f,
                        y - radius * 0.35f,
                        radius * 1.5f,
                        intArrayOf(
                            Color.WHITE,
                            colors[player],
                            Color.rgb(35, 25, 25)
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(x, y, radius, paint)
                    paint.shader = null

                    paint.color = Color.WHITE
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 2f
                    canvas.drawCircle(x, y, radius, paint)
                    paint.style = Paint.Style.FILL

                    paint.color = Color.WHITE
                    paint.textAlign = Paint.Align.CENTER
                    paint.textSize = cell * 0.32f
                    paint.typeface = Typeface.DEFAULT_BOLD

                    canvas.drawText(
                        "♟",
                        x,
                        y + cell * 0.12f,
                        paint
                    )
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action != MotionEvent.ACTION_DOWN) return true
            if (!pendingRoll || gameOver) return true
            if (vsComputer && turn == 1) return true

            var best = -1
            var bestDistance = Float.MAX_VALUE

            for (t in legalTokens(turn, dice)) {
                val (r, c) = tokenPosition(turn, t)

                val x = left + (c + 0.5f) * cell
                val y = top + (r + 0.5f) * cell

                val distance = hypot(event.x - x, event.y - y)

                if (distance < bestDistance) {
                    bestDistance = distance
                    best = t
                }
            }

            if (best >= 0 && bestDistance < cell * 0.9f) {
                moveToken(best)
            } else {
                status.text = "TAP YOUR HIGHLIGHTED TOKEN"
            }

            return true
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        tone.release()
        super.onDestroy()
    }
}
