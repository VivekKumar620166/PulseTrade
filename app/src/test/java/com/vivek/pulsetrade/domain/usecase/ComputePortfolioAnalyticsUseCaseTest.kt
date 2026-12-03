package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.domain.model.Holding
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PaperOrder
import com.vivek.pulsetrade.domain.model.PortfolioSummary
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Test

class ComputePortfolioAnalyticsUseCaseTest {

    private val useCase = ComputePortfolioAnalyticsUseCase()

    @Test
    fun `calculates cash allocation, top holding, and buy sell trade counts`() {
        val summary = PortfolioSummary(
            cashBalanceUsd = 60_000.0,
            holdingsValueUsd = 40_000.0,
            totalEquityUsd = 100_000.0,
            totalUnrealizedPnlUsd = 2_400.0,
            holdings = persistentListOf(
                Holding("BTC/USDT", 0.3, 85_000.0, 90_000.0),
                Holding("ETH/USDT", 4.0, 3_100.0, 3_250.0),
            ),
            recentOrders = persistentListOf(
                PaperOrder("1", "BTC/USDT", OrderSide.BUY, 0.3, 85_000.0, 25_500.0, 1L),
                PaperOrder("2", "ETH/USDT", OrderSide.BUY, 4.0, 3_100.0, 12_400.0, 2L),
                PaperOrder("3", "ETH/USDT", OrderSide.SELL, 1.0, 3_250.0, 3_250.0, 3L),
            ),
        )

        val analytics = useCase(summary)
        assertEquals(60, analytics.cashAllocationPercent)
        assertEquals(40, analytics.investedAllocationPercent)
        assertEquals("BTC/USDT", analytics.largestPositionSymbol)
        assertEquals(2, analytics.buyOrderCount)
        assertEquals(1, analytics.sellOrderCount)
    }
}
