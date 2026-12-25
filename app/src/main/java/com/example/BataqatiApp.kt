package com.example

import android.app.Application
import com.example.di.AppContainer
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class BataqatiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        container = AppContainer(this)
    }
}
