package com.vivek.pulsetrade.features.orderbook

import app.cash.turbine.test
import com.vivek.pulsetrade.core.common.AppError
import com.vivek.pulsetrade.core.common.AppResult
import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.domain.model.CandlePoint
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PaperOrder
import com.vivek.pulsetrade.domain.model.TickerQuote
import com.vivek.pulsetrade.domain.repository.MarketRepository
import com.vivek.pulsetrade.domain.repository.TradeRepository
import com.vivek.pulsetrade.domain.usecase.AggregateCandlesUseCase
import com.vivek.pulsetrade.domain.usecase.BuildOrderBookUseCase
import com.vivek.pulsetrade.domain.usecase.CalculateOrderPreviewUseCase
import com.vivek.pulsetrade.domain.usecase.ExecutePaperOrderUseCase
import com.vivek.pulsetrade.features.orderbook.presentation.TradeContract
import com.vivek.pulsetrade.features.orderbook.presentation.TradeViewModel
import io.mockk.coEvery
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
class TradeViewModelTest {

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
        override val orderBookDepthLevels = 6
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
    fun `emits biometric confirmation effect and executes authorized order`() = runTest(testDispatcher) {
        val marketRepo = mockk<MarketRepository>()
        val tradeRepo = mockk<TradeRepository>()
        every { marketRepo.observeWatchlist() } returns flowOf(
            listOf(TickerQuote("BTC/USDT", "Bitcoin", "BTC", 95_000.0, 1.2, 100.0, 96_000.0, 94_000.0, 1L, true)),
        )
        every { marketRepo.observeChartSeries("BTC/USDT") } returns flowOf(
            listOf(CandlePoint(1L, 94_000.0, 95_500.0, 93_800.0, 95_000.0)),
        )
        every { tradeRepo.observeCashBalanceUsd() } returns flowOf(100_000.0)
        every { tradeRepo.observeHoldings() } returns flowOf(emptyList())
        every { tradeRepo.observeBiometricOrdersEnabled() } returns flowOf(true)
        coEvery { tradeRepo.executePaperOrder(any(), any(), any(), any()) } returns AppResult.Success(
            PaperOrder("ord-1", "BTC/USDT", OrderSide.BUY, 0.05, 95_047.5, 4_752.375, 2L),
        )

        val vm = TradeViewModel(
            marketRepository = marketRepo,
            tradeRepository = tradeRepo,
            buildOrderBook = BuildOrderBookUseCase(config),
            aggregateCandles = AggregateCandlesUseCase(),
            calculateOrderPreview = CalculateOrderPreviewUseCase(config),
            executePaperOrder = ExecutePaperOrderUseCase(tradeRepo, config),
            config = config,
            dispatchers = dispatchers,
        )

        vm.state.test {
            skipItems(1)
            val ready = awaitItem()
            assertEquals("BTC/USDT", ready.selectedSymbol)

            vm.effects.test {
                vm.onIntent(TradeContract.Intent.SubmitOrder)
                val bioEffect = awaitItem() as TradeContract.Effect.RequestBiometricConfirmation
                assertEquals(OrderSide.BUY, bioEffect.side)

                vm.onIntent(TradeContract.Intent.OnBiometricAuthorized)
                val execEffect = awaitItem() as TradeContract.Effect.OrderExecuted
                assertEquals("ord-1", execEffect.order.id)
            }
        }
    }

    @Test
    fun `rejects invalid quantity cleanly via OrderFailed effect`() = runTest(testDispatcher) {
        val marketRepo = mockk<MarketRepository>()
        val tradeRepo = mockk<TradeRepository>()
        every { marketRepo.observeWatchlist() } returns flowOf(emptyList())
        every { marketRepo.observeChartSeries(any()) } returns flowOf(emptyList())
        every { tradeRepo.observeCashBalanceUsd() } returns flowOf(100_000.0)
        every { tradeRepo.observeHoldings() } returns flowOf(emptyList())
        every { tradeRepo.observeBiometricOrdersEnabled() } returns flowOf(false)

        val vm = TradeViewModel(
            marketRepository = marketRepo,
            tradeRepository = tradeRepo,
            buildOrderBook = BuildOrderBookUseCase(config),
            aggregateCandles = AggregateCandlesUseCase(),
            calculateOrderPreview = CalculateOrderPreviewUseCase(config),
            executePaperOrder = ExecutePaperOrderUseCase(tradeRepo, config),
            config = config,
            dispatchers = dispatchers,
        )

        vm.onIntent(TradeContract.Intent.UpdateQuantity("-1"))
        vm.effects.test {
            vm.onIntent(TradeContract.Intent.SubmitOrder)
            val err = awaitItem() as TradeContract.Effect.OrderFailed
            assertEquals(AppError.InvalidOrderQuantity, err.error)
        }
    }
}
