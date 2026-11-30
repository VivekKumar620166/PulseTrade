package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PortfolioAnalytics
import com.vivek.pulsetrade.domain.model.PortfolioSummary
import javax.inject.Inject
import kotlin.math.roundToInt

class ComputePortfolioAnalyticsUseCase @Inject constructor() {

    operator fun invoke(summary: PortfolioSummary?): PortfolioAnalytics {
        if (summary == null || summary.totalEquityUsd <= 0.0) {
            return PortfolioAnalytics(
                cashAllocationPercent = 100,
                investedAllocationPercent = 0,
                largestPositionSymbol = "CASH",
                buyOrderCount = 0,
                sellOrderCount = 0,
            )
        }

        val cashPct = ((summary.cashBalanceUsd / summary.totalEquityUsd) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
        val investedPct = 100 - cashPct
        val topHolding = summary.holdings.maxByOrNull { it.marketValueUsd }?.symbol ?: "CASH"

        var buys = 0
        var sells = 0
        for (order in summary.recentOrders) {
            if (order.side == OrderSide.BUY) buys++ else sells++
        }

        return PortfolioAnalytics(
            cashAllocationPercent = cashPct,
            investedAllocationPercent = investedPct,
            largestPositionSymbol = topHolding,
            buyOrderCount = buys,
            sellOrderCount = sells,
        )
    }
}
