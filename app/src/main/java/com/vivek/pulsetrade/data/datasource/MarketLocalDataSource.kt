package com.vivek.pulsetrade.data.datasource

import com.vivek.pulsetrade.core.database.dao.InstrumentDao
import com.vivek.pulsetrade.core.database.entity.InstrumentEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface MarketLocalDataSource {
    fun observeInstruments(): Flow<List<InstrumentEntity>>
    suspend fun saveInstruments(items: List<InstrumentEntity>)
}

@Singleton
class RoomMarketLocalDataSource @Inject constructor(
    private val instrumentDao: InstrumentDao,
) : MarketLocalDataSource {
    override fun observeInstruments(): Flow<List<InstrumentEntity>> = instrumentDao.observeAll()

    override suspend fun saveInstruments(items: List<InstrumentEntity>) {
        instrumentDao.upsertAll(items)
    }
}
