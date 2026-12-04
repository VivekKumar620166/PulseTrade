package com.vivek.pulsetrade.domain.model

import kotlinx.collections.immutable.ImmutableList

enum class WatchlistFilter {
    ALL,
    GAINERS,
    LOSERS,
    TOP_VOLUME,
}

enum class ChartTimeframe(val bucketSpan: Int) {
    M1(1),
    M5(2),
    M15(4),
    H1(8),
}

data class MarketBreadth(
    val gainersCount: Int,
    val losersCount: Int,
    val topMoverSymbol: String,
    val topMoverChangePct: Double,
)

data class TickerQuote(
    val symbol: String,
    val displayName: String,
    val baseAsset: String,
    val priceUsd: Double,
    val changePercent24h: Double,
    val volume24hUsd: Double,
    val high24h: Double,
    val low24h: Double,
    val updatedAtMs: Long,
    val isLiveFeed: Boolean,
)

data class CandlePoint(
    val timestampMs: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
)

data class OrderBookLevel(
    val price: Double,
    val quantity: Double,
    val depthFraction: Float,
)

data class OrderBookSnapshot(
    val symbol: String,
    val bids: ImmutableList<OrderBookLevel>,
    val asks: ImmutableList<OrderBookLevel>,
    val spreadBps: Double,
)

enum class OrderSide {
    BUY,
    SELL,
}

data class OrderPreview(
    val estimatedFillPriceUsd: Double,
    val estimatedNotionalUsd: Double,
    val canExecute: Boolean,
)

data class PaperOrder(
    val id: String,
    val symbol: String,
    val side: OrderSide,
    val quantity: Double,
    val executionPriceUsd: Double,
    val totalUsd: Double,
    val executedAtMs: Long,
)

data class Holding(
    val symbol: String,
    val quantity: Double,
    val avgEntryPriceUsd: Double,
    val currentPriceUsd: Double,
) {
    val marketValueUsd: Double get() = quantity * currentPriceUsd
    val unrealizedPnlUsd: Double get() = (currentPriceUsd - avgEntryPriceUsd) * quantity
    val unrealizedPnlPercent: Double
        get() = if (avgEntryPriceUsd > 0.0) {
            ((currentPriceUsd - avgEntryPriceUsd) / avgEntryPriceUsd) * 100.0
        } else {
            0.0
        }
}

data class PortfolioSummary(
    val cashBalanceUsd: Double,
    val holdingsValueUsd: Double,
    val totalEquityUsd: Double,
    val totalUnrealizedPnlUsd: Double,
    val holdings: ImmutableList<Holding>,
    val recentOrders: ImmutableList<PaperOrder>,
)
