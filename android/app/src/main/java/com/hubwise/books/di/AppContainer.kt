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
import com.hubwise.books.narration.AssetVoiceSource
import com.hubwise.books.narration.Narrator
import com.hubwise.books.narration.VoiceInstaller
import java.io.File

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

    // ---- A4b · voz gerada no celular (Piper faber, embutida no APK) ----
    val voiceInstaller: VoiceInstaller by lazy {
        VoiceInstaller(
            source = AssetVoiceSource(appContext.assets, "vozes/${Narrator.VOICE_DIR}"),
            dir = File(appContext.filesDir, "vozes/${Narrator.VOICE_DIR}"),
            version = Narrator.VOICE_VERSION,
            sizeMb = Narrator.VOICE_SIZE_MB,
        )
    }
    val narrator: Narrator by lazy { Narrator(appContext, textStore, bookRepository, voiceInstaller) }
}
