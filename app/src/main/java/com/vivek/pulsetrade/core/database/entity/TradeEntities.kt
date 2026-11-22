package com.vivek.pulsetrade.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "instruments")
data class InstrumentEntity(
    @PrimaryKey val symbol: String,
    val displayName: String,
    val baseAsset: String,
    val priceUsd: Double,
    val changePercent24h: Double,
    val volume24hUsd: Double,
    val high24h: Double,
    val low24h: Double,
    val updatedAtMs: Long,
    val isLiveFeed: Boolean,
)

@Entity(tableName = "holdings")
data class HoldingEntity(
    @PrimaryKey val symbol: String,
    val quantity: Double,
    val avgEntryPriceUsd: Double,
)

@Entity(
    tableName = "orders",
    indices = [
        Index(value = ["symbol", "executedAtMs"]),
        Index(value = ["executedAtMs"]),
    ],
)
data class OrderEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val side: String,
    val quantity: Double,
    val executionPriceUsd: Double,
    val totalUsd: Double,
    val executedAtMs: Long,
)
