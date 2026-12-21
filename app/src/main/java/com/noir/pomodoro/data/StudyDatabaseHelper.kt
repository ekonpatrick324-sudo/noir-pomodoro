package com.noir.pomodoro.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class StudyDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_SESSIONS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_STARTED_AT INTEGER NOT NULL,
                $COL_ENDED_AT INTEGER NOT NULL,
                $COL_DURATION_SECONDS INTEGER NOT NULL,
                $COL_COMPLETED_CYCLE INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX idx_${TABLE_SESSIONS}_ended_at ON $TABLE_SESSIONS ($COL_ENDED_AT)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future migrations go here
    }

    fun insertSession(session: StudySession): Long {
        if (session.durationSeconds <= 0L) return -1L
        val values = ContentValues().apply {
            put(COL_STARTED_AT, session.startedAtMs)
            put(COL_ENDED_AT, session.endedAtMs)
            put(COL_DURATION_SECONDS, session.durationSeconds)
            put(COL_COMPLETED_CYCLE, if (session.completedCycle) 1 else 0)
        }
        return writableDatabase.insert(TABLE_SESSIONS, null, values)
    }

    fun getAllSessionsSince(sinceEpochMs: Long): List<StudySession> {
        val result = mutableListOf<StudySession>()
        readableDatabase.query(
            TABLE_SESSIONS,
            arrayOf(COL_ID, COL_STARTED_AT, COL_ENDED_AT, COL_DURATION_SECONDS, COL_COMPLETED_CYCLE),
            "$COL_ENDED_AT >= ?",
            arrayOf(sinceEpochMs.toString()),
            null,
            null,
            "$COL_ENDED_AT DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += StudySession(
                    id = cursor.getLong(0),
                    startedAtMs = cursor.getLong(1),
                    endedAtMs = cursor.getLong(2),
                    durationSeconds = cursor.getLong(3),
                    completedCycle = cursor.getInt(4) == 1
                )
            }
        }
        return result
    }

    fun getRecentSessions(limit: Int = 25): List<StudySession> {
        val result = mutableListOf<StudySession>()
        readableDatabase.query(
            TABLE_SESSIONS,
            arrayOf(COL_ID, COL_STARTED_AT, COL_ENDED_AT, COL_DURATION_SECONDS, COL_COMPLETED_CYCLE),
            null,
            null,
            null,
            null,
            "$COL_ENDED_AT DESC",
            limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += StudySession(
                    id = cursor.getLong(0),
                    startedAtMs = cursor.getLong(1),
                    endedAtMs = cursor.getLong(2),
                    durationSeconds = cursor.getLong(3),
                    completedCycle = cursor.getInt(4) == 1
                )
            }
        }
        return result
    }

    fun clearAll() {
        writableDatabase.delete(TABLE_SESSIONS, null, null)
    }

    companion object {
        private const val DATABASE_NAME = "noir_pomodoro.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_SESSIONS = "study_sessions"
        private const val COL_ID = "id"
        private const val COL_STARTED_AT = "started_at_ms"
        private const val COL_ENDED_AT = "ended_at_ms"
        private const val COL_DURATION_SECONDS = "duration_seconds"
        private const val COL_COMPLETED_CYCLE = "completed_cycle"
    }
}
