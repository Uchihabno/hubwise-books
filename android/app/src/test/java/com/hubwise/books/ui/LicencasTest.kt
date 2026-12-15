package com.hubwise.books.ui

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hubwise.books.ui.profile.SOURCE_URL
import com.hubwise.books.ui.profile.THIRD_PARTY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** R1 · o app vai sob a GPL-3.0: a licença dele aparece primeiro, com o endereço do código-fonte, e todo texto citado existe */
@RunWith(AndroidJUnit4::class)
class LicencasTest {
    @Test fun app_aparece_primeiro_como_gpl_com_codigo_fonte() {
        val app = THIRD_PARTY.first()
        assertTrue(app.name.startsWith("HubWise Books"))
        assertEquals("GPL-3.0 ou posterior", app.license)
        assertTrue(app.notice.contains(SOURCE_URL))
        assertTrue(app.notice.contains("sem nenhuma garantia"))
        assertEquals("gpl-3.0.txt", app.file)
    }

    @Test fun todo_arquivo_de_licenca_citado_existe_nos_assets() {
        val assets = ApplicationProvider.getApplicationContext<android.content.Context>().assets
        THIRD_PARTY.map { it.file }.distinct().forEach { f ->
            val texto = assets.open("licencas/$f").bufferedReader().use { it.readText() }
            assertTrue("licença vazia: $f", texto.isNotBlank())
        }
    }
}
