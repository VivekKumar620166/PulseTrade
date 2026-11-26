package com.vivek.pulsetrade.di

import android.content.Context
import androidx.room.Room
import com.vivek.pulsetrade.core.common.DefaultDispatcherProvider
import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.BuildConfigPulseTradeConfig
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.database.PulseTradeDatabase
import com.vivek.pulsetrade.core.database.dao.HoldingDao
import com.vivek.pulsetrade.core.database.dao.InstrumentDao
import com.vivek.pulsetrade.core.database.dao.OrderDao
import com.vivek.pulsetrade.core.network.CoinGeckoApiService
import com.vivek.pulsetrade.core.network.LiveMarketStreamDataSource
import com.vivek.pulsetrade.core.network.MarketStreamDataSource
import com.vivek.pulsetrade.core.security.CryptoManager
import com.vivek.pulsetrade.core.security.KeystoreCryptoManager
import com.vivek.pulsetrade.core.security.MonotonicClock
import com.vivek.pulsetrade.core.security.SystemMonotonicClock
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.data.datasource.InMemoryPriceAlertLocalDataSource
import com.vivek.pulsetrade.data.datasource.MarketLocalDataSource
import com.vivek.pulsetrade.data.datasource.PriceAlertLocalDataSource
import com.vivek.pulsetrade.data.datasource.RoomMarketLocalDataSource
import com.vivek.pulsetrade.data.datasource.RoomTradeLocalDataSource
import com.vivek.pulsetrade.data.datasource.TradeLocalDataSource
import com.vivek.pulsetrade.data.repository.MarketRepositoryImpl
import com.vivek.pulsetrade.data.repository.PriceAlertRepositoryImpl
import com.vivek.pulsetrade.data.repository.TradeRepositoryImpl
import com.vivek.pulsetrade.domain.repository.MarketRepository
import com.vivek.pulsetrade.domain.repository.PriceAlertRepository
import com.vivek.pulsetrade.domain.repository.TradeRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindingsModule {

    @Binds
    @Singleton
    abstract fun bindConfig(impl: BuildConfigPulseTradeConfig): PulseTradeConfig

    @Binds
    @Singleton
    abstract fun bindDispatchers(impl: DefaultDispatcherProvider): DispatcherProvider

    @Binds
    @Singleton
    abstract fun bindCryptoManager(impl: KeystoreCryptoManager): CryptoManager

    @Binds
    @Singleton
    abstract fun bindMonotonicClock(impl: SystemMonotonicClock): MonotonicClock

    @Binds
    @Singleton
    abstract fun bindMarketStreamSource(impl: LiveMarketStreamDataSource): MarketStreamDataSource

    @Binds
    @Singleton
    abstract fun bindMarketLocalDataSource(impl: RoomMarketLocalDataSource): MarketLocalDataSource

    @Binds
    @Singleton
    abstract fun bindTradeLocalDataSource(impl: RoomTradeLocalDataSource): TradeLocalDataSource

    @Binds
    @Singleton
    abstract fun bindMarketRepository(impl: MarketRepositoryImpl): MarketRepository

    @Binds
    @Singleton
    abstract fun bindTradeRepository(impl: TradeRepositoryImpl): TradeRepository

    @Binds
    @Singleton
    abstract fun bindPriceAlertLocalDataSource(impl: InMemoryPriceAlertLocalDataSource): PriceAlertLocalDataSource

    @Binds
    @Singleton
    abstract fun bindPriceAlertRepository(impl: PriceAlertRepositoryImpl): PriceAlertRepository
}

@Module
@InstallIn(SingletonComponent::class)
object AppProvidersModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(config: PulseTradeConfig): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (config.isDebugBuild) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader(AppConstants.Network.REDACT_HEADER_AUTH)
            redactHeader(AppConstants.Network.REDACT_HEADER_API_KEY)
            redactHeader(AppConstants.Network.REDACT_HEADER_COOKIE)
        }

        val tlsSpec = if (config.strictCertPinning) {
            ConnectionSpec.RESTRICTED_TLS
        } else {
            ConnectionSpec.MODERN_TLS
        }

        return OkHttpClient.Builder()
            .connectionSpecs(listOf(tlsSpec))
            .connectTimeout(AppConstants.Network.CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
            .readTimeout(AppConstants.Network.READ_TIMEOUT_SEC, TimeUnit.SECONDS)
            .pingInterval(AppConstants.Network.PING_INTERVAL_SEC, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideCoinGeckoApi(
        okHttpClient: OkHttpClient,
        json: Json,
        config: PulseTradeConfig,
    ): CoinGeckoApiService {
        val contentType = AppConstants.Network.MEDIA_TYPE_JSON.toMediaType()
        return Retrofit.Builder()
            .baseUrl(config.coinGeckoBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(CoinGeckoApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PulseTradeDatabase =
        Room.databaseBuilder(
            context,
            PulseTradeDatabase::class.java,
            AppConstants.Database.NAME,
        ).build()

    @Provides
    fun provideInstrumentDao(db: PulseTradeDatabase): InstrumentDao = db.instrumentDao()

    @Provides
    fun provideHoldingDao(db: PulseTradeDatabase): HoldingDao = db.holdingDao()

    @Provides
    fun provideOrderDao(db: PulseTradeDatabase): OrderDao = db.orderDao()
}
