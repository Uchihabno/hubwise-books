package com.hubwise.books.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/*
 * O banco local do app. A versão começa em 1. Quando mudarmos
 * tabelas (ex.: A3), sobe a versão e escrevemos uma migração,
 * para não apagar a biblioteca de quem já usa o app.
 */
@Database(entities = [BookEntity::class, ChapterEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "hubwise-books.db").build()
    }
}
