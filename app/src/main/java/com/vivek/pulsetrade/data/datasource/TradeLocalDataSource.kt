package com.vivek.pulsetrade.data.datasource

import com.vivek.pulsetrade.core.database.dao.HoldingDao
import com.vivek.pulsetrade.core.database.dao.OrderDao
import com.vivek.pulsetrade.core.database.entity.HoldingEntity
import com.vivek.pulsetrade.core.database.entity.OrderEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface TradeLocalDataSource {
    fun observeHoldings(): Flow<List<HoldingEntity>>
    fun observeRecentOrders(limit: Int): Flow<List<OrderEntity>>
    suspend fun findHolding(symbol: String): HoldingEntity?
}

@Singleton
class RoomTradeLocalDataSource @Inject constructor(
    private val holdingDao: HoldingDao,
    private val orderDao: OrderDao,
) : TradeLocalDataSource {
    override fun observeHoldings(): Flow<List<HoldingEntity>> = holdingDao.observeAll()

    override fun observeRecentOrders(limit: Int): Flow<List<OrderEntity>> = orderDao.observeRecent(limit)

    override suspend fun findHolding(symbol: String): HoldingEntity? = holdingDao.getBySymbol(symbol)
}
