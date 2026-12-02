package com.vivek.pulsetrade.core.security

import androidx.lifecycle.LifecycleOwner
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionLockManagerTest {

    private class FakeClock(var nowMs: Long = 1_000L) : MonotonicClock {
        override fun elapsedRealtimeMs(): Long = nowMs
    }

    private fun testConfig(timeoutMs: Long): PulseTradeConfig = object : PulseTradeConfig {
        override val binanceWsUrl = "wss://example.com"
        override val coinGeckoBaseUrl = "https://example.com/"
        override val binanceHost = "example.com"
        override val coinGeckoHost = "example.com"
        override val strictCertPinning = true
        override val sessionLockTimeoutMs = timeoutMs
        override val chartRingBufferCapacity = 60
        override val chartSeedPoints = 20
        override val initialPaperCashUsd = 100_000.0
        override val orderBookDepthLevels = 6
        override val slipBasisPoints = 5.0
        override val wsReconnectInitialDelayMs = 1_000L
        override val wsReconnectMaxDelayMs = 10_000L
        override val stateSubscriptionTimeoutMs = 5_000L
        override val maxRecentOrders = 50
        override val isDebugBuild = false
    }

    @Test
    fun `stays unlocked before timeout and locks when elapsed exceeds timeout`() {
        val clock = FakeClock(10_000L)
        val manager = SessionLockManager(testConfig(timeoutMs = 30_000L), clock)
        val owner = mockk<LifecycleOwner>(relaxed = true)

        manager.onStop(owner)
        clock.nowMs = 25_000L
        manager.onStart(owner)
        assertFalse(manager.isLocked.value)

        manager.onStop(owner)
        clock.nowMs = 60_000L
        manager.onStart(owner)
        assertTrue(manager.isLocked.value)

        manager.unlock()
        assertFalse(manager.isLocked.value)
    }
}
