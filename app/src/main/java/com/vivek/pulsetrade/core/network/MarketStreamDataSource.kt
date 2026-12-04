package com.vivek.pulsetrade.core.network

import com.vivek.pulsetrade.domain.model.TickerQuote
import kotlinx.coroutines.flow.Flow

data class StreamBatch(
    val quotes: List<TickerQuote>,
    val isLiveFeed: Boolean,
)

/**
 * Strategy interface for live/simulated market ticker feeds (Open/Closed Principle).
 */
interface MarketStreamDataSource {
    fun streamQuotes(): Flow<StreamBatch>
}
