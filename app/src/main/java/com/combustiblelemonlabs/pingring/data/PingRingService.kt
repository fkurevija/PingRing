package com.combustiblelemonlabs.pingring.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.combustiblelemonlabs.pingring.BuildConfig
import com.combustiblelemonlabs.pingring.MainActivity
import com.combustiblelemonlabs.pingring.R
import com.combustiblelemonlabs.pingring.data.session.SessionManager
import com.combustiblelemonlabs.pingring.data.settings.AppearanceSettingsRepository

/**
 * Process-scoped owner for the active discovery session.
 *
 * The Application creates the single [SessionManager] and
 * [AppearanceSettingsRepository]; the Activity asks this owner for the one
 * [DiscoveryRepository] tied to the current transport, and the service reuses
 * that exact instance. Reconfiguring the transport stops the outgoing radios
 * before the replacement is published.
 */
object PingRingRuntime {
    private val lock = Any()
    private var repositoryOwner: RepositoryOwner<DiscoveryRepository>? = null
    @Volatile private var lastTransport: NearbyTransport? = null
    @Volatile private var sessionManager: SessionManager? = null
    @Volatile private var appearanceSettings: AppearanceSettingsRepository? = null
    @Volatile private var serviceStopRequested = false

    fun initialize(
        context: Context,
        sessionManager: SessionManager,
        appearanceSettings: AppearanceSettingsRepository,
    ) {
        synchronized(lock) {
            if (this.sessionManager != null) return
            this.sessionManager = sessionManager
            this.appearanceSettings = appearanceSettings
            repositoryOwner = RepositoryOwner { repository -> repository?.stopDiscovery() }
        }
    }

    /** Returns the one repository for [transport], stopping the old radios on a real change. */
    fun configureTransport(context: Context, transport: NearbyTransport): DiscoveryRepository {
        return synchronized(lock) {
            val owner = repositoryOwner
                ?: RepositoryOwner<DiscoveryRepository> { repository -> repository?.stopDiscovery() }
                    .also { repositoryOwner = it }
            val current = owner.current
            if (current != null && lastTransport === transport) {
                current
            } else {
                val manager = checkNotNull(sessionManager) { "PingRingApplication must initialize the runtime" }
                val settings = checkNotNull(appearanceSettings) { "PingRingApplication must initialize the runtime" }
                val repository = DiscoveryRepository(context.applicationContext, manager, transport, settings)
                owner.replace(repository).also { lastTransport = transport }
            }
        }
    }

    fun startDiscovery() {
        repositoryOwner?.current?.startDiscovery()
    }

    fun stopDiscovery() {
        repositoryOwner?.current?.stopDiscovery()
    }

    fun markServiceStopRequested() {
        serviceStopRequested = true
    }

    fun onServiceStarted() {
        serviceStopRequested = false
    }

    /** START_NOT_STICKY means a kill leaves no session behind; say so explicitly. */
    fun onServiceDestroyed() {
        if (serviceStopRequested) {
            serviceStopRequested = false
            return
        }
        sessionManager?.markEndedBySystem()
        stopDiscovery()
    }
}

class PingRingService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP_SERVICE) {
            PingRingRuntime.markServiceStopRequested()
            PingRingRuntime.stopDiscovery()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        PingRingRuntime.onServiceStarted()
        val eventId = intent?.getStringExtra(EXTRA_EVENT_ID) ?: getString(R.string.active)
        createNotificationChannel()

        val notificationIntent = Intent(this, MainActivity::class.java).apply {
            setAction(Intent.ACTION_MAIN)
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_body, eventId))
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        val serviceType = if (BuildConfig.DEBUG) {
            // Emulator AMS rejects hardware-backed foreground service types —
            // ActiveServices.validateForegroundServiceType() throws
            // InvalidForegroundServiceTypeException / RemoteException and
            // crashes the app when the Host card starts PingRingService.
            // type none (0) is prohibited on targetSDK 33+.
            // CONNECTED_DEVICE alone needs only the auto-granted
            // FOREGROUND_SERVICE_CONNECTED_DEVICE permission, so it is the
            // debug-safe type that lets Host-flow QA run on emulator.
            // BuildConfig.DEBUG is false in release, so production keeps the
            // full service type; no production impact.
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        }
        startForeground(NOTIFICATION_ID, notification, serviceType)
        PingRingRuntime.startDiscovery()

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        PingRingRuntime.onServiceDestroyed()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.service_notification_channel),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.service_notification_channel_description)
        }
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "pingring_service_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START_SERVICE = "com.combustiblelemonlabs.pingring.START_SERVICE"
        const val ACTION_STOP_SERVICE = "com.combustiblelemonlabs.pingring.STOP_SERVICE"
        const val EXTRA_EVENT_ID = "extra_event_id"

        fun start(context: Context, eventId: String) {
            val intent = Intent(context, PingRingService::class.java).apply {
                action = ACTION_START_SERVICE
                putExtra(EXTRA_EVENT_ID, eventId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, PingRingService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            PingRingRuntime.markServiceStopRequested()
            context.stopService(intent)
            PingRingRuntime.stopDiscovery()
        }
    }
}
