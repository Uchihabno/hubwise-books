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
}
