package com.classbuddy.app

import android.app.AlertDialog
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class ProfileActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var profileImage: ImageView
    private var studentEmail: String = ""

    private val galleryLauncher =
        registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->

            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )

                    val preferences = getSharedPreferences(
                        "ClassBuddyProfile",
                        MODE_PRIVATE
                    )

                    preferences.edit()
                        .putString(
                            "profile_image_$studentEmail",
                            uri.toString()
                        )
                        .apply()

                    loadImage(uri)

                    Toast.makeText(
                        this,
                        "Profile picture updated!",
                        Toast.LENGTH_SHORT
                    ).show()

                } catch (e: Exception) {
                    Toast.makeText(
                        this,
                        "Unable to save or load picture.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        databaseHelper = DatabaseHelper(this)

        studentEmail = intent.getStringExtra("student_email") ?: ""

        profileImage = findViewById(R.id.profileImage)

        loadStudentInformation()
        loadProfilePicture()

        findViewById<Button>(R.id.changePhotoButton)
            .setOnClickListener {
                openGallery()
            }

        findViewById<Button>(R.id.editProfileButton)
            .setOnClickListener {
                showEditProfileDialog()
            }

        findViewById<Button>(R.id.backButton)
            .setOnClickListener {
                finish()
            }
    }

    private fun loadStudentInformation() {

        val student = databaseHelper.getStudentInfo(studentEmail)

        if (student != null) {

            findViewById<TextView>(R.id.profileName).text =
                student.fullName

            findViewById<TextView>(R.id.profileStudentId).text =
                student.studentId

            findViewById<TextView>(R.id.profileEmail).text =
                student.email

            findViewById<TextView>(R.id.profileCourse).text =
                student.course.ifBlank {
                    "Not specified"
                }

            findViewById<TextView>(R.id.profileSection).text =
                student.section.ifBlank {
                    "Not specified"
                }

        } else {

            Toast.makeText(
                this,
                "Student information not found.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun showEditProfileDialog() {

        val student = databaseHelper.getStudentInfo(studentEmail)

        if (student == null) {
            Toast.makeText(
                this,
                "Unable to load student information.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 8)
        }

        fun createEditText(
            hintText: String,
            value: String
        ): EditText {

            return EditText(this).apply {
                hint = hintText
                setText(value)
                textSize = 15f
                setSingleLine(true)

                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 12
                }
            }
        }

        val nameInput = createEditText(
            "Full Name",
            student.fullName
        )

        val studentIdInput = createEditText(
            "Student ID",
            student.studentId
        )

        val courseInput = createEditText(
            "Course",
            student.course
        )

        val sectionInput = createEditText(
            "Section",
            student.section
        )

        container.addView(nameInput)
        container.addView(studentIdInput)
        container.addView(courseInput)
        container.addView(sectionInput)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Edit Profile")
            .setMessage("Update your personal information below.")
            .setView(container)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val fullName =
                        nameInput.text.toString().trim()

                    val studentId =
                        studentIdInput.text.toString().trim()

                    val course =
                        courseInput.text.toString().trim()

                    val section =
                        sectionInput.text.toString().trim()

                    if (fullName.isEmpty() || studentId.isEmpty()) {
                        Toast.makeText(
                            this,
                            "Full Name and Student ID are required.",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }

                    val success = databaseHelper.updateStudentProfile(
                        studentEmail,
                        fullName,
                        studentId,
                        course,
                        section
                    )

                    if (success) {

                        loadStudentInformation()

                        Toast.makeText(
                            this,
                            "Profile updated successfully!",
                            Toast.LENGTH_SHORT
                        ).show()

                        dialog.dismiss()

                    } else {

                        Toast.makeText(
                            this,
                            "Unable to update profile. Student ID may already exist.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        dialog.show()
    }

    private fun openGallery() {

        galleryLauncher.launch(
            PickVisualMediaRequest(
                ActivityResultContracts.PickVisualMedia.ImageOnly
            )
        )
    }

    private fun loadProfilePicture() {

        val preferences = getSharedPreferences(
            "ClassBuddyProfile",
            MODE_PRIVATE
        )

        val savedImage = preferences.getString(
            "profile_image_$studentEmail",
            null
        )

        if (savedImage != null) {

            try {
                loadImage(Uri.parse(savedImage))

            } catch (e: Exception) {

                preferences.edit()
                    .remove("profile_image_$studentEmail")
                    .apply()

                profileImage.setImageResource(
                    android.R.drawable.ic_menu_camera
                )
            }
        }
    }

    private fun loadImage(uri: Uri) {

        val inputStream = contentResolver.openInputStream(uri)

        val bitmap = inputStream?.use {
            BitmapFactory.decodeStream(it)
        }

        if (bitmap != null) {
            profileImage.setImageBitmap(bitmap)
        } else {
            throw Exception("Unable to decode image")
        }
    }
}
