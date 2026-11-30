package com.vivek.pulsetrade.domain.repository

import com.vivek.pulsetrade.core.common.AppResult
import com.vivek.pulsetrade.domain.model.Holding
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PaperOrder
import kotlinx.coroutines.flow.Flow

interface TradeRepository {
    fun observeCashBalanceUsd(): Flow<Double>
    fun observeHoldings(): Flow<List<Holding>>
    fun observeRecentOrders(): Flow<List<PaperOrder>>
    fun observePrivacyMask(): Flow<Boolean>
    fun observeBiometricOrdersEnabled(): Flow<Boolean>

    suspend fun setPrivacyMask(enabled: Boolean)
    suspend fun setBiometricOrdersEnabled(enabled: Boolean)

    suspend fun executePaperOrder(
        symbol: String,
        side: OrderSide,
        quantity: Double,
        quotedPriceUsd: Double,
    ): AppResult<PaperOrder>

    suspend fun resetPaperAccount(): AppResult<Unit>
}
