package com.hubwise.books.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.local.AppDatabase
import androidx.work.WorkManager
import com.hubwise.books.importer.ImportProcessor
import com.hubwise.books.importer.ImportStarter
import com.hubwise.books.importer.TextStore
import com.hubwise.books.narration.Narrator

/*
 * Injeção de dependências manual (decisão E2).
 * O AppContainer cria UMA vez cada peça (banco, repositórios) e
 * entrega para quem precisa. É o que o Hilt faria "por mágica";
 * aqui fica explícito e fácil de seguir.
 */

private val Context.dataStore by preferencesDataStore(name = "hubwise_prefs")

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy { AppDatabase.create(appContext) }

    val prefsRepository: PrefsRepository by lazy { PrefsRepository(appContext.dataStore) }

    /** texto dos capítulos importados, em arquivos privados do app */
    val textStore: TextStore by lazy { TextStore(appContext.filesDir) }

    val bookRepository: BookRepository by lazy { BookRepository(database.bookDao(), prefsRepository, textStore) }

    // ---- A3 · importação ----
    private val workManager: WorkManager by lazy { WorkManager.getInstance(appContext) }

    val importProcessor: ImportProcessor by lazy { ImportProcessor(bookRepository, textStore) }

    val importStarter: ImportStarter by lazy { ImportStarter(appContext, workManager) }

    // ---- prévia do A4b · narração ao vivo (Piper faber) ----
    val narrator: Narrator by lazy { Narrator(appContext, textStore, bookRepository) }
}
