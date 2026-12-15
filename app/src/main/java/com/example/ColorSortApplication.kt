package com.example

import android.app.Application
import com.facebook.ads.AudienceNetworkAds

class ColorSortApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            AudienceNetworkAds.initialize(this)
        }
    }
}
