package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.domain.model.OrderBookLevel
import com.vivek.pulsetrade.domain.model.OrderBookSnapshot
import kotlinx.collections.immutable.toImmutableList
import javax.inject.Inject
import kotlin.math.abs

class BuildOrderBookUseCase @Inject constructor(
    private val config: PulseTradeConfig,
) {
    operator fun invoke(symbol: String, midPrice: Double): OrderBookSnapshot {
        val levels = config.orderBookDepthLevels
        if (midPrice <= 0.0 || levels <= 0) {
            return OrderBookSnapshot(
                symbol = symbol,
                bids = emptyList<OrderBookLevel>().toImmutableList(),
                asks = emptyList<OrderBookLevel>().toImmutableList(),
                spreadBps = 0.0,
            )
        }

        val stepFraction = AppConstants.Trading.ORDER_BOOK_STEP_FRACTION
        val bids = ArrayList<OrderBookLevel>(levels)
        val asks = ArrayList<OrderBookLevel>(levels)
        val seedHash = abs(symbol.hashCode())

        var maxBidCum = 0.0
        var maxAskCum = 0.0
        val bidCum = DoubleArray(levels)
        val askCum = DoubleArray(levels)

        for (i in 0 until levels) {
            val bidQty = ((seedHash + (i + 1) * BID_SIZE_STRIDE) % SIZE_MODULUS) / SIZE_SCALE + BASE_BID_QTY
            val askQty = ((seedHash + (i + 1) * ASK_SIZE_STRIDE) % SIZE_MODULUS) / SIZE_SCALE + BASE_ASK_QTY
            maxBidCum += bidQty
            maxAskCum += askQty
            bidCum[i] = maxBidCum
            askCum[i] = maxAskCum
        }

        for (i in 0 until levels) {
            val offset = (i + 1) * stepFraction * midPrice
            val levelBidQty = bidCum[i] - if (i == 0) 0.0 else bidCum[i - 1]
            val levelAskQty = askCum[i] - if (i == 0) 0.0 else askCum[i - 1]

            bids.add(
                OrderBookLevel(
                    price = midPrice - offset,
                    quantity = levelBidQty,
                    depthFraction = (bidCum[i] / maxBidCum).toFloat(),
                ),
            )
            asks.add(
                OrderBookLevel(
                    price = midPrice + offset,
                    quantity = levelAskQty,
                    depthFraction = (askCum[i] / maxAskCum).toFloat(),
                ),
            )
        }

        val spreadBps = ((asks.first().price - bids.first().price) / midPrice) * AppConstants.Trading.BPS_DIVISOR

        return OrderBookSnapshot(
            symbol = symbol,
            bids = bids.toImmutableList(),
            asks = asks.toImmutableList(),
            spreadBps = spreadBps,
        )
    }

    private companion object {
        const val BID_SIZE_STRIDE = 37
        const val ASK_SIZE_STRIDE = 53
        const val SIZE_MODULUS = 140
        const val SIZE_SCALE = 10.0
        const val BASE_BID_QTY = 1.2
        const val BASE_ASK_QTY = 1.1
    }
}
