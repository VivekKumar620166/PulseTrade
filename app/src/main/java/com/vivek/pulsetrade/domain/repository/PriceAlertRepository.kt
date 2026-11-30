package com.vivek.pulsetrade.domain.repository

import com.vivek.pulsetrade.domain.model.AlertDirection
import com.vivek.pulsetrade.domain.model.PriceAlert
import kotlinx.coroutines.flow.Flow

interface PriceAlertRepository {
    fun observeAlerts(): Flow<List<PriceAlert>>
    suspend fun armAlert(symbol: String, targetPriceUsd: Double, direction: AlertDirection)
    suspend fun markTriggered(alertIds: Set<String>)
    suspend fun dismissAlert(alertId: String)
}
