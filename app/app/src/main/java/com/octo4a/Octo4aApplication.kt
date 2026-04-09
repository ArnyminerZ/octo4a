package com.octo4a

import android.app.Application
import com.octo4a.utils.TLSSocketFactory
import com.octo4a.utils.preferences.MainPreferences
import org.koin.android.ext.koin.androidLogger
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import javax.net.ssl.HttpsURLConnection

class Octo4aApplication : Application() {
    val preferences by lazy { MainPreferences(this) }
    var bugsnagStarted = false

    override fun onCreate() {
        super.onCreate()
        // initializeSSLContext()

        // Start Koin
        startKoin {
            androidLogger()
            androidContext(this@Octo4aApplication)
            modules(appModule)
        }
    }

    fun initializeSSLContext() {
        val noSSLv3Factory: TLSSocketFactory = TLSSocketFactory(applicationContext)

        HttpsURLConnection.setDefaultSSLSocketFactory(noSSLv3Factory)
    }
}