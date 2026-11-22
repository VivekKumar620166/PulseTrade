package com.vivek.pulsetrade.core.network

import com.vivek.pulsetrade.core.network.dto.CoinGeckoAssetDto
import retrofit2.http.GET
import retrofit2.http.Query

interface CoinGeckoApiService {
    @GET("simple/price")
    suspend fun fetchSimplePrices(
        @Query("ids") ids: String,
        @Query("vs_currencies") vsCurrencies: String = "usd",
        @Query("include_24hr_change") includeChange: Boolean = true,
        @Query("include_24hr_vol") includeVolume: Boolean = true,
    ): Map<String, CoinGeckoAssetDto>
}
