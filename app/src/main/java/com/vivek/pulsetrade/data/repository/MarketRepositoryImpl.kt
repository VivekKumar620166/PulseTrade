package com.vivek.pulsetrade.data.repository

import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.common.RingBuffer
import com.vivek.pulsetrade.core.config.InstrumentCatalog
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.network.MarketStreamDataSource
import com.vivek.pulsetrade.data.datasource.MarketLocalDataSource
import com.vivek.pulsetrade.data.mapper.toEntity
import com.vivek.pulsetrade.domain.model.CandlePoint
import com.vivek.pulsetrade.domain.model.TickerQuote
import com.vivek.pulsetrade.domain.repository.MarketRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sin

@Singleton
class MarketRepositoryImpl @Inject constructor(
    streamDataSource: MarketStreamDataSource,
    private val localDataSource: MarketLocalDataSource,
    private val config: PulseTradeConfig,
    private val dispatchers: DispatcherProvider,
) : MarketRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + dispatchers.default)

    // O(1) lookup map and bounded O(k) ring buffers prevent list scan overhead under high tick rates
    private val quotesMap = ConcurrentHashMap<String, TickerQuote>(InstrumentCatalog.supported.size * 2)
    private val chartBuffers = ConcurrentHashMap<String, RingBuffer<CandlePoint>>(InstrumentCatalog.supported.size * 2)
    private val chartFlows = ConcurrentHashMap<String, MutableStateFlow<List<CandlePoint>>>()

    private val _watchlist = MutableStateFlow(seedQuotes())
    private val _isLiveFeed = MutableStateFlow(false)

    init {
        seedInitialBuffers()
        streamDataSource.streamQuotes()
            .conflate()
            .onEach { batch ->
                _isLiveFeed.value = batch.isLiveFeed
                mergeBatch(batch.quotes)
            }
            .flowOn(dispatchers.default)
            .launchIn(repoScope)
    }

    override fun observeWatchlist(): Flow<List<TickerQuote>> = _watchlist.asStateFlow()

    override fun observeChartSeries(symbol: String): Flow<List<CandlePoint>> =
        chartFlows.getOrPut(symbol) {
            MutableStateFlow(chartBuffers[symbol]?.snapshot().orEmpty())
        }.asStateFlow()

    override fun observeIsLiveFeed(): Flow<Boolean> = _isLiveFeed.asStateFlow()

    private suspend fun mergeBatch(updates: List<TickerQuote>) {
        if (updates.isEmpty()) return

        for (quote in updates) {
            quotesMap[quote.symbol] = quote
            appendChartPoint(quote)
        }

        val ordered = InstrumentCatalog.supported.mapNotNull { quotesMap[it.symbol] }
        _watchlist.update { ordered }
        localDataSource.saveInstruments(updates.map { it.toEntity() })
    }

    private fun appendChartPoint(quote: TickerQuote) {
        val buffer = chartBuffers.getOrPut(quote.symbol) {
            RingBuffer(config.chartRingBufferCapacity)
        }
        val prevClose = buffer.lastOrNull()?.close ?: quote.priceUsd
        val candle = CandlePoint(
            timestampMs = quote.updatedAtMs,
            open = prevClose,
            high = maxOf(prevClose, quote.priceUsd) * (1.0 + WICK_SPREAD_RATIO),
            low = minOf(prevClose, quote.priceUsd) * (1.0 - WICK_SPREAD_RATIO),
            close = quote.priceUsd,
        )
        buffer.add(candle)
        chartFlows.getOrPut(quote.symbol) { MutableStateFlow(emptyList()) }.value = buffer.snapshot()
    }

    private fun seedQuotes(): List<TickerQuote> {
        val now = System.currentTimeMillis()
        return InstrumentCatalog.supported.map { spec ->
            val quote = TickerQuote(
                symbol = spec.symbol,
                displayName = spec.displayName,
                baseAsset = spec.baseAsset,
                priceUsd = spec.seedPriceUsd,
                changePercent24h = SEED_CHANGE_PCT,
                volume24hUsd = spec.seedPriceUsd * SEED_VOLUME_FACTOR,
                high24h = spec.seedPriceUsd * (1.0 + SEED_BAND_RATIO),
                low24h = spec.seedPriceUsd * (1.0 - SEED_BAND_RATIO),
                updatedAtMs = now,
                isLiveFeed = false,
            )
            quotesMap[spec.symbol] = quote
            quote
        }
    }

    private fun seedInitialBuffers() {
        val now = System.currentTimeMillis()
        val initialPoints = minOf(config.chartSeedPoints, config.chartRingBufferCapacity)
        for (spec in InstrumentCatalog.supported) {
            val buffer = RingBuffer<CandlePoint>(config.chartRingBufferCapacity)
            var last = spec.seedPriceUsd * SEED_START_RATIO
            for (i in initialPoints downTo 1) {
                val wave = sin(i * SEED_WAVE_FREQ) * SEED_WAVE_AMP + SEED_WAVE_DRIFT
                val close = (last * (1.0 + wave)).coerceAtLeast(MIN_PRICE)
                buffer.add(
                    CandlePoint(
                        timestampMs = now - i * MINUTE_MS,
                        open = last,
                        high = maxOf(last, close) * (1.0 + SEED_WICK_RATIO),
                        low = minOf(last, close) * (1.0 - SEED_WICK_RATIO),
                        close = close,
                    ),
                )
                last = close
            }
            chartBuffers[spec.symbol] = buffer
            chartFlows[spec.symbol] = MutableStateFlow(buffer.snapshot())
        }
    }

    private companion object {
        const val MINUTE_MS = 60_000L
        const val WICK_SPREAD_RATIO = 0.0008
        const val SEED_CHANGE_PCT = 0.85
        const val SEED_VOLUME_FACTOR = 120_000.0
        const val SEED_BAND_RATIO = 0.015
        const val SEED_START_RATIO = 0.988
        const val SEED_WAVE_FREQ = 0.45
        const val SEED_WAVE_AMP = 0.0025
        const val SEED_WAVE_DRIFT = 0.0003
        const val SEED_WICK_RATIO = 0.0012
        const val MIN_PRICE = 0.0001
    }
}
