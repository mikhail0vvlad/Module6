package com.example.auth

import android.app.Application
import com.example.auth.di.AppContainer

class AuthApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}
