package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.domain.model.Holding
import com.vivek.pulsetrade.domain.model.PortfolioSummary
import com.vivek.pulsetrade.domain.repository.MarketRepository
import com.vivek.pulsetrade.domain.repository.TradeRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class ObservePortfolioSummaryUseCase @Inject constructor(
    private val marketRepository: MarketRepository,
    private val tradeRepository: TradeRepository,
) {
    operator fun invoke(): Flow<PortfolioSummary> = combine(
        tradeRepository.observeCashBalanceUsd(),
        tradeRepository.observeHoldings(),
        tradeRepository.observeRecentOrders(),
        marketRepository.observeWatchlist(),
    ) { cash, holdings, orders, quotes ->
        val priceBySymbol = HashMap<String, Double>(quotes.size * 2)
        for (quote in quotes) {
            priceBySymbol[quote.symbol] = quote.priceUsd
        }

        var holdingsValue = 0.0
        var totalPnl = 0.0
        val enriched = ArrayList<Holding>(holdings.size)

        for (holding in holdings) {
            val markPrice = priceBySymbol[holding.symbol] ?: holding.avgEntryPriceUsd
            val updated = holding.copy(currentPriceUsd = markPrice)
            holdingsValue += updated.marketValueUsd
            totalPnl += updated.unrealizedPnlUsd
            enriched.add(updated)
        }

        PortfolioSummary(
            cashBalanceUsd = cash,
            holdingsValueUsd = holdingsValue,
            totalEquityUsd = cash + holdingsValue,
            totalUnrealizedPnlUsd = totalPnl,
            holdings = enriched.toImmutableList(),
            recentOrders = orders.toImmutableList(),
        )
    }
}
