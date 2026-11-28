package com.vivek.pulsetrade.features.orderbook.presentation

import androidx.compose.runtime.Immutable
import com.vivek.pulsetrade.core.common.AppError
import com.vivek.pulsetrade.core.config.InstrumentCatalog
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.domain.model.CandlePoint
import com.vivek.pulsetrade.domain.model.ChartTimeframe
import com.vivek.pulsetrade.domain.model.OrderBookSnapshot
import com.vivek.pulsetrade.domain.model.OrderPreview
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PaperOrder
import com.vivek.pulsetrade.domain.model.TickerQuote
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class AllocationPreset(val percent: Int) {
    Q25(25),
    H50(50),
    T75(75),
    MAX100(100),
}

object TradeContract {
    sealed interface Intent {
        data class SelectSymbol(val symbol: String) : Intent
        data class SelectTimeframe(val timeframe: ChartTimeframe) : Intent
        data class SetOrderSide(val side: OrderSide) : Intent
        data class UpdateQuantity(val rawQuantity: String) : Intent
        data class ApplyAllocationPercent(val percent: Int) : Intent
        data class FillFromOrderBook(val quantity: Double, val targetSide: OrderSide) : Intent
        data object SubmitOrder : Intent
        data object OnBiometricAuthorized : Intent
        data class OnBiometricDenied(val message: String) : Intent
    }

    @Immutable
    data class State(
        val selectedSymbol: String = InstrumentCatalog.supported.first().symbol,
        val timeframe: ChartTimeframe = ChartTimeframe.M1,
        val quote: TickerQuote? = null,
        val chartPoints: ImmutableList<CandlePoint> = persistentListOf(),
        val orderBook: OrderBookSnapshot? = null,
        val side: OrderSide = OrderSide.BUY,
        val quantityInput: String = AppConstants.Trading.DEFAULT_ORDER_QTY_TEXT,
        val preview: OrderPreview? = null,
        val cashBalanceUsd: Double = 0.0,
        val holdingQuantity: Double = 0.0,
        val biometricRequired: Boolean = true,
        val isSubmitting: Boolean = false,
    )

    sealed interface Effect {
        data class RequestBiometricConfirmation(
            val symbol: String,
            val side: OrderSide,
            val quantity: Double,
        ) : Effect

        data class OrderExecuted(val order: PaperOrder) : Effect
        data class OrderFailed(val error: AppError) : Effect
    }
}
