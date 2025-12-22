package com.example.tarify.database

import android.content.Context // Import Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [RideHistory::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun rideDao(): RideDao

    // --- TAMBAHKAN BLOK INI ---
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            // synchronized memastikan hanya satu thread yang bisa membuat instance DB pada satu waktu
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tarify_db" // Nama file database Anda
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
    // -------------------------
}
