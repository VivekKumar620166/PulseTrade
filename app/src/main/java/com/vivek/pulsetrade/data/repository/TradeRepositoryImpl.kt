package com.vivek.pulsetrade.data.repository

import androidx.room.withTransaction
import com.vivek.pulsetrade.core.common.AppError
import com.vivek.pulsetrade.core.common.AppResult
import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.database.PulseTradeDatabase
import com.vivek.pulsetrade.core.database.dao.HoldingDao
import com.vivek.pulsetrade.core.database.dao.OrderDao
import com.vivek.pulsetrade.core.database.entity.HoldingEntity
import com.vivek.pulsetrade.core.database.entity.OrderEntity
import com.vivek.pulsetrade.core.security.SecurePreferencesStore
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.data.datasource.TradeLocalDataSource
import com.vivek.pulsetrade.data.mapper.toDomain
import com.vivek.pulsetrade.domain.model.Holding
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PaperOrder
import com.vivek.pulsetrade.domain.repository.TradeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TradeRepositoryImpl @Inject constructor(
    private val database: PulseTradeDatabase,
    private val holdingDao: HoldingDao,
    private val orderDao: OrderDao,
    private val localDataSource: TradeLocalDataSource,
    private val secureStore: SecurePreferencesStore,
    private val config: PulseTradeConfig,
    private val dispatchers: DispatcherProvider,
) : TradeRepository {

    override fun observeCashBalanceUsd(): Flow<Double> = secureStore.encryptedCashUsd

    override fun observeHoldings(): Flow<List<Holding>> =
        localDataSource.observeHoldings()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatchers.io)

    override fun observeRecentOrders(): Flow<List<PaperOrder>> =
        localDataSource.observeRecentOrders(config.maxRecentOrders)
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatchers.io)

    override fun observePrivacyMask(): Flow<Boolean> = secureStore.privacyMaskEnabled

    override fun observeBiometricOrdersEnabled(): Flow<Boolean> = secureStore.biometricOrdersEnabled

    override suspend fun setPrivacyMask(enabled: Boolean) {
        secureStore.setPrivacyMask(enabled)
    }

    override suspend fun setBiometricOrdersEnabled(enabled: Boolean) {
        secureStore.setBiometricOrdersEnabled(enabled)
    }

    override suspend fun executePaperOrder(
        symbol: String,
        side: OrderSide,
        quantity: Double,
        quotedPriceUsd: Double,
    ): AppResult<PaperOrder> = withContext(dispatchers.io) {
        val totalCost = quantity * quotedPriceUsd
        val currentCash = secureStore.readCashBalance()
        val existingHolding = localDataSource.findHolding(symbol)

        when (side) {
            OrderSide.BUY -> if (totalCost > currentCash) {
                return@withContext AppResult.Failure(AppError.InsufficientBalance)
            }
            OrderSide.SELL -> {
                val ownedQty = existingHolding?.quantity ?: 0.0
                if (quantity > ownedQty + AppConstants.Database.QUANTITY_EPSILON) {
                    return@withContext AppResult.Failure(AppError.InsufficientHoldings)
                }
            }
        }

        val orderEntity = OrderEntity(
            id = UUID.randomUUID().toString(),
            symbol = symbol,
            side = side.name,
            quantity = quantity,
            executionPriceUsd = quotedPriceUsd,
            totalUsd = totalCost,
            executedAtMs = System.currentTimeMillis(),
        )

        val updatedCash = if (side == OrderSide.BUY) currentCash - totalCost else currentCash + totalCost
        when (val encWrite = secureStore.writeCashBalance(updatedCash)) {
            is AppResult.Failure -> return@withContext encWrite
            is AppResult.Success -> Unit
        }

        runCatching {
            database.withTransaction {
                orderDao.insert(orderEntity)
                when (side) {
                    OrderSide.BUY -> {
                        val oldQty = existingHolding?.quantity ?: 0.0
                        val oldAvg = existingHolding?.avgEntryPriceUsd ?: 0.0
                        val newQty = oldQty + quantity
                        val newAvg = ((oldQty * oldAvg) + totalCost) / newQty
                        holdingDao.upsert(HoldingEntity(symbol, newQty, newAvg))
                    }
                    OrderSide.SELL -> {
                        val remaining = (existingHolding?.quantity ?: 0.0) - quantity
                        if (remaining <= AppConstants.Database.QUANTITY_EPSILON) {
                            holdingDao.deleteBySymbol(symbol)
                        } else {
                            holdingDao.upsert(
                                HoldingEntity(
                                    symbol = symbol,
                                    quantity = remaining,
                                    avgEntryPriceUsd = existingHolding?.avgEntryPriceUsd ?: quotedPriceUsd,
                                ),
                            )
                        }
                    }
                }
            }
        }.fold(
            onSuccess = { AppResult.Success(orderEntity.toDomain()) },
            onFailure = { err ->
                secureStore.writeCashBalance(currentCash)
                AppResult.Failure(AppError.Storage(err.message ?: "Transaction failed"))
            },
        )
    }

    override suspend fun resetPaperAccount(): AppResult<Unit> = withContext(dispatchers.io) {
        when (val cashReset = secureStore.writeCashBalance(config.initialPaperCashUsd)) {
            is AppResult.Failure -> return@withContext cashReset
            is AppResult.Success -> Unit
        }
        runCatching {
            database.withTransaction {
                orderDao.deleteAll()
                holdingDao.deleteAll()
            }
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { AppResult.Failure(AppError.Storage(it.message ?: "Reset failed")) },
        )
    }
}
