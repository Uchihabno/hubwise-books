package com.hubwise.books.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hubwise.books.HubWiseApp
import com.hubwise.books.data.AppPrefs
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.ThemeMode
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.continueListening
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/*
 * ViewModel do app: guarda o estado que as telas mostram e recebe as
 * ações delas. As telas nunca falam com o banco direto (decisão da
 * arquitetura) — pedem aqui. Equivale ao Context + reducer do protótipo.
 */
class AppViewModel(
    private val prefsRepo: PrefsRepository,
    private val bookRepo: BookRepository,
) : ViewModel() {

    /** null enquanto as preferências ainda estão sendo lidas (a splash do sistema espera) */
    val prefs: StateFlow<AppPrefs?> = prefsRepo.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** null enquanto a biblioteca ainda está carregando */
    val books: StateFlow<List<Book>?> = bookRepo.books.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** derivado da mesma lista (não pisca "vazio" antes de carregar); null = carregando */
    val continueListening: StateFlow<List<Book>?> =
        books.map { list -> list?.let(::continueListening) }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch { bookRepo.seedDemoIfNeeded() }
    }
    // Obs.: na 1ª abertura a lista chega vazia por um instante antes da semeadura;
    // a semeadura leva milissegundos e acontece durante a abertura animada (2,4 s).

    fun completeOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingDone() }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setTheme(mode) }
    }

    companion object {
        /** Ensina o Android a criar este ViewModel com as peças do AppContainer. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as HubWiseApp).container
                AppViewModel(container.prefsRepository, container.bookRepository)
            }
        }
    }
}
