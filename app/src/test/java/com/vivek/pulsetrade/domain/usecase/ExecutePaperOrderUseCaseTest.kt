package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.core.common.AppError
import com.vivek.pulsetrade.core.common.AppResult
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PaperOrder
import com.vivek.pulsetrade.domain.repository.TradeRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExecutePaperOrderUseCaseTest {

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

    @Test
    fun `rejects non-positive quantity before calling repository`() = runTest {
        val repo = mockk<TradeRepository>()
        val useCase = ExecutePaperOrderUseCase(repo, config)

        val result = useCase("BTC/USDT", OrderSide.BUY, 0.0, 90_000.0)

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.InvalidOrderQuantity, (result as AppResult.Failure).error)
        coVerify(exactly = 0) { repo.executePaperOrder(any(), any(), any(), any()) }
    }

    @Test
    fun `applies deterministic slippage for BUY and SELL`() = runTest {
        val repo = mockk<TradeRepository>()
        val expectedBuyPrice = 10_000.0 * 1.001
        val expectedSellPrice = 10_000.0 * 0.999

        coEvery {
            repo.executePaperOrder("ETH/USDT", OrderSide.BUY, 2.0, expectedBuyPrice)
        } returns AppResult.Success(
            PaperOrder("1", "ETH/USDT", OrderSide.BUY, 2.0, expectedBuyPrice, expectedBuyPrice * 2.0, 1L),
        )
        coEvery {
            repo.executePaperOrder("ETH/USDT", OrderSide.SELL, 1.0, expectedSellPrice)
        } returns AppResult.Success(
            PaperOrder("2", "ETH/USDT", OrderSide.SELL, 1.0, expectedSellPrice, expectedSellPrice, 2L),
        )

        val useCase = ExecutePaperOrderUseCase(repo, config)
        val buyResult = useCase("ETH/USDT", OrderSide.BUY, 2.0, 10_000.0)
        val sellResult = useCase("ETH/USDT", OrderSide.SELL, 1.0, 10_000.0)

        assertTrue(buyResult is AppResult.Success)
        assertTrue(sellResult is AppResult.Success)
        assertEquals(expectedBuyPrice, (buyResult as AppResult.Success).data.executionPriceUsd, 0.0001)
        assertEquals(expectedSellPrice, (sellResult as AppResult.Success).data.executionPriceUsd, 0.0001)
    }
}
