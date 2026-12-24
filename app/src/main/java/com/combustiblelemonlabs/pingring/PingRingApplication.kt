package com.combustiblelemonlabs.pingring

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import com.combustiblelemonlabs.pingring.data.PingRingRuntime
import com.combustiblelemonlabs.pingring.data.settings.AppearanceSettingsRepository
import com.combustiblelemonlabs.pingring.data.session.SessionManager
import com.combustiblelemonlabs.pingring.data.session.SharedPreferencesSessionSnapshotStore

/** The one process-scoped owner for the crash guard, session, settings and discovery repository. */
@HiltAndroidApp
class PingRingApplication : Application() {
    lateinit var sessionManager: SessionManager
        private set
    lateinit var appearanceSettings: AppearanceSettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        CrashHandlerInstaller.install()
        sessionManager = SessionManager(
            context = this,
            snapshotStore = SharedPreferencesSessionSnapshotStore(this),
        )
        appearanceSettings = AppearanceSettingsRepository(this)
        PingRingRuntime.initialize(this, sessionManager, appearanceSettings)
        // A snapshot that survived process death means the ring was killed by
        // the system. Surface that explicitly instead of silently dropping it.
        sessionManager.markEndedBySystem()
    }
}
