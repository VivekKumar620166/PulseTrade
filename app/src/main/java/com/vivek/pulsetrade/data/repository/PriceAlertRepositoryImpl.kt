package com.vivek.pulsetrade.data.repository

import com.vivek.pulsetrade.data.datasource.PriceAlertLocalDataSource
import com.vivek.pulsetrade.domain.model.AlertDirection
import com.vivek.pulsetrade.domain.model.PriceAlert
import com.vivek.pulsetrade.domain.repository.PriceAlertRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PriceAlertRepositoryImpl @Inject constructor(
    private val localDataSource: PriceAlertLocalDataSource,
) : PriceAlertRepository {

    override fun observeAlerts(): Flow<List<PriceAlert>> = localDataSource.observeAlerts()

    override suspend fun armAlert(
        symbol: String,
        targetPriceUsd: Double,
        direction: AlertDirection,
    ) {
        if (targetPriceUsd <= 0.0) return
        localDataSource.upsertAlert(symbol, targetPriceUsd, direction)
    }

    override suspend fun markTriggered(alertIds: Set<String>) {
        localDataSource.markTriggered(alertIds)
    }

    override suspend fun dismissAlert(alertId: String) {
        localDataSource.deleteAlert(alertId)
    }
}
