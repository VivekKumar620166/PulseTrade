package com.vivek.pulsetrade.core.config

data class InstrumentSpec(
    val symbol: String,
    val baseAsset: String,
    val displayName: String,
    val binanceStreamSymbol: String,
    val coinGeckoId: String,
    val seedPriceUsd: Double,
)

/**
 * Single source of truth for supported FinTech trading pairs across network, DB, and simulator.
 */
object InstrumentCatalog {
    val supported: List<InstrumentSpec> = listOf(
        InstrumentSpec("BTC/USDT", "BTC", "Bitcoin", "BTCUSDT", "bitcoin", 96_420.0),
        InstrumentSpec("ETH/USDT", "ETH", "Ethereum", "ETHUSDT", "ethereum", 3_480.0),
        InstrumentSpec("SOL/USDT", "SOL", "Solana", "SOLUSDT", "solana", 224.5),
        InstrumentSpec("BNB/USDT", "BNB", "BNB Chain", "BNBUSDT", "binancecoin", 648.0),
        InstrumentSpec("XRP/USDT", "XRP", "Ripple", "XRPUSDT", "ripple", 2.18),
        InstrumentSpec("ADA/USDT", "ADA", "Cardano", "ADAUSDT", "cardano", 1.04),
        InstrumentSpec("AVAX/USDT", "AVAX", "Avalanche", "AVAXUSDT", "avalanche-2", 44.8),
        InstrumentSpec("LINK/USDT", "LINK", "Chainlink", "LINKUSDT", "chainlink", 21.4),
    )

    val byBinanceSymbol: Map<String, InstrumentSpec> =
        supported.associateBy { it.binanceStreamSymbol }

    val bySymbol: Map<String, InstrumentSpec> =
        supported.associateBy { it.symbol }

    val coinGeckoIdsParam: String =
        supported.joinToString(separator = ",") { it.coinGeckoId }
}
