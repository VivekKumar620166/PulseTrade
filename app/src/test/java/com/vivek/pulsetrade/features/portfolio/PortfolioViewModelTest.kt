package com.vivek.pulsetrade.features.portfolio

import android.content.Context
import android.content.pm.ApplicationInfo
import app.cash.turbine.test
import com.vivek.pulsetrade.core.common.AppResult
import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.security.SecurityIntegrityChecker
import com.vivek.pulsetrade.domain.model.OrderHistoryFilter
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PaperOrder
import com.vivek.pulsetrade.domain.repository.MarketRepository
import com.vivek.pulsetrade.domain.repository.TradeRepository
import com.vivek.pulsetrade.domain.usecase.ComputePortfolioAnalyticsUseCase
import com.vivek.pulsetrade.domain.usecase.ObservePortfolioSummaryUseCase
import com.vivek.pulsetrade.features.portfolio.presentation.PortfolioContract
import com.vivek.pulsetrade.features.portfolio.presentation.PortfolioViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PortfolioViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val dispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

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
        override val slipBasisPoints = 5.0
        override val wsReconnectInitialDelayMs = 1_000L
        override val wsReconnectMaxDelayMs = 10_000L
        override val stateSubscriptionTimeoutMs = 5_000L
        override val maxRecentOrders = 50
        override val isDebugBuild = true
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `filters order fills by side and emits reset completed effect`() = runTest(testDispatcher) {
        val marketRepo = mockk<MarketRepository>()
        val tradeRepo = mockk<TradeRepository>()
        every { marketRepo.observeWatchlist() } returns flowOf(emptyList())
        every { tradeRepo.observeCashBalanceUsd() } returns flowOf(100_000.0)
        every { tradeRepo.observeHoldings() } returns flowOf(emptyList())
        every { tradeRepo.observeRecentOrders() } returns flowOf(
            listOf(
                PaperOrder("1", "BTC/USDT", OrderSide.BUY, 0.2, 95_000.0, 19_000.0, 1L),
                PaperOrder("2", "ETH/USDT", OrderSide.SELL, 1.0, 3_500.0, 3_500.0, 2L),
            ),
        )
        every { tradeRepo.observePrivacyMask() } returns flowOf(false)
        every { tradeRepo.observeBiometricOrdersEnabled() } returns flowOf(true)
        coEvery { tradeRepo.resetPaperAccount() } returns AppResult.Success(Unit)

        val context = mockk<Context>(relaxed = true)
        every { context.applicationInfo } returns ApplicationInfo()
        val checker = SecurityIntegrityChecker(context)

        val vm = PortfolioViewModel(
            observePortfolioSummary = ObservePortfolioSummaryUseCase(marketRepo, tradeRepo),
            computeAnalytics = ComputePortfolioAnalyticsUseCase(),
            tradeRepository = tradeRepo,
            securityChecker = checker,
            config = config,
            dispatchers = dispatchers,
        )

        vm.state.test {
            skipItems(1)
            val all = awaitItem()
            assertEquals(2, all.filteredOrders.size)

            vm.onIntent(PortfolioContract.Intent.SetOrderFilter(OrderHistoryFilter.SELL_ONLY))
            val sellsOnly = awaitItem()
            assertEquals(1, sellsOnly.filteredOrders.size)
            assertEquals(OrderSide.SELL, sellsOnly.filteredOrders.first().side)
        }

        vm.effects.test {
            vm.onIntent(PortfolioContract.Intent.ResetPaperAccount)
            assertEquals(PortfolioContract.Effect.AccountResetCompleted, awaitItem())
            coVerify(exactly = 1) { tradeRepo.resetPaperAccount() }
        }
    }
}
