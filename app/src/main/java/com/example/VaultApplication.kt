package com.example

import android.app.Application
import com.example.data.backup.GoogleDriveSyncService
import com.example.data.backup.VaultBackupManager
import com.example.data.local.VaultDatabase
import com.example.data.preferences.PrivacyPreferences
import com.example.data.repository.VaultRepository

class VaultContainer(application: Application) {
    val database: VaultDatabase by lazy { VaultDatabase.create(application) }
    val privacyPreferences: PrivacyPreferences by lazy { PrivacyPreferences(application) }
    val backupManager: VaultBackupManager by lazy {
        VaultBackupManager(
            context = application,
            dao = database.notificationDao(),
            preferences = privacyPreferences
        )
    }
    val driveSyncService: GoogleDriveSyncService by lazy {
        GoogleDriveSyncService(application)
    }
    val repository: VaultRepository by lazy {
        VaultRepository(
            context = application,
            dao = database.notificationDao(),
            preferences = privacyPreferences,
            backupManager = backupManager,
            driveSyncService = driveSyncService
        )
    }
}

class VaultApplication : Application() {
    lateinit var container: VaultContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = VaultContainer(this)
    }
}
