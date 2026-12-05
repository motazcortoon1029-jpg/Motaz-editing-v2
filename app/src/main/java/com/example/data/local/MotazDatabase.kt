package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ProjectEntity::class],
    version = 2,
    exportSchema = false
)
abstract class MotazDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        @Volatile
        private var instance: MotazDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE video_projects ADD COLUMN subtitleArabicFontId TEXT NOT NULL DEFAULT 'ar_cairo'")
                db.execSQL("ALTER TABLE video_projects ADD COLUMN subtitleEnglishFontId TEXT NOT NULL DEFAULT 'en_cinzel'")
            }
        }

        fun getInstance(context: Context): MotazDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MotazDatabase::class.java,
                    "motaz_editing.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
