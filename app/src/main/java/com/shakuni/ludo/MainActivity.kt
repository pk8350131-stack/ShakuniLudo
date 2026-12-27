package com.shakuni.ludo

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.view.ViewGroup

class MainActivity : Activity() {

    private var diceValue = 1
    private lateinit var diceText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(24, 24, 24, 24)
        layout.setBackgroundColor(Color.rgb(25, 25, 45))

        val title = TextView(this)
        title.text = "SHAKUNI LUDO"
        title.textSize = 32f
        title.setTextColor(Color.WHITE)
        title.gravity = Gravity.CENTER

        diceText = TextView(this)
        diceText.text = "🎲 1"
        diceText.textSize = 65f
        diceText.setTextColor(Color.WHITE)
        diceText.gravity = Gravity.CENTER

        val rollButton = Button(this)
        rollButton.text = "ROLL DICE"

        rollButton.setOnClickListener {
            diceValue = (1..6).random()
            diceText.text = "🎲 $diceValue"
        }

        val info = TextView(this)
        info.text = "Your Ludo adventure begins!"
        info.textSize = 18f
        info.setTextColor(Color.YELLOW)
        info.gravity = Gravity.CENTER

        layout.addView(title)
        layout.addView(diceText)
        layout.addView(rollButton)
        layout.addView(info)

        setContentView(layout)
    }
}
