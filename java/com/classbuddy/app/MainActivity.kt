package com.classbuddy.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = android.graphics.Color.rgb(88, 116, 216)
        window.navigationBarColor = android.graphics.Color.rgb(88, 116, 216)

        setContentView(R.layout.activity_main)

        handler.postDelayed({

            val preferences = getSharedPreferences(
                "ClassBuddySession",
                MODE_PRIVATE
            )

            val savedEmail = preferences.getString(
                "logged_in_email",
                ""
            ) ?: ""

            val databaseHelper = DatabaseHelper(this)

            val destination = when {

                savedEmail.isNotBlank() &&
                        databaseHelper.getStudentInfo(savedEmail) != null -> {

                    Intent(this, DashboardActivity::class.java).apply {
                        putExtra("student_email", savedEmail)
                    }
                }

                databaseHelper.hasRegisteredAccount() -> {
                    Intent(this, LoginActivity::class.java)
                }

                else -> {
                    Intent(this, OnboardingActivity::class.java)
                }
            }

            startActivity(destination)
            finish()

        }, 2500)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
