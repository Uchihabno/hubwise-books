package com.hubwise.books.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/*
 * O banco local do app. Cada vez que uma tabela muda, a versão sobe e
 * escrevemos uma migração, para não apagar a biblioteca de quem já usa o app.
 *   v1 (A1): livros e capítulos
 *   v2 (A3): coluna sourceHash (impressão digital do arquivo importado)
 */
@Database(entities = [BookEntity::class, ChapterEntity::class], version = 2, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    companion object {
        /** v1 → v2: só acrescenta a coluna; os livros existentes ficam com null */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN sourceHash TEXT")
            }
        }

        /** TODAS as migrações, em ordem. Toda versão nova do banco entra aqui (o teste confere). */
        val MIGRATIONS = arrayOf(MIGRATION_1_2)

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "hubwise-books.db")
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
