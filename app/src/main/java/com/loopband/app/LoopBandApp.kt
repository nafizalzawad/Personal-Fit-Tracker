package com.loopband.app

import android.app.Application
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
        VPOperateManager.getInstance().init(this)
        VPOperateManager.getInstance().setAutoConnectBTBySdk(true)
        supabaseClient = SupabaseClient(this)
        bandManager = VeepooProbeManager(this, supabaseClient)
    }

    companion object {
        lateinit var instance: LoopBandApp
            private set
    }
}
