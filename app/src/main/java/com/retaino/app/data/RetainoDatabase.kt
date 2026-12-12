package com.retaino.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Deck::class, Flashcard::class, ReviewLog::class],
    version = 1,
    exportSchema = false
)
abstract class RetainoDatabase : RoomDatabase() {
    abstract fun deckDao(): DeckDao
    abstract fun cardDao(): CardDao
    abstract fun logDao(): ReviewLogDao

    companion object {
        fun create(context: Context): RetainoDatabase =
            Room.databaseBuilder(context, RetainoDatabase::class.java, "retaino.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
