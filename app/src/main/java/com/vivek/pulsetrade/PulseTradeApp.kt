package com.vivek.pulsetrade

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.vivek.pulsetrade.core.security.SessionLockManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class PulseTradeApp : Application() {

    @Inject
    lateinit var sessionLockManager: SessionLockManager

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(sessionLockManager)
    }
}
