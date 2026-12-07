package com.loopband.app.ble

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
import android.util.Log
import androidx.core.app.NotificationCompat
import com.loopband.app.LoopBandApp
import com.loopband.app.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Low-battery background BLE keeper modeled after G Band:
 * - Uses Android's connectedDevice foreground service with IMPORTANCE_MIN (silent, zero sound/vibration).
 * - Only starts when runtime BLE permissions are granted and Bluetooth is enabled.
 * - Maintains passive GATT connection and runs a lightweight periodic sync -> Supabase auto-save.
 */
class BandBackgroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var syncLoopJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        if (!LoopBandApp.hasBleConnectPermission(this)) {
            Log.w(TAG, "Missing BLE permissions for connectedDevice FGS; stopping safely")
            stopSelf()
            return
        }

        createSilentChannel()
        val promoted = promoteForeground("Fit Tracker by Zawad", "Maintaining passive E500 link")
        if (!promoted) {
            stopSelf()
            return
        }

        val manager = LoopBandApp.instance.bandManager
        serviceScope.launch {
            manager.state.collectLatest { st ->
                val title = when (st.connectionState) {
                    ConnectionState.CONNECTED -> {
                        val bat = st.batteryPercent?.let { " • $it%" } ?: ""
                        "E500 Connected$bat"
                    }
                    ConnectionState.CONNECTING, ConnectionState.VERIFYING -> "Reconnecting E500..."
                    ConnectionState.DISCONNECTED -> "E500 Standby (tap to connect)"
                }
                val recText = if (st.analytics.today.recoveryPct > 0) {
                    "Recovery ${st.analytics.today.recoveryPct}% • Strain ${st.analytics.today.strainScore}"
                } else {
                    st.syncStatus
                }
                updateNotification(title, recText)
            }
        }

        startAdaptiveSyncLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !LoopBandApp.hasBleConnectPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        val manager = LoopBandApp.instance.bandManager
        if (manager.state.value.connectionState == ConnectionState.DISCONNECTED &&
            LoopBandApp.isBluetoothEnabled(this)
        ) {
            manager.reconnectLastDeviceIfPossible()
        }
        return START_STICKY
    }

    private fun startAdaptiveSyncLoop() {
        syncLoopJob?.cancel()
        syncLoopJob = serviceScope.launch {
            val manager = LoopBandApp.instance.bandManager
            delay(15_000L)
            while (isActive) {
                val cfg = LoopBandApp.instance.supabaseClient.loadBackgroundSyncConfig()
                if (!cfg.enabled || !LoopBandApp.hasBleConnectPermission(this@BandBackgroundService)) {
                    stopSelf()
                    return@launch
                }
                val st = manager.state.value
                if (st.connectionState == ConnectionState.CONNECTED && !st.isSyncing && st.spotCheck.activeType == null) {
                    manager.syncAllToCloud(quiet = true)
                } else if (st.connectionState == ConnectionState.DISCONNECTED &&
                    LoopBandApp.isBluetoothEnabled(this@BandBackgroundService)
                ) {
                    manager.reconnectLastDeviceIfPossible()
                }
                delay(cfg.intervalMinutes * 60_000L)
            }
        }
    }

    private fun createSilentChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val nm = getSystemService(NotificationManager::class.java)
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "E500 Background Sync",
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = "Low-battery passive connection and periodic cloud sync"
                    setShowBadge(false)
                }
                nm?.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pending)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    private fun promoteForeground(title: String, text: String): Boolean {
        return runCatching {
            val notification = buildNotification(title, text)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        }.getOrElse { err ->
            Log.e(TAG, "Failed to promote foreground service safely: ${err.message}")
            false
        }
    }

    private fun updateNotification(title: String, text: String) {
        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, buildNotification(title, text))
        }
    }

    override fun onDestroy() {
        syncLoopJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "BandBackgroundService"
        private const val CHANNEL_ID = "fit_tracker_bg_ble"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.loopband.app.STOP_BG_SERVICE"

        fun startIfEnabled(context: Context) {
            val app = LoopBandApp.instance
            val cfg = app.supabaseClient.loadBackgroundSyncConfig()
            if (!cfg.enabled) return
            val mac = app.supabaseClient.getLastMac()
            if (mac.isBlank()) return
            if (!LoopBandApp.hasBleConnectPermission(context)) return
            if (!LoopBandApp.isBluetoothEnabled(context)) return

            val intent = Intent(context, BandBackgroundService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, BandBackgroundService::class.java))
            }
        }
    }
}
