package com.vivek.pulsetrade.domain.usecase

import app.cash.turbine.test
import com.vivek.pulsetrade.domain.model.Holding
import com.vivek.pulsetrade.domain.model.TickerQuote
import com.vivek.pulsetrade.domain.repository.MarketRepository
import com.vivek.pulsetrade.domain.repository.TradeRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObservePortfolioSummaryUseCaseTest {

    @Test
    fun `joins holdings with live quotes in O(n+m) and calculates equity and PnL`() = runTest {
        val marketRepo = mockk<MarketRepository>()
        val tradeRepo = mockk<TradeRepository>()

        every { tradeRepo.observeCashBalanceUsd() } returns flowOf(50_000.0)
        every { tradeRepo.observeHoldings() } returns flowOf(
            listOf(Holding(symbol = "BTC/USDT", quantity = 0.5, avgEntryPriceUsd = 80_000.0, currentPriceUsd = 80_000.0)),
        )
        every { tradeRepo.observeRecentOrders() } returns flowOf(emptyList())
        every { marketRepo.observeWatchlist() } returns flowOf(
            listOf(
                TickerQuote("BTC/USDT", "Bitcoin", "BTC", 90_000.0, 2.5, 1_000_000.0, 91_000.0, 88_000.0, 1L, true),
            ),
        )

        val useCase = ObservePortfolioSummaryUseCase(marketRepo, tradeRepo)
        useCase().test {
            val summary = awaitItem()
            assertEquals(45_000.0, summary.holdingsValueUsd, 0.01) // 0.5 * 90k
            assertEquals(95_000.0, summary.totalEquityUsd, 0.01) // 50k cash + 45k holding
            assertEquals(5_000.0, summary.totalUnrealizedPnlUsd, 0.01) // (90k - 80k) * 0.5
            awaitComplete()
        }
    }
}
