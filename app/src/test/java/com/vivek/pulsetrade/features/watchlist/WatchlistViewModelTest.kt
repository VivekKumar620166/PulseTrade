package com.vivek.pulsetrade.features.watchlist

import android.content.Context
import android.content.pm.ApplicationInfo
import app.cash.turbine.test
import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.security.SecurityIntegrityChecker
import com.vivek.pulsetrade.data.datasource.InMemoryPriceAlertLocalDataSource
import com.vivek.pulsetrade.data.repository.PriceAlertRepositoryImpl
import com.vivek.pulsetrade.domain.model.TickerQuote
import com.vivek.pulsetrade.domain.model.WatchlistFilter
import com.vivek.pulsetrade.domain.repository.MarketRepository
import com.vivek.pulsetrade.domain.usecase.EvaluatePriceAlertsUseCase
import com.vivek.pulsetrade.features.watchlist.presentation.WatchlistContract
import com.vivek.pulsetrade.features.watchlist.presentation.WatchlistViewModel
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
class WatchlistViewModelTest {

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
    fun `filters by gainers losers volume, arms alert, and computes breadth`() = runTest(testDispatcher) {
        val marketRepo = mockk<MarketRepository>()
        every { marketRepo.observeWatchlist() } returns flowOf(
            listOf(
                TickerQuote("BTC/USDT", "Bitcoin", "BTC", 95_000.0, 2.5, 500.0, 96_000.0, 94_000.0, 1L, true),
                TickerQuote("ETH/USDT", "Ethereum", "ETH", 3_500.0, -1.2, 900.0, 3_600.0, 3_400.0, 1L, true),
            ),
        )
        every { marketRepo.observeIsLiveFeed() } returns flowOf(true)

        val context = mockk<Context>(relaxed = true)
        every { context.applicationInfo } returns ApplicationInfo()
        val checker = SecurityIntegrityChecker(context)
        val alertRepo = PriceAlertRepositoryImpl(InMemoryPriceAlertLocalDataSource())

        val viewModel = WatchlistViewModel(
            marketRepository = marketRepo,
            alertRepository = alertRepo,
            evaluateAlerts = EvaluatePriceAlertsUseCase(),
            securityChecker = checker,
            config = config,
            dispatchers = dispatchers,
        )

        viewModel.state.test {
            skipItems(1)
            val loaded = awaitItem()
            assertEquals(2, loaded.quotes.size)
            assertEquals(1, loaded.breadth?.gainersCount)
            assertEquals(1, loaded.breadth?.losersCount)
            assertEquals("BTC", loaded.breadth?.topMoverSymbol)

            viewModel.onIntent(WatchlistContract.Intent.SetFilter(WatchlistFilter.LOSERS))
            val losers = awaitItem()
            assertEquals(1, losers.quotes.size)
            assertEquals("ETH/USDT", losers.quotes.first().symbol)

            viewModel.onIntent(WatchlistContract.Intent.SetFilter(WatchlistFilter.TOP_VOLUME))
            val topVol = awaitItem()
            assertEquals("ETH/USDT", topVol.quotes.first().symbol)

            viewModel.onIntent(WatchlistContract.Intent.ArmTargetAlert("BTC/USDT", 95_000.0))
            val withAlert = awaitItem()
            assertEquals(1, withAlert.alerts.size)

            viewModel.onIntent(WatchlistContract.Intent.UpdateSearchQuery("btc"))
            val btcFiltered = awaitItem()
            assertEquals(1, btcFiltered.quotes.size)
            assertEquals("BTC/USDT", btcFiltered.quotes.first().symbol)
        }

        viewModel.effects.test {
            viewModel.onIntent(WatchlistContract.Intent.SelectPair("BTC/USDT"))
            assertEquals(WatchlistContract.Effect.NavigateToTrade("BTC/USDT"), awaitItem())
        }
    }
}
