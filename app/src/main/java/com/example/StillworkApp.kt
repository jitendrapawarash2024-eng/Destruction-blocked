package com.example

import android.app.Application
import com.example.data.local.FocusPreferences
import com.example.data.local.StillworkDatabase
import com.example.data.repository.FocusRepository
import com.example.data.repository.InstalledAppsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class StillworkApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database by lazy { StillworkDatabase.getInstance(this) }
    val focusPreferences by lazy { FocusPreferences(this) }
    val installedAppsRepository by lazy { InstalledAppsRepository(this) }
    val focusRepository by lazy {
        FocusRepository(
            dao = database.stillworkDao(),
            prefs = focusPreferences,
            installedAppsRepository = installedAppsRepository
        )
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            focusRepository.syncInstalledAppsAndSeedDefaults()
        }
    }
}
