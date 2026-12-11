package com.rafi.lumialauncher

import android.app.Application
import com.rafi.lumialauncher.data.AppRepository
import com.rafi.lumialauncher.data.LauncherPrefs

/**
 * Process-wide application container so icon LruCache and package listeners
 * survive Activity configuration changes across all Android devices.
 */
class LumiaApplication : Application() {

    lateinit var appRepository: AppRepository
        private set

    lateinit var launcherPrefs: LauncherPrefs
        private set

    override fun onCreate() {
        super.onCreate()
        launcherPrefs = LauncherPrefs(applicationContext)
        appRepository = AppRepository(applicationContext).also {
            it.registerPackageReceiver()
        }
    }
}
