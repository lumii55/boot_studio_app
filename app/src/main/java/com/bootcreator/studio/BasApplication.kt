package com.bootcreator.studio

import android.app.Application
import com.bootcreator.studio.core.root.RootShellConfig

class BasApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        RootShellConfig.initialize(verboseLogging = BuildConfig.DEBUG)
    }
}
