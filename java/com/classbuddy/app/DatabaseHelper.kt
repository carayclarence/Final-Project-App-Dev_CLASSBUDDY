package com.classbuddy.app

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Calendar

data class StudentInfo(
    val fullName: String,
    val email: String,
    val studentId: String,
    val course: String = "",
    val section: String = ""
)

data class ClassSchedule(
    val scheduleId: Int,
    val studentEmail: String,
    val subject: String,
    val instructor: String,
    val room: String,
    val day: String,
    val startTime: String,
    val endTime: String,
    val courseCode: String = ""
)

data class CalendarEvent(
    val eventId: Int,
    val studentEmail: String,
    val title: String,
    val description: String,
    val eventDate: String,
    val time: String = ""
)

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "classbuddy.db", null, 7) {

    companion object {
        private const val TABLE_USERS = "users"
        private const val TABLE_SCHEDULES = "class_schedules"
        private const val TABLE_EVENTS = "calendar_events"
        private const val TAG = "ClassBuddyDatabase"
    }

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                full_name TEXT NOT NULL,
                student_id TEXT UNIQUE NOT NULL,
                email TEXT UNIQUE NOT NULL,
                password TEXT NOT NULL,
                course TEXT NOT NULL DEFAULT '',
                section TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_SCHEDULES (
                schedule_id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_email TEXT NOT NULL,
                course_code TEXT NOT NULL DEFAULT '',
                subject TEXT NOT NULL,
                instructor TEXT NOT NULL,
                room TEXT NOT NULL,
                day TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_EVENTS (
                event_id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_email TEXT NOT NULL,
                title TEXT NOT NULL,
                description TEXT DEFAULT '',
                date TEXT NOT NULL DEFAULT '',
                time TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {

        if (oldVersion < 2) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_SCHEDULES (
                    schedule_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_email TEXT NOT NULL,
                    subject TEXT NOT NULL,
                    instructor TEXT NOT NULL,
                    room TEXT NOT NULL,
                    day TEXT NOT NULL,
                    start_time TEXT NOT NULL,
                    end_time TEXT NOT NULL
                )
                """.trimIndent()
            )
        }

        if (oldVersion < 3) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_EVENTS (
                    event_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_email TEXT NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT,
                    date TEXT NOT NULL DEFAULT '',
                    time TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
        }

        if (oldVersion < 4) {
            addColumnIfMissing(
                db,
                TABLE_USERS,
                "course",
                "TEXT NOT NULL DEFAULT ''"
            )

            addColumnIfMissing(
                db,
                TABLE_USERS,
                "section",
                "TEXT NOT NULL DEFAULT ''"
            )
        }

        if (oldVersion < 5) {
            addColumnIfMissing(
                db,
                TABLE_SCHEDULES,
                "course_code",
                "TEXT NOT NULL DEFAULT ''"
            )
        }

        repairCalendarTable(db)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        repairCalendarTable(db)
    }

    // DATABASE MIGRATION HELPERS

    private fun getTableColumns(
        db: SQLiteDatabase,
        tableName: String
    ): MutableSet<String> {

        val columns = mutableSetOf<String>()

        db.rawQuery(
            "PRAGMA table_info($tableName)",
            null
        ).use { cursor ->

            val nameIndex = cursor.getColumnIndexOrThrow("name")

            while (cursor.moveToNext()) {
                columns.add(cursor.getString(nameIndex))
            }
        }

        return columns
    }

    private fun addColumnIfMissing(
        db: SQLiteDatabase,
        tableName: String,
        columnName: String,
        definition: String
    ) {

        val columns = getTableColumns(db, tableName)

        if (columnName !in columns) {
            db.execSQL(
                "ALTER TABLE $tableName ADD COLUMN $columnName $definition"
            )
        }
    }

    private fun repairCalendarTable(db: SQLiteDatabase) {

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_EVENTS (
                event_id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_email TEXT NOT NULL,
                title TEXT NOT NULL,
                description TEXT DEFAULT '',
                date TEXT NOT NULL DEFAULT '',
                time TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        addColumnIfMissing(
            db,
            TABLE_EVENTS,
            "date",
            "TEXT NOT NULL DEFAULT ''"
        )

        addColumnIfMissing(
            db,
            TABLE_EVENTS,
            "time",
            "TEXT NOT NULL DEFAULT ''"
        )

        val columns = getTableColumns(db, TABLE_EVENTS)

        if ("event_date" in columns) {
            db.execSQL(
                """
                UPDATE $TABLE_EVENTS
                SET date = event_date
                WHERE date IS NULL OR date = ''
                """.trimIndent()
            )
        }

        if ("event_time" in columns) {
            db.execSQL(
                """
                UPDATE $TABLE_EVENTS
                SET time = event_time
                WHERE time IS NULL OR time = ''
                """.trimIndent()
            )
        }
    }

    // CURSOR HELPERS

    private fun getText(
        cursor: Cursor,
        columnName: String
    ): String {
        val index = cursor.getColumnIndexOrThrow(columnName)
        return cursor.getString(index) ?: ""
    }

    private fun getNumber(
        cursor: Cursor,
        columnName: String
    ): Int {
        val index = cursor.getColumnIndexOrThrow(columnName)
        return cursor.getInt(index)
    }

    // PASSWORD HASHING

    private fun hashPassword(password: String): String {

        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(password.toByteArray())

        return bytes.joinToString("") {
            "%02x".format(it)
        }
    }

    // TIME CONVERSION

    private fun timeToMinutes(time: String): Int? {

        val formats = listOf(
            "h:mm a",
            "hh:mm a",
            "H:mm",
            "HH:mm"
        )

        for (format in formats) {
            try {
                val formatter = SimpleDateFormat(format, Locale.US)
                formatter.isLenient = false

                val date = formatter.parse(time.trim())

                if (date != null) {
                    val calendar = Calendar.getInstance()
                    calendar.time = date

                    return calendar.get(Calendar.HOUR_OF_DAY) * 60 +
                            calendar.get(Calendar.MINUTE)
                }
            } catch (_: Exception) {
                // Try next format.
            }
        }

        return null
    }

    // REGISTER USER

    fun registerUser(
        fullName: String,
        studentId: String,
        email: String,
        password: String,
        course: String = "",
        section: String = ""
    ): Boolean {

        val db = writableDatabase

        return try {
            val values = ContentValues().apply {
                put("full_name", fullName)
                put("student_id", studentId)
                put("email", email)
                put("password", hashPassword(password))
                put("course", course)
                put("section", section)
            }

            db.insertOrThrow(TABLE_USERS, null, values)
            true

        } catch (e: Exception) {
            Log.e(TAG, "Register user failed", e)
            false
        } finally {
            db.close()
        }
    }

    // LOGIN USER

    fun loginUser(
        email: String,
        password: String
    ): Boolean {

        val db = readableDatabase

        return try {
            db.rawQuery(
                """
                SELECT user_id FROM $TABLE_USERS
                WHERE email = ? AND password = ?
                """.trimIndent(),
                arrayOf(email, hashPassword(password))
            ).use { cursor ->
                cursor.moveToFirst()
            }

        } finally {
            db.close()
        }
    }

    // GET USER NAME

    fun getUserName(email: String): String? {

        val db = readableDatabase

        return try {
            db.query(
                TABLE_USERS,
                arrayOf("full_name"),
                "email = ?",
                arrayOf(email),
                null,
                null,
                null
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    getText(cursor, "full_name")
                } else {
                    null
                }
            }

        } finally {
            db.close()
        }
    }

    // GET STUDENT INFORMATION

    fun getStudentInfo(email: String): StudentInfo? {

        val db = readableDatabase

        return try {
            db.query(
                TABLE_USERS,
                arrayOf(
                    "full_name",
                    "email",
                    "student_id",
                    "course",
                    "section"
                ),
                "email = ?",
                arrayOf(email),
                null,
                null,
                null
            ).use { cursor ->

                if (cursor.moveToFirst()) {
                    StudentInfo(
                        fullName = getText(cursor, "full_name"),
                        email = getText(cursor, "email"),
                        studentId = getText(cursor, "student_id"),
                        course = getText(cursor, "course"),
                        section = getText(cursor, "section")
                    )
                } else {
                    null
                }
            }

        } finally {
            db.close()
        }
    }

    // UPDATE STUDENT ACADEMIC INFORMATION

    fun updateStudentAcademicInfo(
        email: String,
        course: String,
        section: String
    ): Boolean {

        val db = writableDatabase

        return try {
            val values = ContentValues().apply {
                put("course", course)
                put("section", section)
            }

            db.update(
                TABLE_USERS,
                values,
                "email = ?",
                arrayOf(email)
            ) > 0

        } finally {
            db.close()
        }
    }

    // UPDATE COMPLETE STUDENT PROFILE

    fun updateStudentProfile(
        email: String,
        fullName: String,
        studentId: String,
        course: String,
        section: String
    ): Boolean {

        val db = writableDatabase

        return try {
            val values = ContentValues().apply {
                put("full_name", fullName)
                put("student_id", studentId)
                put("course", course)
                put("section", section)
            }

            db.update(
                TABLE_USERS,
                values,
                "email = ?",
                arrayOf(email)
            ) > 0

        } catch (e: Exception) {
            Log.e(TAG, "Update profile failed", e)
            false
        } finally {
            db.close()
        }
    }

    // CHECK CLASS SCHEDULE CONFLICT

    fun hasScheduleConflict(
        email: String,
        day: String,
        startTime: String,
        endTime: String,
        excludeScheduleId: Int = -1
    ): Boolean {

        val newStart = timeToMinutes(startTime) ?: return false
        val newEnd = timeToMinutes(endTime) ?: return false

        if (newEnd <= newStart) return false

        val db = readableDatabase

        return try {
            db.rawQuery(
                """
                SELECT schedule_id, day, start_time, end_time
                FROM $TABLE_SCHEDULES
                WHERE student_email = ?
                AND schedule_id != ?
                """.trimIndent(),
                arrayOf(email, excludeScheduleId.toString())
            ).use { cursor ->

                while (cursor.moveToNext()) {

                    val existingDay = getText(cursor, "day")

                    if (!existingDay.equals(day.trim(), true)) {
                        continue
                    }

                    val existingStart =
                        timeToMinutes(getText(cursor, "start_time"))
                            ?: continue

                    val existingEnd =
                        timeToMinutes(getText(cursor, "end_time"))
                            ?: continue

                    if (
                        newStart < existingEnd &&
                        newEnd > existingStart
                    ) {
                        return@use true
                    }
                }

                false
            }

        } finally {
            db.close()
        }
    }

    // ADD CLASS SCHEDULE

    fun addClassSchedule(
        studentEmail: String,
        courseCode: String,
        subject: String,
        instructor: String,
        room: String,
        day: String,
        startTime: String,
        endTime: String
    ): Boolean {

        val start = timeToMinutes(startTime) ?: return false
        val end = timeToMinutes(endTime) ?: return false

        if (end <= start) return false

        if (
            hasScheduleConflict(
                studentEmail,
                day,
                startTime,
                endTime
            )
        ) {
            return false
        }

        val db = writableDatabase

        return try {
            val values = ContentValues().apply {
                put("student_email", studentEmail)
                put("course_code", courseCode)
                put("subject", subject)
                put("instructor", instructor)
                put("room", room)
                put("day", day)
                put("start_time", startTime)
                put("end_time", endTime)
            }

            db.insert(TABLE_SCHEDULES, null, values) != -1L

        } catch (e: Exception) {
            Log.e(TAG, "Add class schedule failed", e)
            false
        } finally {
            db.close()
        }
    }

    // GET CLASS SCHEDULES FOR ONE STUDENT

    fun getClassSchedules(
        email: String
    ): MutableList<ClassSchedule> {

        val schedules = mutableListOf<ClassSchedule>()
        val db = readableDatabase

        try {
            db.rawQuery(
                """
                SELECT
                    schedule_id,
                    student_email,
                    subject,
                    instructor,
                    room,
                    day,
                    start_time,
                    end_time,
                    course_code
                FROM $TABLE_SCHEDULES
                WHERE student_email = ?
                ORDER BY schedule_id ASC
                """.trimIndent(),
                arrayOf(email)
            ).use { cursor ->

                while (cursor.moveToNext()) {
                    schedules.add(
                        ClassSchedule(
                            scheduleId = getNumber(cursor, "schedule_id"),
                            studentEmail = getText(cursor, "student_email"),
                            subject = getText(cursor, "subject"),
                            instructor = getText(cursor, "instructor"),
                            room = getText(cursor, "room"),
                            day = getText(cursor, "day"),
                            startTime = getText(cursor, "start_time"),
                            endTime = getText(cursor, "end_time"),
                            courseCode = getText(cursor, "course_code")
                        )
                    )
                }
            }

        } finally {
            db.close()
        }

        return schedules
    }

    // GET ALL CLASS SCHEDULES

    fun getAllClassSchedules(): List<ClassSchedule> {

        val schedules = mutableListOf<ClassSchedule>()
        val db = readableDatabase

        try {
            db.rawQuery(
                """
                SELECT
                    schedule_id,
                    student_email,
                    subject,
                    instructor,
                    room,
                    day,
                    start_time,
                    end_time,
                    course_code
                FROM $TABLE_SCHEDULES
                ORDER BY schedule_id ASC
                """.trimIndent(),
                null
            ).use { cursor ->

                while (cursor.moveToNext()) {
                    schedules.add(
                        ClassSchedule(
                            scheduleId = getNumber(cursor, "schedule_id"),
                            studentEmail = getText(cursor, "student_email"),
                            subject = getText(cursor, "subject"),
                            instructor = getText(cursor, "instructor"),
                            room = getText(cursor, "room"),
                            day = getText(cursor, "day"),
                            startTime = getText(cursor, "start_time"),
                            endTime = getText(cursor, "end_time"),
                            courseCode = getText(cursor, "course_code")
                        )
                    )
                }
            }

        } finally {
            db.close()
        }

        return schedules
    }

    // UPDATE CLASS SCHEDULE

    fun updateClassSchedule(
        scheduleId: Int,
        studentEmail: String,
        subject: String,
        courseCode: String,
        instructor: String,
        room: String,
        day: String,
        startTime: String,
        endTime: String
    ): Boolean {

        val start = timeToMinutes(startTime) ?: return false
        val end = timeToMinutes(endTime) ?: return false

        if (end <= start) return false

        if (
            hasScheduleConflict(
                studentEmail,
                day,
                startTime,
                endTime,
                scheduleId
            )
        ) {
            return false
        }

        val db = writableDatabase

        return try {
            val values = ContentValues().apply {
                put("subject", subject)
                put("course_code", courseCode)
                put("instructor", instructor)
                put("room", room)
                put("day", day)
                put("start_time", startTime)
                put("end_time", endTime)
            }

            db.update(
                TABLE_SCHEDULES,
                values,
                "schedule_id = ? AND student_email = ?",
                arrayOf(scheduleId.toString(), studentEmail)
            ) > 0

        } finally {
            db.close()
        }
    }

    // DELETE CLASS SCHEDULE

    fun deleteClassSchedule(
        scheduleId: Int,
        email: String
    ): Boolean {

        val db = writableDatabase

        return try {
            db.delete(
                TABLE_SCHEDULES,
                "schedule_id = ? AND student_email = ?",
                arrayOf(scheduleId.toString(), email)
            ) > 0

        } finally {
            db.close()
        }
    }

    // ADD CALENDAR EVENT

    fun addCalendarEvent(
        studentEmail: String,
        title: String,
        description: String,
        eventDate: String
    ): Boolean {

        val db = writableDatabase

        return try {
            val columns = getTableColumns(db, TABLE_EVENTS)

            val values = ContentValues().apply {

                put("student_email", studentEmail)
                put("title", title)
                put("description", description)

                if ("date" in columns) {
                    put("date", eventDate)
                }

                if ("event_date" in columns) {
                    put("event_date", eventDate)
                }

                if ("time" in columns) {
                    put("time", "")
                }

                if ("event_time" in columns) {
                    put("event_time", "")
                }
            }

            val result = db.insert(TABLE_EVENTS, null, values)

            if (result == -1L) {
                Log.e(TAG, "Calendar event insert returned -1")
                false
            } else {
                true
            }

        } catch (e: Exception) {
            Log.e(TAG, "Unable to save calendar event", e)
            false
        } finally {
            db.close()
        }
    }

    // GET CALENDAR EVENTS

    fun getCalendarEvents(
        email: String
    ): MutableList<CalendarEvent> {

        val events = mutableListOf<CalendarEvent>()
        val db = readableDatabase

        try {
            val columns = getTableColumns(db, TABLE_EVENTS)

            val dateExpression = when {
                "event_date" in columns ->
                    "COALESCE(NULLIF(date, ''), event_date, '')"

                else -> "COALESCE(date, '')"
            }

            val timeExpression = when {
                "event_time" in columns ->
                    "COALESCE(NULLIF(time, ''), event_time, '')"

                else -> "COALESCE(time, '')"
            }

            val sql = """
                SELECT
                    event_id,
                    student_email,
                    title,
                    description,
                    $dateExpression AS saved_date,
                    $timeExpression AS saved_time
                FROM $TABLE_EVENTS
                WHERE student_email = ?
                ORDER BY saved_date ASC, saved_time ASC
            """.trimIndent()

            db.rawQuery(
                sql,
                arrayOf(email)
            ).use { cursor ->

                while (cursor.moveToNext()) {
                    events.add(
                        CalendarEvent(
                            eventId = getNumber(cursor, "event_id"),
                            studentEmail = getText(cursor, "student_email"),
                            title = getText(cursor, "title"),
                            description = getText(cursor, "description"),
                            eventDate = getText(cursor, "saved_date"),
                            time = getText(cursor, "saved_time")
                        )
                    )
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Get calendar events failed", e)
        } finally {
            db.close()
        }

        return events
    }

    // UPDATE CALENDAR EVENT

    fun updateCalendarEvent(
        eventId: Int,
        studentEmail: String,
        title: String,
        description: String,
        eventDate: String
    ): Boolean {

        val db = writableDatabase

        return try {
            val columns = getTableColumns(db, TABLE_EVENTS)

            val values = ContentValues().apply {
                put("title", title)
                put("description", description)

                if ("date" in columns) {
                    put("date", eventDate)
                }

                if ("event_date" in columns) {
                    put("event_date", eventDate)
                }
            }

            db.update(
                TABLE_EVENTS,
                values,
                "event_id = ? AND student_email = ?",
                arrayOf(eventId.toString(), studentEmail)
            ) > 0

        } catch (e: Exception) {
            Log.e(TAG, "Update calendar event failed", e)
            false
        } finally {
            db.close()
        }
    }

    // DELETE CALENDAR EVENT

    fun deleteCalendarEvent(
        eventId: Int,
        email: String
    ): Boolean {

        val db = writableDatabase

        return try {
            db.delete(
                TABLE_EVENTS,
                "event_id = ? AND student_email = ?",
                arrayOf(eventId.toString(), email)
            ) > 0

        } catch (e: Exception) {
            Log.e(TAG, "Delete calendar event failed", e)
            false
        } finally {
            db.close()
        }
    }

    // CHECK IF AN ACCOUNT IS ALREADY REGISTERED

    fun hasRegisteredAccount(): Boolean {

        val db = readableDatabase

        return try {
            db.rawQuery(
                "SELECT COUNT(*) FROM $TABLE_USERS",
                null
            ).use { cursor ->
                cursor.moveToFirst() && cursor.getInt(0) > 0
            }

        } finally {
            db.close()
        }
    }
}
