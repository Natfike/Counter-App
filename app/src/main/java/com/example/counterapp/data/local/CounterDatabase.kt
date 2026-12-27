package com.example.counterapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CounterEntity::class, GroupEntity::class], version = 1)
abstract class CounterDatabase : RoomDatabase() {
    abstract fun counterDao(): CounterDao
    abstract fun groupDao(): GroupDao

    companion object {
        const val FILE_NAME = "counters.db"

        fun create(context: Context): CounterDatabase =
            Room.databaseBuilder(context, CounterDatabase::class.java, FILE_NAME).build()
    }
}
