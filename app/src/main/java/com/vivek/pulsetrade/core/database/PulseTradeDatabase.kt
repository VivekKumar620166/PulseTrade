package com.vivek.pulsetrade.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.vivek.pulsetrade.core.database.dao.HoldingDao
import com.vivek.pulsetrade.core.database.dao.InstrumentDao
import com.vivek.pulsetrade.core.database.dao.OrderDao
import com.vivek.pulsetrade.core.database.entity.HoldingEntity
import com.vivek.pulsetrade.core.database.entity.InstrumentEntity
import com.vivek.pulsetrade.core.database.entity.OrderEntity

@Database(
    entities = [
        InstrumentEntity::class,
        HoldingEntity::class,
        OrderEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class PulseTradeDatabase : RoomDatabase() {
    abstract fun instrumentDao(): InstrumentDao
    abstract fun holdingDao(): HoldingDao
    abstract fun orderDao(): OrderDao
}
