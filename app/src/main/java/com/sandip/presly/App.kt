package com.sandip.presly

import android.app.Application
import com.google.android.material.color.DynamicColors
import com.sandip.presly.feature_crash_handler.CrashHandlerConfig
import com.sandip.presly.feature_logs.LoggerProvider
import com.sandip.presly.preference.PreferenceConfig
import com.sandip.presly.feature_rpc_base.AppUtils
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class App: Application() {

    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
        CrashHandlerConfig.apply()
        PreferenceConfig.apply(this)
        LoggerProvider.init()
        AppUtils.init(this)
    }
}