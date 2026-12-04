package com.vivek.pulsetrade.features.portfolio.presentation

import androidx.compose.runtime.Immutable
import com.vivek.pulsetrade.domain.model.OrderHistoryFilter
import com.vivek.pulsetrade.domain.model.PaperOrder
import com.vivek.pulsetrade.domain.model.PortfolioAnalytics
import com.vivek.pulsetrade.domain.model.PortfolioSummary
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

object PortfolioContract {
    sealed interface Intent {
        data object TogglePrivacyMask : Intent
        data class SetBiometricOrders(val enabled: Boolean) : Intent
        data class SetOrderFilter(val filter: OrderHistoryFilter) : Intent
        data object ResetPaperAccount : Intent
        data class CopyOrderReference(val orderId: String) : Intent
    }

    @Immutable
    data class State(
        val summary: PortfolioSummary? = null,
        val analytics: PortfolioAnalytics? = null,
        val orderFilter: OrderHistoryFilter = OrderHistoryFilter.ALL,
        val filteredOrders: ImmutableList<PaperOrder> = persistentListOf(),
        val isPrivacyMasked: Boolean = false,
        val biometricOrdersEnabled: Boolean = true,
        val isRootSuspected: Boolean = false,
    )

    sealed interface Effect {
        data class CopyOrderIdSensitive(val orderId: String) : Effect
        data object AccountResetCompleted : Effect
    }
}
