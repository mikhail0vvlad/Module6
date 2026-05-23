package com.example.nobelclient

import android.app.Application
import com.example.nobelclient.di.AppContainer

class NobelClientApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}
