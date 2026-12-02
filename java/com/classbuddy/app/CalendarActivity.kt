package com.classbuddy.app

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var calendarGrid: LinearLayout
    private lateinit var monthYearText: TextView
    private lateinit var selectedDateText: TextView
    private lateinit var eventsContainer: LinearLayout

    private var studentEmail: String = ""

    private val displayedCalendar = Calendar.getInstance()
    private val selectedCalendar = Calendar.getInstance()

    private val purple = Color.rgb(81, 70, 216)
    private val darkPurple = Color.rgb(41, 35, 92)
    private val gray = Color.rgb(139, 139, 163)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)

        studentEmail = intent.getStringExtra("student_email") ?: ""

        databaseHelper = DatabaseHelper(this)

        calendarGrid = findViewById(R.id.calendarGrid)
        monthYearText = findViewById(R.id.monthYearText)
        selectedDateText = findViewById(R.id.selectedDateText)
        eventsContainer = findViewById(R.id.eventsContainer)

        findViewById<TextView>(R.id.previousMonth)
            .setOnClickListener {
                displayedCalendar.add(Calendar.MONTH, -1)
                displayCalendar()
            }

        findViewById<TextView>(R.id.nextMonth)
            .setOnClickListener {
                displayedCalendar.add(Calendar.MONTH, 1)
                displayCalendar()
            }

        findViewById<TextView>(R.id.todayButton)
            .setOnClickListener {
                val today = Calendar.getInstance()
                displayedCalendar.time = today.time
                selectedCalendar.time = today.time
                displayCalendar()
            }

        findViewById<Button>(R.id.addEventButton)
            .setOnClickListener {
                showEventDialog(null)
            }

        displayCalendar()
    }

    private fun displayCalendar() {

        calendarGrid.removeAllViews()

        val monthFormat = SimpleDateFormat(
            "MMMM yyyy",
            Locale.getDefault()
        )

        monthYearText.text = monthFormat.format(displayedCalendar.time)

        val year = displayedCalendar.get(Calendar.YEAR)
        val month = displayedCalendar.get(Calendar.MONTH)

        // GET ALL EVENT DATES FOR THE LOGGED-IN STUDENT
        val eventDates = databaseHelper.getCalendarEvents(studentEmail)
            .map { it.eventDate }
            .toSet()

        val firstDay = Calendar.getInstance()
        firstDay.set(year, month, 1)

        val daysInMonth =
            firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)

        val startingDay =
            firstDay.get(Calendar.DAY_OF_WEEK) - 1

        var day = 1

        for (week in 0 until 6) {

            val weekRow = LinearLayout(this)
            weekRow.orientation = LinearLayout.HORIZONTAL

            weekRow.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            for (column in 0 until 7) {

                val cell = TextView(this)

                val params = LinearLayout.LayoutParams(
                    0,
                    dpToPx(46),
                    1f
                )

                params.setMargins(
                    dpToPx(2),
                    dpToPx(3),
                    dpToPx(2),
                    dpToPx(3)
                )

                cell.layoutParams = params
                cell.gravity = Gravity.CENTER
                cell.textSize = 14f

                val position = week * 7 + column

                if (position >= startingDay && day <= daysInMonth) {

                    val currentDay = day
                    cell.text = currentDay.toString()

                    val isSelected =
                        selectedCalendar.get(Calendar.YEAR) == year &&
                                selectedCalendar.get(Calendar.MONTH) == month &&
                                selectedCalendar.get(Calendar.DAY_OF_MONTH) == currentDay

                    // CHECK IF THIS DATE HAS AN EVENT
                    val currentDate = String.format(
                        Locale.US,
                        "%04d-%02d-%02d",
                        year,
                        month + 1,
                        currentDay
                    )

                    if (currentDate in eventDates) {

                        val dotColor = if (isSelected) {
                            Color.WHITE
                        } else {
                            purple
                        }

                        val eventDot = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(dotColor)
                            setBounds(
                                0,
                                0,
                                dpToPx(6),
                                dpToPx(6)
                            )
                        }

                        cell.setCompoundDrawables(
                            null,
                            null,
                            null,
                            eventDot
                        )

                        cell.compoundDrawablePadding = dpToPx(2)
                    }

                    if (isSelected) {
                        cell.setTextColor(Color.WHITE)
                        cell.typeface = Typeface.DEFAULT_BOLD
                        cell.background = createCircleBackground(purple)
                    } else {
                        cell.setTextColor(darkPurple)
                        cell.background = null
                    }

                    cell.setOnClickListener {
                        selectedCalendar.set(year, month, currentDay)
                        displayCalendar()
                    }

                    day++

                } else {
                    cell.text = ""
                }

                weekRow.addView(cell)
            }

            calendarGrid.addView(weekRow)

            if (day > daysInMonth) {
                break
            }
        }

        updateSelectedDate()
        displayEvents()
    }

    private fun updateSelectedDate() {

        val dateFormat = SimpleDateFormat(
            "EEEE, MMMM dd, yyyy",
            Locale.getDefault()
        )

        selectedDateText.text = getString(
            R.string.calendar_selected_date,
            dateFormat.format(selectedCalendar.time)
        )
    }

    // DISPLAY EVENTS FOR SELECTED DATE
    private fun displayEvents() {

        eventsContainer.removeAllViews()

        val selectedDate = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).format(selectedCalendar.time)

        val events = databaseHelper.getCalendarEvents(studentEmail)
            .filter { it.eventDate == selectedDate }

        if (events.isEmpty()) {

            val emptyText = TextView(this).apply {
                text = "No events for this date."
                textSize = 14f
                setTextColor(gray)
                gravity = Gravity.CENTER
                setPadding(12, 24, 12, 24)
            }

            eventsContainer.addView(emptyText)
            return
        }

        for (event in events) {

            val eventCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    dpToPx(16),
                    dpToPx(14),
                    dpToPx(16),
                    dpToPx(14)
                )
                background = createCardBackground()
            }

            val cardParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            cardParams.bottomMargin = dpToPx(12)
            eventCard.layoutParams = cardParams

            val titleText = TextView(this).apply {
                text = event.title
                textSize = 17f
                setTextColor(darkPurple)
                typeface = Typeface.DEFAULT_BOLD
            }

            eventCard.addView(titleText)

            val descriptionText = TextView(this).apply {
                text = event.description.ifBlank {
                    "No description"
                }
                textSize = 14f
                setTextColor(gray)
                setPadding(0, dpToPx(6), 0, dpToPx(10))
            }

            eventCard.addView(descriptionText)

            val buttonRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
            }

            val editButton = Button(this).apply {
                text = "Edit"
                isAllCaps = false
                setTextColor(purple)

                setOnClickListener {
                    showEventDialog(event)
                }
            }

            val deleteButton = Button(this).apply {
                text = "Delete"
                isAllCaps = false
                setTextColor(Color.rgb(210, 60, 60))

                setOnClickListener {
                    confirmDeleteEvent(event)
                }
            }

            buttonRow.addView(editButton)
            buttonRow.addView(deleteButton)

            eventCard.addView(buttonRow)
            eventsContainer.addView(eventCard)
        }
    }

    // ADD AND EDIT EVENT
    private fun showEventDialog(event: CalendarEvent?) {

        if (studentEmail.isBlank()) {
            Toast.makeText(
                this,
                "Student account not found. Please log in again.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val isEditing = event != null

        val dialogLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dpToPx(20),
                dpToPx(12),
                dpToPx(20),
                dpToPx(8)
            )
        }

        val titleInput = EditText(this).apply {
            hint = "Event title"
            setSingleLine(true)
            setText(event?.title ?: "")
        }

        val descriptionInput = EditText(this).apply {
            hint = "Event description"
            minLines = 2
            maxLines = 4
            setText(event?.description ?: "")
        }

        val eventDate = Calendar.getInstance()

        if (event != null) {
            val parts = event.eventDate.split("-")
            if (parts.size == 3) {
                eventDate.set(
                    parts[0].toInt(),
                    parts[1].toInt() - 1,
                    parts[2].toInt()
                )
            }
        } else {
            eventDate.time = selectedCalendar.time
        }

        val dateButton = Button(this).apply {
            isAllCaps = false
            text = "Choose Date"
        }

        fun updateDateButton() {
            val format = SimpleDateFormat(
                "MMMM dd, yyyy",
                Locale.getDefault()
            )
            dateButton.text = format.format(eventDate.time)
        }

        dateButton.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    eventDate.set(year, month, day)
                    updateDateButton()
                },
                eventDate.get(Calendar.YEAR),
                eventDate.get(Calendar.MONTH),
                eventDate.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        updateDateButton()

        dialogLayout.addView(titleInput)
        dialogLayout.addView(descriptionInput)
        dialogLayout.addView(dateButton)

        val dialog = AlertDialog.Builder(this)
            .setTitle(
                if (isEditing) "Edit Event" else "Add New Event"
            )
            .setView(dialogLayout)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(
                if (isEditing) "Update" else "Save",
                null
            )
            .create()

        dialog.setOnShowListener {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val title = titleInput.text.toString().trim()
                    val description =
                        descriptionInput.text.toString().trim()

                    if (title.isEmpty()) {
                        titleInput.error = "Event title is required"
                        return@setOnClickListener
                    }

                    val dateString = SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                    ).format(eventDate.time)

                    val success = if (event != null) {

                        databaseHelper.updateCalendarEvent(
                            event.eventId,
                            studentEmail,
                            title,
                            description,
                            dateString
                        )

                    } else {

                        databaseHelper.addCalendarEvent(
                            studentEmail,
                            title,
                            description,
                            dateString
                        )
                    }

                    if (success) {

                        selectedCalendar.time = eventDate.time
                        displayedCalendar.time = eventDate.time

                        // REFRESH CALENDAR AND EVENT INDICATORS
                        displayCalendar()

                        Toast.makeText(
                            this,
                            if (isEditing) {
                                "Event updated successfully!"
                            } else {
                                "Event added successfully!"
                            },
                            Toast.LENGTH_SHORT
                        ).show()

                        dialog.dismiss()

                    } else {

                        Toast.makeText(
                            this,
                            "Unable to save event.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
        }

        dialog.show()
    }

    // DELETE EVENT
    private fun confirmDeleteEvent(event: CalendarEvent) {

        AlertDialog.Builder(this)
            .setTitle("Delete Event")
            .setMessage(
                "Are you sure you want to delete '${event.title}'?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->

                val success = databaseHelper.deleteCalendarEvent(
                    event.eventId,
                    studentEmail
                )

                if (success) {

                    // REFRESH CALENDAR AND EVENT INDICATORS
                    displayCalendar()

                    Toast.makeText(
                        this,
                        "Event deleted successfully!",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    Toast.makeText(
                        this,
                        "Unable to delete event.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .show()
    }

    private fun createCircleBackground(color: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }
    }

    private fun createCardBackground(): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dpToPx(18).toFloat()
            setStroke(
                dpToPx(1),
                Color.rgb(235, 233, 248)
            )
        }
    }

    private fun dpToPx(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
