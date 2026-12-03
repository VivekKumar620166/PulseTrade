package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.domain.model.OrderSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculateOrderPreviewUseCaseTest {

    private val config = object : PulseTradeConfig {
        override val binanceWsUrl = "wss://example.com"
        override val coinGeckoBaseUrl = "https://example.com/"
        override val binanceHost = "example.com"
        override val coinGeckoHost = "example.com"
        override val strictCertPinning = false
        override val sessionLockTimeoutMs = 60_000L
        override val chartRingBufferCapacity = 120
        override val chartSeedPoints = 48
        override val initialPaperCashUsd = 100_000.0
        override val orderBookDepthLevels = 8
        override val slipBasisPoints = 10.0
        override val wsReconnectInitialDelayMs = 1_000L
        override val wsReconnectMaxDelayMs = 10_000L
        override val stateSubscriptionTimeoutMs = 5_000L
        override val maxRecentOrders = 50
        override val isDebugBuild = true
    }

    private val useCase = CalculateOrderPreviewUseCase(config)

    @Test
    fun `validates cash and holding affordability accurately`() {
        val affordableBuy = useCase.buildPreview(
            side = OrderSide.BUY,
            quantity = 1.0,
            midPriceUsd = 10_000.0,
            cashBalanceUsd = 12_000.0,
            holdingQty = 0.0,
        )
        assertTrue(affordableBuy.canExecute)
        assertEquals(10_010.0, affordableBuy.estimatedNotionalUsd, 0.01)

        val unaffordableSell = useCase.buildPreview(
            side = OrderSide.SELL,
            quantity = 2.0,
            midPriceUsd = 10_000.0,
            cashBalanceUsd = 50_000.0,
            holdingQty = 0.5,
        )
        assertFalse(unaffordableSell.canExecute)
    }

    @Test
    fun `computes quick allocation quantity with slippage headroom`() {
        val qty50PctBuy = useCase.calculateAllocationQuantity(
            percent = 50,
            side = OrderSide.BUY,
            midPriceUsd = 10_000.0,
            cashBalanceUsd = 20_020.0,
            holdingQty = 0.0,
        )
        // 50% of 20020 = 10010 / 10010 (mid + 10bps) = 1.0
        assertEquals(1.0, qty50PctBuy, 0.0001)

        val qty25PctSell = useCase.calculateAllocationQuantity(
            percent = 25,
            side = OrderSide.SELL,
            midPriceUsd = 10_000.0,
            cashBalanceUsd = 0.0,
            holdingQty = 8.0,
        )
        assertEquals(2.0, qty25PctSell, 0.0001)
    }
}
