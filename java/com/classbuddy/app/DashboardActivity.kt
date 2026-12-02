package com.classbuddy.app

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class DashboardActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private var studentEmail: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        val preferences = getSharedPreferences(
            "ClassBuddySession",
            MODE_PRIVATE
        )

        studentEmail = intent.getStringExtra("student_email")
            ?: preferences.getString("logged_in_email", "")
                    ?: ""

        databaseHelper = DatabaseHelper(this)

        displayStudentWelcome()
        setupOverview()
        setupQuickAccess()
        setupBottomNavigation()
    }

    private fun displayStudentWelcome() {

        val student = databaseHelper.getStudentInfo(studentEmail)

        val welcomeText = findViewById<TextView>(R.id.welcomeText)
        val emailText = findViewById<TextView>(R.id.emailText)

        welcomeText.text = getString(
            R.string.dashboard_welcome,
            student?.fullName ?: "Student"
        )

        emailText.text = student?.email ?: studentEmail
    }

    private fun setupOverview() {

        findViewById<LinearLayout>(R.id.myClassesCard)
            .setOnClickListener {
                openSchedule()
            }

        findViewById<LinearLayout>(R.id.overviewCalendarCard)
            .setOnClickListener {
                openCalendar()
            }
    }

    private fun setupQuickAccess() {

        findViewById<LinearLayout>(R.id.scheduleCard)
            .setOnClickListener {
                openSchedule()
            }

        findViewById<LinearLayout>(R.id.calendarCard)
            .setOnClickListener {
                openCalendar()
            }

        findViewById<LinearLayout>(R.id.profileCard)
            .setOnClickListener {
                showStudentProfile()
            }
    }

    private fun openSchedule() {

        val scheduleIntent = Intent(
            this,
            ScheduleActivity::class.java
        )

        scheduleIntent.putExtra("student_email", studentEmail)
        startActivity(scheduleIntent)
    }

    private fun openCalendar() {

        val calendarIntent = Intent(
            this,
            CalendarActivity::class.java
        )

        calendarIntent.putExtra("student_email", studentEmail)
        startActivity(calendarIntent)
    }

    private fun showStudentProfile() {

        val profileIntent = Intent(
            this,
            ProfileActivity::class.java
        )

        profileIntent.putExtra("student_email", studentEmail)
        startActivity(profileIntent)
    }

    private fun setupBottomNavigation() {

        findViewById<TextView>(R.id.homeNav)
            .setOnClickListener {

                Toast.makeText(
                    this,
                    "You are on Home",
                    Toast.LENGTH_SHORT
                ).show()
            }

        findViewById<TextView>(R.id.scheduleNav)
            .setOnClickListener {
                openSchedule()
            }

        findViewById<TextView>(R.id.calendarNav)
            .setOnClickListener {
                openCalendar()
            }

        findViewById<TextView>(R.id.profileNav)
            .setOnClickListener {
                showStudentProfile()
            }
    }
}
