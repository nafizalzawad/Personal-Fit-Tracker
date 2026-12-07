package com.loopband.app

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.loopband.app.ble.VeepooProbeManager
import com.loopband.app.cloud.SupabaseClient
import com.veepoo.protocol.VPOperateManager

class LoopBandApp : Application() {
    lateinit var supabaseClient: SupabaseClient
        private set

    lateinit var bandManager: VeepooProbeManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        installCrashRecorder()

        VPOperateManager.getInstance().init(this)
        VPOperateManager.getInstance().setAutoConnectBTBySdk(false)
        supabaseClient = SupabaseClient(this)
        bandManager = VeepooProbeManager(this, supabaseClient)
    }

    private fun installCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val trace = Log.getStackTraceString(throwable)
                getSharedPreferences(CRASH_PREFS, MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CRASH, trace)
                    .commit()
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        private const val CRASH_PREFS = "loopband_crash_prefs"
        private const val KEY_LAST_CRASH = "last_crash_trace"

        lateinit var instance: LoopBandApp
            private set

        fun getLastCrash(context: Context): String? {
            return context.getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_LAST_CRASH, null)
                ?.takeIf { it.isNotBlank() }
        }

        fun clearLastCrash(context: Context) {
            context.getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_CRASH)
                .apply()
        }

        fun hasBleConnectPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            }
        }

        fun isBluetoothEnabled(context: Context): Boolean {
            return runCatching {
                val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                bm?.adapter?.isEnabled == true
            }.getOrDefault(false)
        }
    }
}
