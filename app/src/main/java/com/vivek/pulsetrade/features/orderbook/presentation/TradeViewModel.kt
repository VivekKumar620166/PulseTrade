package com.vivek.pulsetrade.features.orderbook.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.pulsetrade.core.common.AppError
import com.vivek.pulsetrade.core.common.AppResult
import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.InstrumentCatalog
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.core.utils.extensions.stateInUi
import com.vivek.pulsetrade.core.utils.formatter.AppFormatters
import com.vivek.pulsetrade.domain.model.ChartTimeframe
import com.vivek.pulsetrade.domain.model.Holding
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.repository.MarketRepository
import com.vivek.pulsetrade.domain.repository.TradeRepository
import com.vivek.pulsetrade.domain.usecase.AggregateCandlesUseCase
import com.vivek.pulsetrade.domain.usecase.BuildOrderBookUseCase
import com.vivek.pulsetrade.domain.usecase.CalculateOrderPreviewUseCase
import com.vivek.pulsetrade.domain.usecase.ExecutePaperOrderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TradeViewModel @Inject constructor(
    private val marketRepository: MarketRepository,
    private val tradeRepository: TradeRepository,
    private val buildOrderBook: BuildOrderBookUseCase,
    private val aggregateCandles: AggregateCandlesUseCase,
    private val calculateOrderPreview: CalculateOrderPreviewUseCase,
    private val executePaperOrder: ExecutePaperOrderUseCase,
    config: PulseTradeConfig,
    dispatchers: DispatcherProvider,
) : ViewModel() {

    private val selectedSymbol = MutableStateFlow(InstrumentCatalog.supported.first().symbol)
    private val selectedTimeframe = MutableStateFlow(ChartTimeframe.M1)
    private val orderSide = MutableStateFlow(OrderSide.BUY)
    private val quantityInput = MutableStateFlow(AppConstants.Trading.DEFAULT_ORDER_QTY_TEXT)
    private val isSubmitting = MutableStateFlow(false)

    private val _effects = MutableSharedFlow<TradeContract.Effect>()
    val effects = _effects.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val chartFlow = selectedSymbol.flatMapLatest { symbol ->
        marketRepository.observeChartSeries(symbol)
    }

    private data class FormInputs(
        val cash: Double,
        val holdingQty: Double,
        val biometricEnabled: Boolean,
        val side: OrderSide,
        val qtyText: String,
        val submitting: Boolean,
        val timeframe: ChartTimeframe,
    )

    private val formFlow = combine(
        selectedSymbol,
        tradeRepository.observeCashBalanceUsd(),
        tradeRepository.observeHoldings(),
        tradeRepository.observeBiometricOrdersEnabled(),
        orderSide,
        quantityInput,
        isSubmitting,
        selectedTimeframe,
    ) { values ->
        val sym = values[0] as String
        val cash = values[1] as Double
        @Suppress("UNCHECKED_CAST")
        val holdings = values[2] as List<Holding>
        val bio = values[3] as Boolean
        val side = values[4] as OrderSide
        val qtyText = values[5] as String
        val submitting = values[6] as Boolean
        val timeframe = values[7] as ChartTimeframe
        val holdingQty = holdings.firstOrNull { it.symbol == sym }?.quantity ?: 0.0
        FormInputs(cash, holdingQty, bio, side, qtyText, submitting, timeframe)
    }

    val state: StateFlow<TradeContract.State> = combine(
        selectedSymbol,
        marketRepository.observeWatchlist(),
        chartFlow,
        formFlow,
    ) { symbol, quotes, rawChart, form ->
        val quote = quotes.firstOrNull { it.symbol == symbol }
        val aggregatedChart = aggregateCandles(rawChart, form.timeframe)
        val book = quote?.let { buildOrderBook(symbol, it.priceUsd) }
        val parsedQty = form.qtyText.toDoubleOrNull() ?: 0.0
        val preview = quote?.let {
            calculateOrderPreview.buildPreview(
                side = form.side,
                quantity = parsedQty,
                midPriceUsd = it.priceUsd,
                cashBalanceUsd = form.cash,
                holdingQty = form.holdingQty,
            )
        }

        TradeContract.State(
            selectedSymbol = symbol,
            timeframe = form.timeframe,
            quote = quote,
            chartPoints = aggregatedChart,
            orderBook = book,
            side = form.side,
            quantityInput = form.qtyText,
            preview = preview,
            cashBalanceUsd = form.cash,
            holdingQuantity = form.holdingQty,
            biometricRequired = form.biometricEnabled,
            isSubmitting = form.submitting,
        )
    }
        .flowOn(dispatchers.default)
        .stateInUi(
            scope = viewModelScope,
            initialValue = TradeContract.State(),
            stopTimeoutMs = config.stateSubscriptionTimeoutMs,
        )

    fun onIntent(intent: TradeContract.Intent) {
        when (intent) {
            is TradeContract.Intent.SelectSymbol -> selectedSymbol.value = intent.symbol
            is TradeContract.Intent.SelectTimeframe -> selectedTimeframe.value = intent.timeframe
            is TradeContract.Intent.SetOrderSide -> orderSide.value = intent.side
            is TradeContract.Intent.UpdateQuantity -> quantityInput.value = intent.rawQuantity
            is TradeContract.Intent.ApplyAllocationPercent -> applyPercent(intent.percent)
            is TradeContract.Intent.FillFromOrderBook -> {
                orderSide.value = intent.targetSide
                quantityInput.value = AppFormatters.formatQuantity(intent.quantity)
            }
            TradeContract.Intent.SubmitOrder -> handleSubmitRequest()
            TradeContract.Intent.OnBiometricAuthorized -> executeConfirmedOrder()
            is TradeContract.Intent.OnBiometricDenied -> viewModelScope.launch {
                _effects.emit(TradeContract.Effect.OrderFailed(AppError.SecurityBlocked(intent.message)))
            }
        }
    }

    private fun applyPercent(percent: Int) {
        val current = state.value
        val midPrice = current.quote?.priceUsd ?: return
        val computedQty = calculateOrderPreview.calculateAllocationQuantity(
            percent = percent,
            side = current.side,
            midPriceUsd = midPrice,
            cashBalanceUsd = current.cashBalanceUsd,
            holdingQty = current.holdingQuantity,
        )
        quantityInput.value = AppFormatters.formatQuantity(computedQty)
    }

    private fun handleSubmitRequest() {
        val qty = quantityInput.value.toDoubleOrNull()
        if (qty == null || qty <= 0.0 || !qty.isFinite()) {
            viewModelScope.launch {
                _effects.emit(TradeContract.Effect.OrderFailed(AppError.InvalidOrderQuantity))
            }
            return
        }

        if (state.value.biometricRequired) {
            viewModelScope.launch {
                _effects.emit(
                    TradeContract.Effect.RequestBiometricConfirmation(
                        symbol = selectedSymbol.value,
                        side = orderSide.value,
                        quantity = qty,
                    ),
                )
            }
        } else {
            executeConfirmedOrder()
        }
    }

    private fun executeConfirmedOrder() {
        val current = state.value
        val quote = current.quote ?: return
        val qty = current.quantityInput.toDoubleOrNull() ?: return
        if (isSubmitting.value) return

        viewModelScope.launch {
            isSubmitting.value = true
            try {
                when (val result = executePaperOrder(current.selectedSymbol, current.side, qty, quote.priceUsd)) {
                    is AppResult.Success -> _effects.emit(TradeContract.Effect.OrderExecuted(result.data))
                    is AppResult.Failure -> _effects.emit(TradeContract.Effect.OrderFailed(result.error))
                }
            } finally {
                isSubmitting.value = false
            }
        }
    }
}
