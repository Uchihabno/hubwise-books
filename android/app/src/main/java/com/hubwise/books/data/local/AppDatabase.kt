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
 *   v3 (A4b): coluna positionSentence; vozes fora do catálogo viram Faber;
 *             livros importados (com sourceHash) ficam prontos para ouvir
 *   v4 (A7): tabelas pronunciations (dicionário de pronúncia) e listening_days (tempo ouvido)
 */
@Database(
    entities = [BookEntity::class, ChapterEntity::class, PronunciationEntity::class, ListeningDayEntity::class],
    version = 6,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun pronunciationDao(): PronunciationDao
    abstract fun listeningDao(): ListeningDao

    companion object {
        /** v1 → v2: só acrescenta a coluna; os livros existentes ficam com null */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN sourceHash TEXT")
            }
        }

        /** v2 → v3 (A4b): posição por trecho e catálogo de vozes novo */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN positionSentence INTEGER NOT NULL DEFAULT 0")
                // Cadu saiu e Santa ainda não está no celular: os livros passam para a Faber
                db.execSQL("UPDATE books SET voice = 'FABER' WHERE voice <> 'FABER'")
                // só livros importados têm texto; os de exemplo continuam como estão
                db.execSQL("UPDATE books SET status = 'READY' WHERE status = 'NEEDS_NARRATION' AND sourceHash IS NOT NULL")
            }
        }

        /** v3 → v4 (A7): só tabelas novas; nada dos livros muda */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pronunciations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`word` TEXT NOT NULL, `wordKey` TEXT NOT NULL, `sayAs` TEXT NOT NULL)",
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_pronunciations_wordKey` ON `pronunciations` (`wordKey`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `listening_days` (`day` TEXT NOT NULL, `seconds` INTEGER NOT NULL, PRIMARY KEY(`day`))")
            }
        }

        /** MEL-01: status de leitura manual (Quero ler / Na fila) e a ordem da fila */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `books` ADD COLUMN `shelf` TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE `books` ADD COLUMN `queueOrder` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** MEL-03: capítulos com a parte do livro e a marca de "começo do livro" */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `chapters` ADD COLUMN `part` TEXT")
                db.execSQL("ALTER TABLE `chapters` ADD COLUMN `front` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** TODAS as migrações, em ordem. Toda versão nova do banco entra aqui (o teste confere). */
        val MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "hubwise-books.db")
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
