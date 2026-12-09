package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FocusSessionEntity::class,
        TaskEntity::class,
        BlockedAppEntity::class,
        BlockEventEntity::class,
        CustomTimerPresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FocusForgeDatabase : RoomDatabase() {
    abstract fun focusDao(): FocusDao
    abstract fun taskDao(): TaskDao
    abstract fun blockerDao(): BlockerDao
    abstract fun presetDao(): PresetDao

    companion object {
        @Volatile
        private var INSTANCE: FocusForgeDatabase? = null

        fun getInstance(context: Context): FocusForgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocusForgeDatabase::class.java,
                    "focusforge.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
