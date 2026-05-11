package com.example.photocatalog

import android.app.Application
import com.example.photocatalog.di.AppContainer

class PhotoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer()
    }
}
