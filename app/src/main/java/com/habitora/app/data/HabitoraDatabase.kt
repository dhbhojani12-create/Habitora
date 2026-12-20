package com.habitora.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [HabitEntity::class, CompletionEntity::class],
    version = 2,
    exportSchema = false
)
abstract class HabitoraDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun completionDao(): CompletionDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN trackType TEXT NOT NULL DEFAULT 'MANUAL'")
                db.execSQL("ALTER TABLE habits ADD COLUMN limitMinutes INTEGER NOT NULL DEFAULT 180")
            }
        }

        fun build(context: Context): HabitoraDatabase =
            Room.databaseBuilder(context, HabitoraDatabase::class.java, "habitora.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
