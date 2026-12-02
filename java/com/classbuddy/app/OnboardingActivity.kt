
package com.classbuddy.app

import android.os.Bundle
import android.content.Intent
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class OnboardingActivity : AppCompatActivity() {

    private var currentPage = 0

    private lateinit var illustration: TextView
    private lateinit var titleText: TextView
    private lateinit var descriptionText: TextView
    private lateinit var pageIndicator: TextView
    private lateinit var backButton: Button
    private lateinit var nextButton: Button

    private val illustrations = arrayOf("📅", "🔔", "✅")

    private val titles = arrayOf(
        "Manage your Class Schedule",
        "Get Reminders On Time",
        "Be More Productive"
    )

    private val descriptions = arrayOf(
        "Keep track of your classes, assignments and important dates all in one place.",
        "Never miss your next class with timely notifications and alerts.",
        "Stay organized, focused and make the most out of your school day."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        illustration = findViewById(R.id.illustration)
        titleText = findViewById(R.id.titleText)
        descriptionText = findViewById(R.id.descriptionText)
        pageIndicator = findViewById(R.id.pageIndicator)
        backButton = findViewById(R.id.backButton)
        nextButton = findViewById(R.id.nextButton)

        backButton.setOnClickListener {
            if (currentPage > 0) {
                currentPage--
                updatePage()
            }
        }

        nextButton.setOnClickListener {
            if (currentPage < 2) {
                currentPage++
                updatePage()
            } else {
                val intent = Intent(this, LoginActivity::class.java)
                startActivity(intent)
                finish()
            }
        }

        updatePage()
    }

    private fun updatePage() {
        illustration.text = illustrations[currentPage]
        titleText.text = titles[currentPage]
        descriptionText.text = descriptions[currentPage]

        pageIndicator.text = when (currentPage) {
            0 -> "● ○ ○"
            1 -> "○ ● ○"
            else -> "○ ○ ●"
        }

        backButton.visibility =
            if (currentPage == 0) View.INVISIBLE else View.VISIBLE

        nextButton.text =
            if (currentPage == 2) "Get Started" else "Next"
    }
}
