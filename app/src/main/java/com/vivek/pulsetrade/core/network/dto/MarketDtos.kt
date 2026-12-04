package com.vivek.pulsetrade.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BinanceCombinedStreamDto(
    @SerialName("stream") val stream: String = "",
    @SerialName("data") val data: BinanceMiniTickerDto? = null,
)

@Serializable
data class BinanceMiniTickerDto(
    @SerialName("s") val symbol: String = "",
    @SerialName("c") val closePrice: String = "0",
    @SerialName("o") val openPrice: String = "0",
    @SerialName("h") val highPrice: String = "0",
    @SerialName("l") val lowPrice: String = "0",
    @SerialName("q") val quoteVolume: String = "0",
    @SerialName("E") val eventTimeMs: Long = 0L,
)

@Serializable
data class CoinGeckoAssetDto(
    @SerialName("usd") val usd: Double = 0.0,
    @SerialName("usd_24h_change") val change24h: Double = 0.0,
    @SerialName("usd_24h_vol") val volume24h: Double = 0.0,
)
