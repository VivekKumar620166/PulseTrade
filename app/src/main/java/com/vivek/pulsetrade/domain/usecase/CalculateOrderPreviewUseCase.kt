package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.domain.model.OrderPreview
import com.vivek.pulsetrade.domain.model.OrderSide
import javax.inject.Inject

class CalculateOrderPreviewUseCase @Inject constructor(
    private val config: PulseTradeConfig,
) {
    fun buildPreview(
        side: OrderSide,
        quantity: Double,
        midPriceUsd: Double,
        cashBalanceUsd: Double,
        holdingQty: Double,
    ): OrderPreview {
        if (midPriceUsd <= 0.0) {
            return OrderPreview(0.0, 0.0, false)
        }

        val slip = config.slipBasisPoints / AppConstants.Trading.BPS_DIVISOR
        val estPrice = when (side) {
            OrderSide.BUY -> midPriceUsd * (1.0 + slip)
            OrderSide.SELL -> midPriceUsd * (1.0 - slip)
        }
        val safeQty = quantity.takeIf { it > 0.0 && it.isFinite() } ?: 0.0
        val total = safeQty * estPrice
        val affordable = when (side) {
            OrderSide.BUY -> safeQty > 0.0 && total <= cashBalanceUsd
            OrderSide.SELL -> safeQty > 0.0 && safeQty <= holdingQty + AppConstants.Database.QUANTITY_EPSILON
        }

        return OrderPreview(
            estimatedFillPriceUsd = estPrice,
            estimatedNotionalUsd = total,
            canExecute = affordable,
        )
    }

    fun calculateAllocationQuantity(
        percent: Int,
        side: OrderSide,
        midPriceUsd: Double,
        cashBalanceUsd: Double,
        holdingQty: Double,
    ): Double {
        if (percent !in 1..100 || midPriceUsd <= 0.0) return 0.0
        val ratio = percent / AppConstants.Trading.PERCENT_MULTIPLIER

        return when (side) {
            OrderSide.BUY -> {
                val slip = config.slipBasisPoints / AppConstants.Trading.BPS_DIVISOR
                val worstFillPrice = midPriceUsd * (1.0 + slip)
                (cashBalanceUsd * ratio) / worstFillPrice
            }
            OrderSide.SELL -> holdingQty * ratio
        }
    }
}
