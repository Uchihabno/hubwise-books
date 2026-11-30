package com.hubwise.books

import android.app.Application
import com.hubwise.books.di.AppContainer
import com.hubwise.books.importer.ImportStarter
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

/** Classe do aplicativo: nasce antes de qualquer tela e guarda o AppContainer. */
class HubWiseApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.migratePositions()
        // o leitor de PDF precisa carregar as fontes e tabelas dele uma vez
        PDFBoxResourceLoader.init(this)
        // cópias temporárias de importações antigas que ficaram para trás
        ImportStarter.cleanupStale(cacheDir)
    }
}
