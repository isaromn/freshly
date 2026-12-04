package com.ecoalacena.app

import android.app.Application
import com.ecoalacena.app.di.initKoin
import org.koin.android.ext.koin.androidContext

class EcoAlacenaApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        initKoin {
            androidContext(this@EcoAlacenaApplication)
        }
    }
}
