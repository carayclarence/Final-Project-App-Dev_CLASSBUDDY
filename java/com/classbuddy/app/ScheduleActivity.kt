package com.classbuddy.app

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import java.util.TimeZone

class ScheduleActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var scheduleContainer: LinearLayout
    private var studentEmail: String = ""

    companion object {
        private const val PHILIPPINES_TIME_ZONE = "Asia/Manila"
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                Toast.makeText(
                    this,
                    "Notification permission granted!",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Please allow notifications to receive class reminders.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        TimeZone.setDefault(
            TimeZone.getTimeZone(PHILIPPINES_TIME_ZONE)
        )

        setContentView(R.layout.activity_schedule)

        databaseHelper = DatabaseHelper(this)
        studentEmail = intent.getStringExtra("student_email") ?: ""

        scheduleContainer = findViewById(R.id.scheduleContainer)

        findViewById<Button>(R.id.addClassButton).setOnClickListener {
            showClassDialog()
        }

        setupReminderSettings()
        displaySchedules()

        requestNotificationPermission()
        scheduleClassReminders()
    }

    private fun requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    private fun scheduleClassReminders() {

        if (studentEmail.isBlank()) return

        val schedules =
            databaseHelper.getClassSchedules(studentEmail)

        ClassReminderScheduler.scheduleAll(
            this,
            schedules
        )
    }

    private fun setupReminderSettings() {

        val reminderButton =
            findViewById<Button>(R.id.reminderSettingsButton)

        val reminderSummary =
            findViewById<TextView>(R.id.reminderSummary)

        fun updateSummary() {

            val minutes =
                ClassReminderScheduler.getReminderMinutes(this)

            reminderSummary.text =
                "Notification $minutes minute(s) before class"
        }

        updateSummary()

        reminderButton.setOnClickListener {

            val currentMinutes =
                ClassReminderScheduler.getReminderMinutes(this)

            val selectedIndex =
                if (currentMinutes == 2) 1 else 0

            val options = arrayOf(
                "1 minute before class",
                "2 minutes before class"
            )

            AlertDialog.Builder(this)
                .setTitle("Reminder Settings")
                .setSingleChoiceItems(
                    options,
                    selectedIndex
                ) { dialog, which ->

                    val selectedMinutes =
                        if (which == 0) 1 else 2

                    ClassReminderScheduler.saveReminderMinutes(
                        this,
                        selectedMinutes
                    )

                    scheduleClassReminders()
                    updateSummary()

                    Toast.makeText(
                        this,
                        "Reminder set to $selectedMinutes minute(s) before class.",
                        Toast.LENGTH_SHORT
                    ).show()

                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun showClassDialog(schedule: ClassSchedule? = null) {

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }

        val courseCodeInput = EditText(this).apply {
            hint = "Course Code (e.g. IT 204)"
            inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            setText(schedule?.courseCode ?: "")
        }

        val subjectInput = EditText(this).apply {
            hint = "Subject Name"
            setText(schedule?.subject ?: "")
        }

        val instructorInput = EditText(this).apply {
            hint = "Instructor Name"
            setText(schedule?.instructor ?: "")
        }

        val roomInput = EditText(this).apply {
            hint = "Room"
            setText(schedule?.room ?: "")
        }

        val dayInput = EditText(this).apply {
            hint = "Day (e.g. Monday)"
            setText(schedule?.day ?: "")
        }

        val startTimeInput = EditText(this).apply {
            hint = "Start Time (e.g. 1:00 PM)"
            inputType = InputType.TYPE_CLASS_TEXT
            setText(formatTimeForInput(schedule?.startTime ?: ""))
        }

        val endTimeInput = EditText(this).apply {
            hint = "End Time (e.g. 4:00 PM)"
            inputType = InputType.TYPE_CLASS_TEXT
            setText(formatTimeForInput(schedule?.endTime ?: ""))
        }

        layout.addView(courseCodeInput)
        layout.addView(subjectInput)
        layout.addView(instructorInput)
        layout.addView(roomInput)
        layout.addView(dayInput)
        layout.addView(startTimeInput)
        layout.addView(endTimeInput)

        val dialogTitle =
            if (schedule == null) "Add Class" else "Edit Class"

        val dialog = AlertDialog.Builder(this)
            .setTitle(dialogTitle)
            .setView(layout)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val courseCode =
                        courseCodeInput.text.toString().trim()

                    val subject =
                        subjectInput.text.toString().trim()

                    val instructor =
                        instructorInput.text.toString().trim()

                    val room =
                        roomInput.text.toString().trim()

                    val day =
                        dayInput.text.toString().trim()

                    val startTime = normalizeTime(
                        startTimeInput.text.toString()
                    )

                    val endTime = normalizeTime(
                        endTimeInput.text.toString()
                    )

                    if (
                        courseCode.isEmpty() ||
                        subject.isEmpty() ||
                        instructor.isEmpty() ||
                        room.isEmpty() ||
                        day.isEmpty() ||
                        startTime == null ||
                        endTime == null
                    ) {
                        Toast.makeText(
                            this,
                            "Please complete all fields and use the correct time format (e.g. 1:00 PM).",
                            Toast.LENGTH_LONG
                        ).show()

                        return@setOnClickListener
                    }

                    if (timeToMinutes(startTime) >= timeToMinutes(endTime)) {

                        Toast.makeText(
                            this,
                            "End time must be later than start time.",
                            Toast.LENGTH_SHORT
                        ).show()

                        return@setOnClickListener
                    }

                    if (studentEmail.isBlank()) {

                        Toast.makeText(
                            this,
                            "Student account not identified. Please log in again.",
                            Toast.LENGTH_LONG
                        ).show()

                        return@setOnClickListener
                    }

                    val hasConflict =
                        databaseHelper.hasScheduleConflict(
                            studentEmail,
                            day,
                            startTime,
                            endTime,
                            schedule?.scheduleId ?: -1
                        )

                    if (hasConflict) {

                        Toast.makeText(
                            this,
                            "This schedule overlaps another class.",
                            Toast.LENGTH_LONG
                        ).show()

                        return@setOnClickListener
                    }

                    val saved = if (schedule == null) {

                        databaseHelper.addClassSchedule(
                            studentEmail,
                            courseCode,
                            subject,
                            instructor,
                            room,
                            day,
                            startTime,
                            endTime
                        )

                    } else {

                        databaseHelper.updateClassSchedule(
                            schedule.scheduleId,
                            studentEmail,
                            subject,
                            courseCode,
                            instructor,
                            room,
                            day,
                            startTime,
                            endTime
                        )
                    }

                    if (saved) {

                        displaySchedules()
                        scheduleClassReminders()

                        val message =
                            if (schedule == null) {
                                "Class added successfully!"
                            } else {
                                "Class updated successfully!"
                            }

                        Toast.makeText(
                            this,
                            message,
                            Toast.LENGTH_SHORT
                        ).show()

                        dialog.dismiss()

                    } else {

                        Toast.makeText(
                            this,
                            "Unable to save class.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
        }

        dialog.show()
    }

    private fun showDeleteConfirmation(schedule: ClassSchedule) {

        AlertDialog.Builder(this)
            .setTitle("Delete Class")
            .setMessage(
                "Are you sure you want to delete ${schedule.subject}?"
            )
            .setPositiveButton("Delete") { _, _ ->

                val deleted =
                    databaseHelper.deleteClassSchedule(
                        schedule.scheduleId,
                        studentEmail
                    )

                if (deleted) {

                    ClassReminderScheduler.cancelSchedule(
                        this,
                        schedule.scheduleId
                    )

                    scheduleClassReminders()
                    displaySchedules()

                    Toast.makeText(
                        this,
                        "Class deleted successfully!",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    Toast.makeText(
                        this,
                        "Unable to delete class.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Strict 12-hour time validation.
    // Examples: 1:00 PM, 08:30 AM, 12:00 PM

    private fun normalizeTime(time: String): String? {

        val pattern = Regex(
            """^(0?[1-9]|1[0-2]):([0-5][0-9]) (AM|PM)$""",
            RegexOption.IGNORE_CASE
        )

        val match = pattern.matchEntire(time.trim())
            ?: return null

        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        val period = match.groupValues[3].uppercase(Locale.US)

        return String.format(
            Locale.US,
            "%d:%02d %s",
            hour,
            minute,
            period
        )
    }

    // Convert 12-hour time into minutes for comparison.

    private fun timeToMinutes(time: String): Int {

        val normalized = normalizeTime(time)
            ?: throw IllegalArgumentException("Invalid time format")

        val parts = normalized.split(" ")
        val timeParts = parts[0].split(":")

        var hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()
        val period = parts[1]

        if (period == "AM" && hour == 12) {
            hour = 0
        } else if (period == "PM" && hour != 12) {
            hour += 12
        }

        return (hour * 60) + minute
    }

    // Convert old 24-hour saved schedules to 12-hour display/input.

    private fun formatTimeForInput(time: String): String {

        if (time.isBlank()) return ""

        val normalized = normalizeTime(time)

        if (normalized != null) {
            return normalized
        }

        val pattern = Regex("""^(\d{1,2}):(\d{2})$""")
        val match = pattern.matchEntire(time.trim())
            ?: return time

        val hour24 = match.groupValues[1].toIntOrNull()
            ?: return time

        val minute = match.groupValues[2].toIntOrNull()
            ?: return time

        if (hour24 !in 0..23 || minute !in 0..59) {
            return time
        }

        val period = if (hour24 >= 12) "PM" else "AM"

        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }

        return String.format(
            Locale.US,
            "%d:%02d %s",
            hour12,
            minute,
            period
        )
    }

    private fun displaySchedules() {

        scheduleContainer.removeAllViews()

        val schedules =
            databaseHelper.getClassSchedules(studentEmail)

        if (schedules.isEmpty()) {

            val emptyText = TextView(this).apply {
                text = "No classes saved yet.\nTap Add Class to get started."
                textSize = 15f
                setTextColor(0xFF77778A.toInt())
                setPadding(10, 30, 10, 30)
                gravity = Gravity.CENTER
            }

            scheduleContainer.addView(emptyText)
            return
        }

        for (schedule in schedules) {

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 24, 24, 24)
                setBackgroundColor(android.graphics.Color.WHITE)
                elevation = 5f

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 20
                }
            }

            val courseCode = TextView(this).apply {
                text = schedule.courseCode
                textSize = 14f
                setTextColor(0xFF7666D8.toInt())
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val subject = TextView(this).apply {
                text = schedule.subject
                textSize = 19f
                setTextColor(0xFF20204A.toInt())
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 5, 0, 0)
            }

            val details = TextView(this).apply {

                val displayStartTime =
                    formatTimeForInput(schedule.startTime)

                val displayEndTime =
                    formatTimeForInput(schedule.endTime)

                text =
                    "Instructor: ${schedule.instructor}\n" +
                            "Room: ${schedule.room}\n" +
                            "Day: ${schedule.day}\n" +
                            "Time: $displayStartTime - $displayEndTime\n" +
                            "Timezone: Philippines Standard Time (GMT+8)"

                textSize = 14f
                setTextColor(0xFF666677.toInt())
                setPadding(0, 12, 0, 0)
            }

            val buttonRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
                setPadding(0, 20, 0, 0)
            }

            val editButton = Button(this).apply {
                text = "Edit"
                isAllCaps = false

                setOnClickListener {
                    showClassDialog(schedule)
                }
            }

            val deleteButton = Button(this).apply {
                text = "Delete"
                isAllCaps = false
                setTextColor(0xFFD32F2F.toInt())

                setOnClickListener {
                    showDeleteConfirmation(schedule)
                }
            }

            buttonRow.addView(
                editButton,
                LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            buttonRow.addView(
                deleteButton,
                LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            if (schedule.courseCode.isNotBlank()) {
                card.addView(courseCode)
            }

            card.addView(subject)
            card.addView(details)
            card.addView(buttonRow)

            scheduleContainer.addView(card)
        }
    }
}
