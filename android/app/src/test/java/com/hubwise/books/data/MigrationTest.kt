package com.hubwise.books.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.hubwise.books.data.local.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Quem instalou o A1/A2 (banco v1) atualiza para o A3 (v2) sem perder a biblioteca. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test fun migra_v1_para_v2_mantendo_os_livros() {
        helper.createDatabase("teste.db", 1).apply {
            execSQL(
                "INSERT INTO books (id,title,author,category,format,fileName,fileSizeKb,pages,importedAt,coverHue,coverMotif," +
                    "status,voice,speed,favorite,chapterIndex,positionSec,lastPlayedAt,completed) VALUES " +
                    "('dom','Dom Casmurro','Machado','LITERATURA','EPUB','d.epub',1,1,1,1,'ARCS','READY','SANTA',1.25,1,3,150,9,0)",
            )
            execSQL("INSERT INTO chapters (id,bookId,number,title,durationSec) VALUES ('dom-c1','dom',0,'I',60)")
            close()
        }
        // usa a MESMA lista de migrações do app: se alguém esquecer de registrar uma, o teste falha
        val db = helper.runMigrationsAndValidate("teste.db", 2, true, *AppDatabase.MIGRATIONS)
        db.query("SELECT title, positionSec, sourceHash FROM books").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Dom Casmurro", c.getString(0))
            assertEquals(150, c.getInt(1))
            assertTrue(c.isNull(2)) // coluna nova começa vazia
        }
        db.query("SELECT COUNT(*) FROM chapters").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
    }

    /** A4b: posição por trecho; vozes fora do catálogo viram Faber; importados ficam prontos para ouvir */
    @Test fun migra_v2_para_v3() {
        helper.createDatabase("teste3.db", 2).apply {
            val cols = "id,title,author,category,format,fileName,fileSizeKb,pages,importedAt,coverHue,coverMotif," +
                "status,voice,speed,favorite,chapterIndex,positionSec,lastPlayedAt,completed,sourceHash"
            execSQL("INSERT INTO books ($cols) VALUES ('imp','Mistborn','B','LITERATURA','EPUB','m.epub',1,1,1,1,'ARCS','NEEDS_NARRATION','CADU',1.25,0,2,90,9,0,'abc')")
            execSQL("INSERT INTO books ($cols) VALUES ('demo','Quincas','M','LITERATURA','EPUB','q.epub',1,1,1,1,'ARCS','NEEDS_NARRATION','SANTA',1.0,0,0,0,NULL,0,NULL)")
            close()
        }
        val db = helper.runMigrationsAndValidate("teste3.db", 3, true, *AppDatabase.MIGRATIONS)
        db.query("SELECT id, status, voice, speed, chapterIndex, positionSec, positionSentence FROM books ORDER BY id").use { c ->
            assertTrue(c.moveToFirst()) // demo
            assertEquals("NEEDS_NARRATION", c.getString(1)) // sem texto: continua aguardando
            assertEquals("FABER", c.getString(2))
            assertTrue(c.moveToNext()) // imp
            assertEquals("READY", c.getString(1))
            assertEquals("FABER", c.getString(2))
            assertEquals(1.25f, c.getFloat(3))
            assertEquals(2, c.getInt(4))
            assertEquals(90, c.getInt(5))
            assertEquals(0, c.getInt(6))
        }
    }

    /** A7: tabelas novas; os livros continuam como estavam */
    @Test fun migra_v3_para_v4() {
        helper.createDatabase("teste4.db", 3).apply {
            val cols = "id,title,author,category,format,fileName,fileSizeKb,pages,importedAt,coverHue,coverMotif," +
                "status,voice,speed,favorite,chapterIndex,positionSec,lastPlayedAt,completed,sourceHash,positionSentence"
            execSQL("INSERT INTO books ($cols) VALUES ('imp','Mistborn','B','LITERATURA','EPUB','m.epub',1,1,1,1,'ARCS','READY','FABER',1.25,0,2,90,9,0,'abc',7)")
            close()
        }
        val db = helper.runMigrationsAndValidate("teste4.db", 4, true, *AppDatabase.MIGRATIONS)
        db.query("SELECT positionSentence, speed FROM books").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(7, c.getInt(0))
            assertEquals(1.25f, c.getFloat(1))
        }
        db.execSQL("INSERT INTO pronunciations(word, wordKey, sayAs) VALUES ('Wax', 'wax', 'Uéks')")
        db.execSQL("INSERT INTO listening_days(day, seconds) VALUES ('2026-11-26', 60)")
        db.query("SELECT COUNT(*) FROM pronunciations").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
    }

    /** MEL-01: status manual começa "sem marca"; o resto do livro continua igual */
    @Test fun migra_v4_para_v5() {
        helper.createDatabase("teste5.db", 4).apply {
            val cols = "id,title,author,category,format,fileName,fileSizeKb,pages,importedAt,coverHue,coverMotif," +
                "status,voice,speed,favorite,chapterIndex,positionSec,lastPlayedAt,completed,sourceHash,positionSentence"
            execSQL("INSERT INTO books ($cols) VALUES ('imp','Mistborn','B','LITERATURA','EPUB','m.epub',1,1,1,1,'ARCS','READY','FABER',1.25,1,2,90,9,0,'abc',7)")
            close()
        }
        val db = helper.runMigrationsAndValidate("teste5.db", 5, true, *AppDatabase.MIGRATIONS)
        db.query("SELECT shelf, queueOrder, positionSentence, favorite FROM books").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("NONE", c.getString(0))
            assertEquals(0, c.getLong(1))
            assertEquals(7, c.getInt(2))
            assertEquals(1, c.getInt(3))
        }
    }

    @Test fun migra_v5_para_v6() {
        helper.createDatabase("teste6.db", 5).apply {
            val cols = "id,title,author,category,format,fileName,fileSizeKb,pages,importedAt,coverHue,coverMotif," +
                "status,voice,speed,favorite,chapterIndex,positionSec,lastPlayedAt,completed,sourceHash,positionSentence,shelf,queueOrder"
            execSQL("INSERT INTO books ($cols) VALUES ('imp','Mistborn','B','LITERATURA','EPUB','m.epub',1,1,1,1,'ARCS','READY','FABER',1.25,1,2,90,9,0,'abc',7,'QUEUE',3)")
            execSQL("INSERT INTO chapters (id,bookId,number,title,durationSec) VALUES ('imp-c1','imp',1,'Prólogo',60)")
            close()
        }
        val db = helper.runMigrationsAndValidate("teste6.db", 6, true, *AppDatabase.MIGRATIONS)
        db.query("SELECT shelf, queueOrder, positionSentence FROM books").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("QUEUE", c.getString(0))
            assertEquals(3, c.getLong(1))
            assertEquals(7, c.getInt(2))
        }
        db.query("SELECT title, part, front FROM chapters").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Prólogo", c.getString(0))
            assertTrue(c.isNull(1))
            assertEquals(0, c.getInt(2))
        }
    }
}
