package com.example

import android.app.Application
import com.example.data.backup.GoogleDriveSyncService
import com.example.data.backup.VaultBackupManager
import com.example.data.local.VaultDatabase
import com.example.data.media.PrivateMediaStorage
import com.example.data.preferences.PrivacyPreferences
import com.example.data.repository.VaultRepository
import com.example.service.AppForegroundTracker
import com.example.service.EagleLiquidNotificationManager
import com.example.service.LiveNotificationBus
import com.example.ui.overlay.FloatingLiquidGlassBannerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VaultContainer(application: Application) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: VaultDatabase by lazy { VaultDatabase.create(application) }
    val privacyPreferences: PrivacyPreferences by lazy { PrivacyPreferences(application) }
    val privateMediaStorage: PrivateMediaStorage by lazy { PrivateMediaStorage(application) }
    val floatingBannerManager: FloatingLiquidGlassBannerManager by lazy {
        FloatingLiquidGlassBannerManager(application)
    }
    val eagleLiquidNotificationManager: EagleLiquidNotificationManager by lazy {
        EagleLiquidNotificationManager(
            context = application,
            dao = database.notificationDao(),
            preferences = privacyPreferences
        )
    }
    val liveNotificationBus: LiveNotificationBus by lazy {
        LiveNotificationBus(
            context = application,
            onShowOutsideBanner = { alert ->
                appScope.launch {
                    val themeMode = privacyPreferences.getCurrentSettings().themeMode
                    floatingBannerManager.showBanner(alert, themeMode)
                }
            }
        )
    }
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
            driveSyncService = driveSyncService,
            privateMediaStorage = privateMediaStorage,
            liveNotificationBus = liveNotificationBus,
            eagleLiquidNotificationManager = eagleLiquidNotificationManager
        )
    }
}

class VaultApplication : Application() {
    lateinit var container: VaultContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = VaultContainer(this)
        AppForegroundTracker.setOnForegroundChangedListener { inForeground ->
            if (inForeground) {
                container.floatingBannerManager.dismissBanner()
            } else {
                container.liveNotificationBus.clearInAppQueue()
            }
        }
        registerActivityLifecycleCallbacks(AppForegroundTracker)
    }
}
