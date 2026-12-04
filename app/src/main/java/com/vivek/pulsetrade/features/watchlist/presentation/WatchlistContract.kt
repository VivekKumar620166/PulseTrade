package com.vivek.pulsetrade.features.watchlist.presentation

import androidx.compose.runtime.Immutable
import com.vivek.pulsetrade.domain.model.MarketBreadth
import com.vivek.pulsetrade.domain.model.PriceAlert
import com.vivek.pulsetrade.domain.model.TickerQuote
import com.vivek.pulsetrade.domain.model.WatchlistFilter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

object WatchlistContract {
    sealed interface Intent {
        data class UpdateSearchQuery(val query: String) : Intent
        data class SetFilter(val filter: WatchlistFilter) : Intent
        data class SelectPair(val symbol: String) : Intent
        data class ArmTargetAlert(val symbol: String, val currentPriceUsd: Double) : Intent
        data class DismissAlert(val alertId: String) : Intent
    }

    @Immutable
    data class State(
        val searchQuery: String = "",
        val activeFilter: WatchlistFilter = WatchlistFilter.ALL,
        val quotes: ImmutableList<TickerQuote> = persistentListOf(),
        val alerts: ImmutableList<PriceAlert> = persistentListOf(),
        val breadth: MarketBreadth? = null,
        val isLiveFeed: Boolean = false,
        val isRootSuspected: Boolean = false,
    )

    sealed interface Effect {
        data class NavigateToTrade(val symbol: String) : Effect
    }
}
