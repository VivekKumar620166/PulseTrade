package com.vivek.pulsetrade.features.watchlist.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.security.SecurityIntegrityChecker
import com.vivek.pulsetrade.core.utils.extensions.stateInUi
import com.vivek.pulsetrade.domain.model.AlertDirection
import com.vivek.pulsetrade.domain.model.MarketBreadth
import com.vivek.pulsetrade.domain.model.TickerQuote
import com.vivek.pulsetrade.domain.model.WatchlistFilter
import com.vivek.pulsetrade.domain.repository.MarketRepository
import com.vivek.pulsetrade.domain.repository.PriceAlertRepository
import com.vivek.pulsetrade.domain.usecase.EvaluatePriceAlertsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    marketRepository: MarketRepository,
    private val alertRepository: PriceAlertRepository,
    private val evaluateAlerts: EvaluatePriceAlertsUseCase,
    securityChecker: SecurityIntegrityChecker,
    config: PulseTradeConfig,
    dispatchers: DispatcherProvider,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val activeFilter = MutableStateFlow(WatchlistFilter.ALL)
    private val securityPosture = securityChecker.inspect()

    private val _effects = MutableSharedFlow<WatchlistContract.Effect>()
    val effects = _effects.asSharedFlow()

    val state: StateFlow<WatchlistContract.State> = combine(
        searchQuery,
        activeFilter,
        marketRepository.observeWatchlist(),
        marketRepository.observeIsLiveFeed(),
        alertRepository.observeAlerts(),
    ) { query, filter, quotes, isLive, alerts ->
        val quoteMap = quotes.associateBy { it.symbol }
        val newlyTriggered = evaluateAlerts(alerts, quoteMap)
        if (newlyTriggered.isNotEmpty()) {
            alertRepository.markTriggered(newlyTriggered)
        }
        val breadth = computeBreadth(quotes)
        val filtered = applyFilterAndSearch(quotes, filter, query)
        WatchlistContract.State(
            searchQuery = query,
            activeFilter = filter,
            quotes = filtered.toImmutableList(),
            alerts = alerts.toImmutableList(),
            breadth = breadth,
            isLiveFeed = isLive,
            isRootSuspected = securityPosture.hasRiskWarning,
        )
    }
        .flowOn(dispatchers.default)
        .stateInUi(
            scope = viewModelScope,
            initialValue = WatchlistContract.State(isRootSuspected = securityPosture.hasRiskWarning),
            stopTimeoutMs = config.stateSubscriptionTimeoutMs,
        )

    fun onIntent(intent: WatchlistContract.Intent) {
        when (intent) {
            is WatchlistContract.Intent.UpdateSearchQuery -> searchQuery.value = intent.query
            is WatchlistContract.Intent.SetFilter -> activeFilter.value = intent.filter
            is WatchlistContract.Intent.SelectPair -> viewModelScope.launch {
                _effects.emit(WatchlistContract.Effect.NavigateToTrade(intent.symbol))
            }
            is WatchlistContract.Intent.ArmTargetAlert -> viewModelScope.launch {
                alertRepository.armAlert(
                    symbol = intent.symbol,
                    targetPriceUsd = intent.currentPriceUsd * QUICK_ALERT_MULTIPLIER,
                    direction = AlertDirection.ABOVE,
                )
            }
            is WatchlistContract.Intent.DismissAlert -> viewModelScope.launch {
                alertRepository.dismissAlert(intent.alertId)
            }
        }
    }

    private fun computeBreadth(quotes: List<TickerQuote>): MarketBreadth? {
        if (quotes.isEmpty()) return null
        var gainers = 0
        var losers = 0
        var topQuote = quotes.first()
        for (quote in quotes) {
            if (quote.changePercent24h >= 0.0) gainers++ else losers++
            if (quote.changePercent24h > topQuote.changePercent24h) {
                topQuote = quote
            }
        }
        return MarketBreadth(
            gainersCount = gainers,
            losersCount = losers,
            topMoverSymbol = topQuote.baseAsset,
            topMoverChangePct = topQuote.changePercent24h,
        )
    }

    private fun applyFilterAndSearch(
        quotes: List<TickerQuote>,
        filter: WatchlistFilter,
        query: String,
    ): List<TickerQuote> {
        val byFilter = when (filter) {
            WatchlistFilter.ALL -> quotes
            WatchlistFilter.GAINERS -> quotes.filter { it.changePercent24h >= 0.0 }
            WatchlistFilter.LOSERS -> quotes.filter { it.changePercent24h < 0.0 }
            WatchlistFilter.TOP_VOLUME -> quotes.sortedByDescending { it.volume24hUsd }
        }
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return byFilter
        return byFilter.filter {
            it.symbol.lowercase().contains(normalized) ||
                it.displayName.lowercase().contains(normalized)
        }
    }

    private companion object {
        const val QUICK_ALERT_MULTIPLIER = 1.02
    }
}
