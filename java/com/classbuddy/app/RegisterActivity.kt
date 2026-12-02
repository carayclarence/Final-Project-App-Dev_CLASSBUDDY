package com.classbuddy.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class RegisterActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        databaseHelper = DatabaseHelper(this)

        val fullNameInput = findViewById<EditText>(R.id.fullNameInput)
        val studentIdInput = findViewById<EditText>(R.id.studentIdInput)
        val emailInput = findViewById<EditText>(R.id.emailInput)
        val passwordInput = findViewById<EditText>(R.id.passwordInput)
        val confirmPasswordInput =
            findViewById<EditText>(R.id.confirmPasswordInput)

        val signUpButton = findViewById<Button>(R.id.signUpButton)
        val loginLink = findViewById<TextView>(R.id.loginLink)

        signUpButton.setOnClickListener {

            val fullName = fullNameInput.text.toString().trim()
            val studentId = studentIdInput.text.toString().trim()
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            val confirmPassword = confirmPasswordInput.text.toString()

            when {

                fullName.isEmpty() ||
                        studentId.isEmpty() ||
                        email.isEmpty() ||
                        password.isEmpty() ||
                        confirmPassword.isEmpty() -> {

                    showMessage("Please complete all fields")
                }

                !android.util.Patterns.EMAIL_ADDRESS
                    .matcher(email).matches() -> {

                    showMessage("Enter a valid email")
                }

                password.length < 6 -> {

                    showMessage("Password must be at least 6 characters")
                }

                password != confirmPassword -> {

                    showMessage("Passwords do not match")
                }

                else -> {

                    val success = databaseHelper.registerUser(
                        fullName,
                        studentId,
                        email,
                        password
                    )

                    if (success) {

                        Toast.makeText(
                            this,
                            "Account created successfully!",
                            Toast.LENGTH_LONG
                        ).show()

                        val intent = Intent(
                            this,
                            LoginActivity::class.java
                        )

                        intent.flags =
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_NEW_TASK

                        startActivity(intent)
                        finish()

                    } else {

                        showMessage(
                            "Email or Student ID already registered"
                        )
                    }
                }
            }
        }

        loginLink.setOnClickListener {
            finish()
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
