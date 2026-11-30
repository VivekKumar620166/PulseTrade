package com.vivek.pulsetrade.domain.repository

import com.vivek.pulsetrade.domain.model.CandlePoint
import com.vivek.pulsetrade.domain.model.TickerQuote
import kotlinx.coroutines.flow.Flow

interface MarketRepository {
    fun observeWatchlist(): Flow<List<TickerQuote>>
    fun observeChartSeries(symbol: String): Flow<List<CandlePoint>>
    fun observeIsLiveFeed(): Flow<Boolean>
}
