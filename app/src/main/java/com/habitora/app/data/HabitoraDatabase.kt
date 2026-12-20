package com.habitora.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HabitEntity::class, CompletionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HabitoraDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun completionDao(): CompletionDao

    companion object {
        fun build(context: Context): HabitoraDatabase =
            Room.databaseBuilder(context, HabitoraDatabase::class.java, "habitora.db").build()
    }
}
