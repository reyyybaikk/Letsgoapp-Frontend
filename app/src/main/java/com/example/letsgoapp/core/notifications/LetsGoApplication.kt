package com.example.letsgoapp.core.notifications

import android.app.Application
import com.example.letsgoapp.core.cache.LocalCatalogCache
import com.example.letsgoapp.core.network.ApiClient

class LetsGoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LocalCatalogCache.initialize(applicationContext)
        ApiClient.initialize(applicationContext)
        NotificationChannels.ensureCreated(applicationContext)
        PushNotificationManager.initialize(applicationContext)
    }
}
