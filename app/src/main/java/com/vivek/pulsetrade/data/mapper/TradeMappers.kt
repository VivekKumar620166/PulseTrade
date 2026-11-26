package com.vivek.pulsetrade.data.mapper

import com.vivek.pulsetrade.core.database.entity.HoldingEntity
import com.vivek.pulsetrade.core.database.entity.InstrumentEntity
import com.vivek.pulsetrade.core.database.entity.OrderEntity
import com.vivek.pulsetrade.domain.model.Holding
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PaperOrder
import com.vivek.pulsetrade.domain.model.TickerQuote

fun TickerQuote.toEntity(): InstrumentEntity = InstrumentEntity(
    symbol = symbol,
    displayName = displayName,
    baseAsset = baseAsset,
    priceUsd = priceUsd,
    changePercent24h = changePercent24h,
    volume24hUsd = volume24hUsd,
    high24h = high24h,
    low24h = low24h,
    updatedAtMs = updatedAtMs,
    isLiveFeed = isLiveFeed,
)

fun InstrumentEntity.toDomain(): TickerQuote = TickerQuote(
    symbol = symbol,
    displayName = displayName,
    baseAsset = baseAsset,
    priceUsd = priceUsd,
    changePercent24h = changePercent24h,
    volume24hUsd = volume24hUsd,
    high24h = high24h,
    low24h = low24h,
    updatedAtMs = updatedAtMs,
    isLiveFeed = isLiveFeed,
)

fun HoldingEntity.toDomain(): Holding = Holding(
    symbol = symbol,
    quantity = quantity,
    avgEntryPriceUsd = avgEntryPriceUsd,
    currentPriceUsd = avgEntryPriceUsd,
)

fun OrderEntity.toDomain(): PaperOrder = PaperOrder(
    id = id,
    symbol = symbol,
    side = OrderSide.valueOf(side),
    quantity = quantity,
    executionPriceUsd = executionPriceUsd,
    totalUsd = totalUsd,
    executedAtMs = executedAtMs,
)
