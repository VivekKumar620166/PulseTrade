package com.vivek.pulsetrade.core.config

import com.vivek.pulsetrade.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

interface PulseTradeConfig {
    val binanceWsUrl: String
    val coinGeckoBaseUrl: String
    val binanceHost: String
    val coinGeckoHost: String
    val strictCertPinning: Boolean
    val sessionLockTimeoutMs: Long
    val chartRingBufferCapacity: Int
    val chartSeedPoints: Int
    val initialPaperCashUsd: Double
    val orderBookDepthLevels: Int
    val slipBasisPoints: Double
    val wsReconnectInitialDelayMs: Long
    val wsReconnectMaxDelayMs: Long
    val stateSubscriptionTimeoutMs: Long
    val maxRecentOrders: Int
    val isDebugBuild: Boolean
}

@Singleton
class BuildConfigPulseTradeConfig @Inject constructor() : PulseTradeConfig {
    override val binanceWsUrl: String get() = BuildConfig.BINANCE_WS_URL
    override val coinGeckoBaseUrl: String get() = BuildConfig.COINGECKO_BASE_URL
    override val binanceHost: String get() = BuildConfig.BINANCE_HOST
    override val coinGeckoHost: String get() = BuildConfig.COINGECKO_HOST
    override val strictCertPinning: Boolean get() = BuildConfig.STRICT_CERT_PINNING
    override val sessionLockTimeoutMs: Long get() = BuildConfig.SESSION_LOCK_TIMEOUT_MS
    override val chartRingBufferCapacity: Int get() = BuildConfig.CHART_RING_BUFFER_CAPACITY
    override val chartSeedPoints: Int get() = BuildConfig.CHART_SEED_POINTS
    override val initialPaperCashUsd: Double get() = BuildConfig.INITIAL_PAPER_CASH_USD
    override val orderBookDepthLevels: Int get() = BuildConfig.ORDER_BOOK_DEPTH_LEVELS
    override val slipBasisPoints: Double get() = BuildConfig.SLIPPAGE_BASIS_POINTS
    override val wsReconnectInitialDelayMs: Long get() = BuildConfig.WS_RECONNECT_INITIAL_MS
    override val wsReconnectMaxDelayMs: Long get() = BuildConfig.WS_RECONNECT_MAX_MS
    override val stateSubscriptionTimeoutMs: Long get() = BuildConfig.STATE_SUBSCRIPTION_TIMEOUT_MS
    override val maxRecentOrders: Int get() = BuildConfig.MAX_RECENT_ORDERS
    override val isDebugBuild: Boolean get() = BuildConfig.DEBUG
}
