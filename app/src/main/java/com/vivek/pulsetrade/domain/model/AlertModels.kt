package com.vivek.pulsetrade.domain.model

enum class AlertDirection {
    ABOVE,
    BELOW,
}

data class PriceAlert(
    val id: String,
    val symbol: String,
    val targetPriceUsd: Double,
    val direction: AlertDirection,
    val isTriggered: Boolean,
    val createdAtMs: Long,
)

enum class OrderHistoryFilter {
    ALL,
    BUY_ONLY,
    SELL_ONLY,
}

data class PortfolioAnalytics(
    val cashAllocationPercent: Int,
    val investedAllocationPercent: Int,
    val largestPositionSymbol: String,
    val buyOrderCount: Int,
    val sellOrderCount: Int,
)
