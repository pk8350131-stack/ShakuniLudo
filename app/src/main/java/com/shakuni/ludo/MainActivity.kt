package com.shakuni.ludo

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.Gravity
import android.view.View
import android.widget.*
import kotlin.random.Random

class MainActivity : Activity() {

    private val colors = intArrayOf(
        Color.RED, Color.GREEN, Color.YELLOW, Color.BLUE
    )

    private val names = arrayOf("RED", "GREEN", "YELLOW", "BLUE")
    private val positions = Array(4) { IntArray(4) { -1 } }

    private var player = 0
    private var dice = 1
    private var rolled = false

    private lateinit var diceText: TextView
    private lateinit var status: TextView
    private lateinit var board: LudoBoard

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(12, 16, 12, 16)
        layout.setBackgroundColor(Color.rgb(25, 20, 45))

        val title = TextView(this)
        title.text = "SHAKUNI LUDO"
        title.textSize = 30f
        title.setTextColor(Color.WHITE)
        title.gravity = Gravity.CENTER

        status = TextView(this)
        status.textSize = 18f
        status.gravity = Gravity.CENTER
        status.setTextColor(Color.WHITE)

        diceText = TextView(this)
        diceText.text = "🎲 1"
        diceText.textSize = 42f
        diceText.gravity = Gravity.CENTER
        diceText.setTextColor(Color.WHITE)

        board = LudoBoard()
        board.setOnClickListener {
            moveToken()
        }

        val rollButton = Button(this)
        rollButton.text = "ROLL DICE"
        rollButton.setOnClickListener {
            if (!rolled) {
                dice = Random.nextInt(1, 7)
                diceText.text = "🎲 $dice"
                rolled = true
                status.text = "${names[player]}: Tap board to move"
            }
        }

        val moveButton = Button(this)
        moveButton.text = "MOVE TOKEN"
        moveButton.setOnClickListener {
            moveToken()
        }

        layout.addView(title)
        layout.addView(status)

        layout.addView(
            board,
            LinearLayout.LayoutParams(
                -1, 0, 1f
            )
        )

        layout.addView(diceText)
        layout.addView(rollButton)
        layout.addView(moveButton)

        setContentView(layout)
        updateStatus()
    }

    private fun moveToken() {
        if (!rolled) {
            status.text = "First roll the dice!"
            return
        }

        val tokens = positions[player]
        var index = tokens.indexOfFirst { it == -1 }

        if (index != -1) {
            if (dice == 6) {
                tokens[index] = 0
            } else {
                status.text = "Need 6 to start a token!"
                nextTurn()
                return
            }
        } else {
            index = 0
            tokens[index] += dice

            if (tokens[index] >= 52) {
                tokens[index] = 52
            }
        }

        board.invalidate()

        if (tokens.all { it == 52 }) {
            status.text = "${names[player]} WINS!"
            rolled = false
            return
        }

        nextTurn()
    }

    private fun nextTurn() {
        rolled = false
        if (dice != 6) {
            player = (player + 1) % 4
        }
        updateStatus()
    }

    private fun updateStatus() {
        status.text = "${names[player]} PLAYER TURN"
    }

    inner class LudoBoard : View(this@MainActivity) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private val track = ArrayList<Pair<Int, Int>>().apply {
            for (x in 0..13) add(x to 0)
            for (y in 1..13) add(13 to y)
            for (x in 12 downTo 0) add(x to 13)
            for (y in 12 downTo 1) add(0 to y)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val cell = minOf(width, height) / 15f
            val left = (width - cell * 15) / 2f
            val top = (height - cell * 15) / 2f

            fun square(x: Int, y: Int, color: Int) {
                paint.color = color
                canvas.drawRect(
                    left + x * cell,
                    top + y * cell,
                    left + (x + 1) * cell,
                    top + (y + 1) * cell,
                    paint
                )
                paint.color = Color.BLACK
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1f
                canvas.drawRect(
                    left + x * cell,
                    top + y * cell,
                    left + (x + 1) * cell,
                    top + (y + 1) * cell,
                    paint
                )
                paint.style = Paint.Style.FILL
            }

            for (y in 0..14) {
                for (x in 0..14) {
                    square(x, y, Color.WHITE)
                }
            }

            val zones = listOf(
                Triple(0, 0, colors[0]),
                Triple(9, 0, colors[1]),
                Triple(0, 9, colors[2]),
                Triple(9, 9, colors[3])
            )

            for ((x, y, color) in zones) {
                for (dy in 0..5) {
                    for (dx in 0..5) {
                        square(x + dx, y + dy, color)
                    }
                }
            }

            for ((x, y) in track) {
                square(x, y, Color.LTGRAY)
            }

            square(6, 6, colors[0])
            square(7, 6, colors[1])
            square(6, 7, colors[2])
            square(7, 7, colors[3])

            for (p in 0..3) {
                for (t in 0..3) {
                    val pos = positions[p][t]
                    val point = if (pos < 0) {
                        val baseX = if (p == 0 || p == 2) 2 else 11
                        val baseY = if (p == 0 || p == 1) 2 else 11
                        val offsets = arrayOf(
                            0 to 0, 2 to 0, 0 to 2, 2 to 2
                        )
                        (baseX + offsets[t].first) to
                            (baseY + offsets[t].second)
                    } else {
                        track[(pos % 52 + p * 13) % 52]
                    }

                    paint.color = colors[p]
                    canvas.drawCircle(
                        left + (point.first + 0.5f) * cell,
                        top + (point.second + 0.5f) * cell,
                        cell * 0.32f,
                        paint
                    )
                    paint.color = Color.BLACK
                    paint.style = Paint.Style.STROKE
                    canvas.drawCircle(
                        left + (point.first + 0.5f) * cell,
                        top + (point.second + 0.5f) * cell,
                        cell * 0.32f,
                        paint
                    )
                    paint.style = Paint.Style.FILL
                }
            }
        }
    }
}
