package com.vivek.pulsetrade.core.network

import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.InstrumentCatalog
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.network.dto.BinanceCombinedStreamDto
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.domain.model.TickerQuote
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.random.Random

@Singleton
class LiveMarketStreamDataSource @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val coinGeckoApi: CoinGeckoApiService,
    private val config: PulseTradeConfig,
    private val json: Json,
    private val dispatchers: DispatcherProvider,
    private val simulator: SimulatedMarketStream,
) : MarketStreamDataSource {

    override fun streamQuotes(): Flow<StreamBatch> = flow {
        val restInitial = runCatching { fetchCoinGeckoBaseline() }.getOrNull()
        if (!restInitial.isNullOrEmpty()) {
            emit(StreamBatch(quotes = restInitial, isLiveFeed = true))
        }

        var attempt = 0
        while (currentCoroutineContext().isActive) {
            var receivedLiveTick = false
            runCatching {
                openWebSocketStream().collect { batch ->
                    receivedLiveTick = true
                    attempt = 0
                    emit(batch)
                }
            }
            if (!receivedLiveTick) {
                emitAll(simulator.streamOnceWithFallbackWindow())
            }
            attempt++
            val backoff = min(
                config.wsReconnectInitialDelayMs * (1L shl min(attempt, AppConstants.Network.MAX_RECONNECT_EXPONENT)),
                config.wsReconnectMaxDelayMs,
            )
            delay(backoff)
        }
    }.flowOn(dispatchers.io)

    private suspend fun fetchCoinGeckoBaseline(): List<TickerQuote> {
        val response = coinGeckoApi.fetchSimplePrices(ids = InstrumentCatalog.coinGeckoIdsParam)
        val now = System.currentTimeMillis()
        return InstrumentCatalog.supported.mapNotNull { spec ->
            val dto = response[spec.coinGeckoId] ?: return@mapNotNull null
            if (dto.usd <= 0.0) return@mapNotNull null
            TickerQuote(
                symbol = spec.symbol,
                displayName = spec.displayName,
                baseAsset = spec.baseAsset,
                priceUsd = dto.usd,
                changePercent24h = dto.change24h,
                volume24hUsd = dto.volume24h,
                high24h = dto.usd * (1.0 + FALLBACK_HIGH_LOW_SPREAD),
                low24h = dto.usd * (1.0 - FALLBACK_HIGH_LOW_SPREAD),
                updatedAtMs = now,
                isLiveFeed = true,
            )
        }
    }

    private fun openWebSocketStream(): Flow<StreamBatch> = callbackFlow {
        val streamNames = InstrumentCatalog.supported.joinToString("/") {
            "${it.binanceStreamSymbol.lowercase()}${AppConstants.Network.MINI_TICKER_SUFFIX}"
        }
        val url = "${config.binanceWsUrl}?${AppConstants.Network.QUERY_PARAM_STREAMS}=$streamNames"
        val request = Request.Builder().url(url).build()

        val ws = okHttpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    val parsed = runCatching {
                        json.decodeFromString(BinanceCombinedStreamDto.serializer(), text)
                    }.getOrNull()?.data ?: return
                    val spec = InstrumentCatalog.byBinanceSymbol[parsed.symbol] ?: return
                    val close = parsed.closePrice.toDoubleOrNull() ?: return
                    val open = parsed.openPrice.toDoubleOrNull() ?: close
                    val high = parsed.highPrice.toDoubleOrNull() ?: close
                    val low = parsed.lowPrice.toDoubleOrNull() ?: close
                    val vol = parsed.quoteVolume.toDoubleOrNull() ?: 0.0
                    val changePct = if (open > 0.0) {
                        ((close - open) / open) * AppConstants.Trading.PERCENT_MULTIPLIER
                    } else {
                        0.0
                    }

                    trySend(
                        StreamBatch(
                            quotes = listOf(
                                TickerQuote(
                                    symbol = spec.symbol,
                                    displayName = spec.displayName,
                                    baseAsset = spec.baseAsset,
                                    priceUsd = close,
                                    changePercent24h = changePct,
                                    volume24hUsd = vol,
                                    high24h = high,
                                    low24h = low,
                                    updatedAtMs = parsed.eventTimeMs,
                                    isLiveFeed = true,
                                ),
                            ),
                            isLiveFeed = true,
                        ),
                    )
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    close(t)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    close()
                }
            },
        )
        awaitClose { ws.cancel() }
    }

    private companion object {
        const val FALLBACK_HIGH_LOW_SPREAD = 0.02
    }
}

@Singleton
class SimulatedMarketStream @Inject constructor() {

    private val currentPrices = HashMap<String, Double>(InstrumentCatalog.supported.size * 2).apply {
        for (spec in InstrumentCatalog.supported) {
            put(spec.symbol, spec.seedPriceUsd)
        }
    }
    private val openPrices = HashMap<String, Double>(InstrumentCatalog.supported.size * 2).apply {
        for (spec in InstrumentCatalog.supported) {
            put(spec.symbol, spec.seedPriceUsd * OPEN_PRICE_RATIO)
        }
    }
    private val random = Random(AppConstants.Network.SIMULATOR_SEED)

    fun streamOnceWithFallbackWindow(
        ticks: Int = AppConstants.Network.SIMULATOR_FALLBACK_WINDOW_TICKS,
    ): Flow<StreamBatch> = flow {
        repeat(ticks) {
            val now = System.currentTimeMillis()
            val batch = InstrumentCatalog.supported.map { spec ->
                val prev = currentPrices[spec.symbol] ?: spec.seedPriceUsd
                val open = openPrices[spec.symbol] ?: spec.seedPriceUsd
                val driftPct = (random.nextDouble() - DRIFT_CENTER) * DRIFT_AMPLITUDE
                val next = (prev * (1.0 + driftPct)).coerceAtLeast(MIN_SIM_PRICE)
                currentPrices[spec.symbol] = next
                val changePct = ((next - open) / open) * AppConstants.Trading.PERCENT_MULTIPLIER

                TickerQuote(
                    symbol = spec.symbol,
                    displayName = spec.displayName,
                    baseAsset = spec.baseAsset,
                    priceUsd = next,
                    changePercent24h = changePct,
                    volume24hUsd = next * SIM_VOLUME_FACTOR,
                    high24h = maxOf(open, next) * (1.0 + SIM_RANGE_RATIO),
                    low24h = minOf(open, next) * (1.0 - SIM_RANGE_RATIO),
                    updatedAtMs = now,
                    isLiveFeed = false,
                )
            }
            emit(StreamBatch(quotes = batch, isLiveFeed = false))
            delay(AppConstants.Network.SIMULATOR_TICK_DELAY_MS)
        }
    }

    private companion object {
        const val OPEN_PRICE_RATIO = 0.992
        const val DRIFT_CENTER = 0.495
        const val DRIFT_AMPLITUDE = 0.0045
        const val MIN_SIM_PRICE = 0.0001
        const val SIM_VOLUME_FACTOR = 145_000.0
        const val SIM_RANGE_RATIO = 0.008
    }
}
