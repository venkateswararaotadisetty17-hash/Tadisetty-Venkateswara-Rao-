package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ScheduleRowEntity::class, TemplateRowEntity::class],
    version = 2,
    exportSchema = false
)
abstract class DayGridDatabase : RoomDatabase() {
    abstract fun scheduleDao(): ScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: DayGridDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS schedule_rows_v2 (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        dateKey TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        isDone INTEGER NOT NULL,
                        startTime TEXT NOT NULL,
                        endTime TEXT NOT NULL,
                        task TEXT NOT NULL,
                        category TEXT NOT NULL,
                        reason TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO schedule_rows_v2 (id, dateKey, sortOrder, isDone, startTime, endTime, task, category, reason)
                    SELECT id, dateKey, sortOrder, isDone, '', '', task,
                           CASE WHEN category IN ('Study', 'Coding', 'Gym', 'Personal', 'Routine') THEN category ELSE 'Routine' END,
                           notes
                    FROM schedule_rows
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE schedule_rows")
                db.execSQL("ALTER TABLE schedule_rows_v2 RENAME TO schedule_rows")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_schedule_rows_dateKey_sortOrder ON schedule_rows (dateKey, sortOrder)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS template_rows_v2 (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        startTime TEXT NOT NULL,
                        endTime TEXT NOT NULL,
                        task TEXT NOT NULL,
                        category TEXT NOT NULL,
                        reason TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO template_rows_v2 (id, sortOrder, startTime, endTime, task, category, reason)
                    SELECT id, sortOrder, '', '', task,
                           CASE WHEN category IN ('Study', 'Coding', 'Gym', 'Personal', 'Routine') THEN category ELSE 'Routine' END,
                           notes
                    FROM template_rows
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE template_rows")
                db.execSQL("ALTER TABLE template_rows_v2 RENAME TO template_rows")
            }
        }

        fun getInstance(context: Context): DayGridDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayGridDatabase::class.java,
                    "daygrid_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
