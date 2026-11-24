package com.hubwise.books

import android.app.Application
import com.hubwise.books.di.AppContainer

/** Classe do aplicativo: nasce antes de qualquer tela e guarda o AppContainer. */
class HubWiseApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
