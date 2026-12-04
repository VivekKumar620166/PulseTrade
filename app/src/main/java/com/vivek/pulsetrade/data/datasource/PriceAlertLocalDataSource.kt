package com.vivek.pulsetrade.data.datasource

import com.vivek.pulsetrade.domain.model.AlertDirection
import com.vivek.pulsetrade.domain.model.PriceAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface PriceAlertLocalDataSource {
    fun observeAlerts(): Flow<List<PriceAlert>>
    suspend fun upsertAlert(symbol: String, targetPriceUsd: Double, direction: AlertDirection)
    suspend fun markTriggered(alertIds: Set<String>)
    suspend fun deleteAlert(alertId: String)
}

@Singleton
class InMemoryPriceAlertLocalDataSource @Inject constructor() : PriceAlertLocalDataSource {

    private val _alerts = MutableStateFlow<List<PriceAlert>>(emptyList())

    override fun observeAlerts(): Flow<List<PriceAlert>> = _alerts.asStateFlow()

    override suspend fun upsertAlert(
        symbol: String,
        targetPriceUsd: Double,
        direction: AlertDirection,
    ) {
        val alert = PriceAlert(
            id = UUID.randomUUID().toString(),
            symbol = symbol,
            targetPriceUsd = targetPriceUsd,
            direction = direction,
            isTriggered = false,
            createdAtMs = System.currentTimeMillis(),
        )
        _alerts.update { listOf(alert) + it }
    }

    override suspend fun markTriggered(alertIds: Set<String>) {
        if (alertIds.isEmpty()) return
        _alerts.update { current ->
            current.map { item ->
                if (item.id in alertIds) item.copy(isTriggered = true) else item
            }
        }
    }

    override suspend fun deleteAlert(alertId: String) {
        _alerts.update { current -> current.filterNot { it.id == alertId } }
    }
}
