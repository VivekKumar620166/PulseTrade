package com.vivek.pulsetrade.features.portfolio.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.pulsetrade.core.common.AppResult
import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.security.SecurityIntegrityChecker
import com.vivek.pulsetrade.core.utils.extensions.stateInUi
import com.vivek.pulsetrade.domain.model.OrderHistoryFilter
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.repository.TradeRepository
import com.vivek.pulsetrade.domain.usecase.ComputePortfolioAnalyticsUseCase
import com.vivek.pulsetrade.domain.usecase.ObservePortfolioSummaryUseCase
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
class PortfolioViewModel @Inject constructor(
    observePortfolioSummary: ObservePortfolioSummaryUseCase,
    private val computeAnalytics: ComputePortfolioAnalyticsUseCase,
    private val tradeRepository: TradeRepository,
    securityChecker: SecurityIntegrityChecker,
    config: PulseTradeConfig,
    dispatchers: DispatcherProvider,
) : ViewModel() {

    private val posture = securityChecker.inspect()
    private val orderFilter = MutableStateFlow(OrderHistoryFilter.ALL)
    private val _effects = MutableSharedFlow<PortfolioContract.Effect>()
    val effects = _effects.asSharedFlow()

    val state: StateFlow<PortfolioContract.State> = combine(
        observePortfolioSummary(),
        orderFilter,
        tradeRepository.observePrivacyMask(),
        tradeRepository.observeBiometricOrdersEnabled(),
    ) { summary, filter, masked, biometric ->
        val analytics = computeAnalytics(summary)
        val orders = summary.recentOrders.filter { order ->
            when (filter) {
                OrderHistoryFilter.ALL -> true
                OrderHistoryFilter.BUY_ONLY -> order.side == OrderSide.BUY
                OrderHistoryFilter.SELL_ONLY -> order.side == OrderSide.SELL
            }
        }
        PortfolioContract.State(
            summary = summary,
            analytics = analytics,
            orderFilter = filter,
            filteredOrders = orders.toImmutableList(),
            isPrivacyMasked = masked,
            biometricOrdersEnabled = biometric,
            isRootSuspected = posture.hasRiskWarning,
        )
    }
        .flowOn(dispatchers.default)
        .stateInUi(
            scope = viewModelScope,
            initialValue = PortfolioContract.State(isRootSuspected = posture.hasRiskWarning),
            stopTimeoutMs = config.stateSubscriptionTimeoutMs,
        )

    fun onIntent(intent: PortfolioContract.Intent) {
        when (intent) {
            PortfolioContract.Intent.TogglePrivacyMask -> viewModelScope.launch {
                tradeRepository.setPrivacyMask(!state.value.isPrivacyMasked)
            }
            is PortfolioContract.Intent.SetBiometricOrders -> viewModelScope.launch {
                tradeRepository.setBiometricOrdersEnabled(intent.enabled)
            }
            is PortfolioContract.Intent.SetOrderFilter -> {
                orderFilter.value = intent.filter
            }
            PortfolioContract.Intent.ResetPaperAccount -> viewModelScope.launch {
                if (tradeRepository.resetPaperAccount() is AppResult.Success) {
                    _effects.emit(PortfolioContract.Effect.AccountResetCompleted)
                }
            }
            is PortfolioContract.Intent.CopyOrderReference -> viewModelScope.launch {
                _effects.emit(PortfolioContract.Effect.CopyOrderIdSensitive(intent.orderId))
            }
        }
    }
}
