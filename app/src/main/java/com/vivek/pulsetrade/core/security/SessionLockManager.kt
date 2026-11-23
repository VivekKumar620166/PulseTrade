package com.vivek.pulsetrade.core.security

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionLockManager @Inject constructor(
    private val config: PulseTradeConfig,
    private val clock: MonotonicClock,
) : DefaultLifecycleObserver {

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private var backgroundedAtMs: Long? = null

    override fun onStop(owner: LifecycleOwner) {
        backgroundedAtMs = clock.elapsedRealtimeMs()
    }

    override fun onStart(owner: LifecycleOwner) {
        val stoppedAt = backgroundedAtMs ?: return
        val elapsed = clock.elapsedRealtimeMs() - stoppedAt
        if (elapsed >= config.sessionLockTimeoutMs) {
            _isLocked.value = true
        }
        backgroundedAtMs = null
    }

    fun lockNow() {
        _isLocked.value = true
    }

    fun unlock() {
        backgroundedAtMs = null
        _isLocked.value = false
    }
}

interface MonotonicClock {
    fun elapsedRealtimeMs(): Long
}

@Singleton
class SystemMonotonicClock @Inject constructor() : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = android.os.SystemClock.elapsedRealtime()
}
