package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.core.config.PulseTradeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildOrderBookUseCaseTest {

    private fun testConfig(levels: Int): PulseTradeConfig = object : PulseTradeConfig {
        override val binanceWsUrl = "wss://example.com"
        override val coinGeckoBaseUrl = "https://example.com/"
        override val binanceHost = "example.com"
        override val coinGeckoHost = "example.com"
        override val strictCertPinning = false
        override val sessionLockTimeoutMs = 60_000L
        override val chartRingBufferCapacity = 120
        override val chartSeedPoints = 48
        override val initialPaperCashUsd = 100_000.0
        override val orderBookDepthLevels = levels
        override val slipBasisPoints = 5.0
        override val wsReconnectInitialDelayMs = 1_000L
        override val wsReconnectMaxDelayMs = 10_000L
        override val stateSubscriptionTimeoutMs = 5_000L
        override val maxRecentOrders = 50
        override val isDebugBuild = true
    }

    @Test
    fun `builds symmetric bid and ask levels around mid price`() {
        val useCase = BuildOrderBookUseCase(testConfig(levels = 8))
        val snapshot = useCase("BTC/USDT", 95_000.0)

        assertEquals(8, snapshot.bids.size)
        assertEquals(8, snapshot.asks.size)
        assertTrue(snapshot.bids.first().price < 95_000.0)
        assertTrue(snapshot.asks.first().price > 95_000.0)
        assertTrue(snapshot.spreadBps > 0.0)
    }

    @Test
    fun `handles zero mid price gracefully`() {
        val useCase = BuildOrderBookUseCase(testConfig(levels = 8))
        val snapshot = useCase("BTC/USDT", 0.0)

        assertTrue(snapshot.bids.isEmpty())
        assertTrue(snapshot.asks.isEmpty())
        assertEquals(0.0, snapshot.spreadBps, 0.0)
    }
}
