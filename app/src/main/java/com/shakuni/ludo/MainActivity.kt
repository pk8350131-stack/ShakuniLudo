
cat > app/src/main/java/com/shakuni/ludo/MainActivity.kt
package com.shakuni.ludo

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.*
import android.widget.*
import kotlin.random.Random

class MainActivity : Activity() {

    private val gold = Color.rgb(225, 180, 75)
    private val bg = Color.rgb(15, 13, 25)
    private val colors = intArrayOf(
        Color.RED, Color.GREEN, Color.YELLOW, Color.BLUE
    )
    private val names = arrayOf("RED", "GREEN", "YELLOW", "BLUE")
    private val tokens = Array(4) { IntArray(4) { -1 } }

    private var player = 0
    private var dice = 1
    private var rolled = false

    private lateinit var board: Board
    private lateinit var diceView: TextView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER
        root.setPadding(16, 20, 16, 20)
        root.setBackgroundColor(bg)

        val title = TextView(this)
        title.text = "♛ SHAKUNI LUDO ♛"
        title.textSize = 29f
        title.setTextColor(gold)
        title.gravity = Gravity.CENTER
        title.setPadding(0, 15, 0, 15)

        val subtitle = TextView(this)
        subtitle.text = "ROYAL EDITION"
        subtitle.textSize = 13f
        subtitle.setTextColor(Color.WHITE)
        subtitle.gravity = Gravity.CENTER

        status = TextView(this)
        status.textSize = 18f
        status.setTextColor(gold)
        status.gravity = Gravity.CENTER
        status.setPadding(0, 20, 0, 10)

        board = Board()
        board.setOnClickListener { moveToken() }

        diceView = TextView(this)
        diceView.text = "🎲 1"
        diceView.textSize = 48f
        diceView.gravity = Gravity.CENTER
        diceView.setTextColor(gold)

        val roll = Button(this)
        roll.text = "ROLL DICE"
        roll.setTextColor(Color.BLACK)
        roll.setBackgroundColor(gold)
        roll.textSize = 18f

        roll.setOnClickListener {
            if (!rolled) {
                dice = Random.nextInt(1, 7)
                diceView.text = "🎲 $dice"
                rolled = true
                status.text = "${names[player]} - SELECT TOKEN"
            }
        }

        val hint = TextView(this)
        hint.text = "ROLL DICE  •  TAP BOARD TO MOVE"
        hint.textSize = 12f
        hint.setTextColor(Color.WHITE)
        hint.gravity = Gravity.CENTER

        root.addView(title)
        root.addView(subtitle)
        root.addView(status)

        root.addView(
            board,
            LinearLayout.LayoutParams(
                -1, 0, 1f
            )
        )

        root.addView(diceView)
        root.addView(roll)
        root.addView(hint)

        setContentView(root)
        updateStatus()
    }

    private fun moveToken() {
        if (!rolled) {
            status.text = "ROLL THE DICE FIRST"
            return
        }

        val available = tokens[player].indices.filter {
            tokens[player][it] < 0
        }

        val index = if (available.isNotEmpty()) {
            if (dice != 6) {
                status.text = "NEED 6 TO START"
                nextTurn()
                return
            }
            available.first()
        } else {
            tokens[player].indices.firstOrNull {
                tokens[player][it] < 52
            } ?: run {
                status.text = "ALL TOKENS FINISHED"
                nextTurn()
                return
            }
        }

        tokens[player][index] =
            if (tokens[player][index] < 0) 0
            else (tokens[player][index] + dice).coerceAtMost(52)

        board.invalidate()

        if (tokens[player].all { it == 52 }) {
            status.text = "♛ ${names[player]} WINS! ♛"
            rolled = false
            return
        }

        nextTurn()
    }

    private fun nextTurn() {
        rolled = false
        if (dice != 6) player = (player + 1) % 4
        updateStatus()
    }

    private fun updateStatus() {
        status.text = "${names[player]} PLAYER TURN"
    }

    inner class Board : View(this@MainActivity) {

        private val p = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val size = minOf(width, height) / 15f
            val ox = (width - size * 15) / 2
            val oy = (height - size * 15) / 2

            fun cell(x: Int, y: Int, color: Int) {
                p.color = color
                p.style = Paint.Style.FILL
                canvas.drawRect(
                    ox + x * size, oy + y * size,
                    ox + (x + 1) * size, oy + (y + 1) * size, p
                )
                p.color = gold
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1.5f
                canvas.drawRect(
                    ox + x * size, oy + y * size,
                    ox + (x + 1) * size, oy + (y + 1) * size, p
                )
                p.style = Paint.Style.FILL
            }

            for (y in 0..14) {
                for (x in 0..14) {
                    cell(x, y, Color.rgb(35, 31, 48))
                }
            }

            val zones = arrayOf(
                intArrayOf(0, 0), intArrayOf(9, 0),
                intArrayOf(0, 9), intArrayOf(9, 9)
            )

            for (i in 0..3) {
                val x = zones[i][0]
                val y = zones[i][1]

                for (dy in 0..5) {
                    for (dx in 0..5) {
                        cell(x + dx, y + dy, colors[i])
                    }
                }

                p.color = Color.WHITE
                canvas.drawCircle(
                    ox + (x + 3) * size,
                    oy + (y + 3) * size,
                    size * 1.8f, p
                )
            }

            val path = ArrayList<Pair<Int, Int>>()

            for (x in 6..8) path.add(x to 1)
            for (y in 2..6) path.add(8 to y)
            for (x in 9..13) path.add(x to 6)
            for (y in 7..8) path.add(13 to y)
            for (x in 12 downTo 8) path.add(x to 8)
            for (y in 9..13) path.add(8 to y)
            for (x in 7 downTo 6) path.add(x to 13)
            for (y in 12 downTo 8) path.add(6 to y)
            for (x in 5 downTo 1) path.add(x to 8)
            for (y in 7 downTo 6) path.add(1 to y)
            for (x in 2..6) path.add(x to 6)
            for (y in 5 downTo 1) path.add(6 to y)

            for ((x, y) in path) {
                cell(x, y, Color.rgb(95, 75, 45))
            }

            cell(7, 7, gold)

            for (i in 0..3) {
                for (j in 0..3) {
                    val pos = tokens[i][j]

                    val point = if (pos < 0) {
                        val bx = zones[i][0]
                        val by = zones[i][1]
                        val offsets = arrayOf(
                            1 to 1, 4 to 1, 1 to 4, 4 to 4
                        )
                        (bx + offsets[j].first) to
                            (by + offsets[j].second)
                    } else {
                        path[pos % path.size]
                    }

                    p.color = colors[i]
                    p.style = Paint.Style.FILL
                    canvas.drawCircle(
                        ox + (point.first + 0.5f) * size,
                        oy + (point.second + 0.5f) * size,
                        size * 0.34f, p
                    )

                    p.color = gold
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 3f
                    canvas.drawCircle(
                        ox + (point.first + 0.5f) * size,
                        oy + (point.second + 0.5f) * size,
                        size * 0.34f, p
                    )
                    p.style = Paint.Style.FILL
                }
            }
        }
    }
}
