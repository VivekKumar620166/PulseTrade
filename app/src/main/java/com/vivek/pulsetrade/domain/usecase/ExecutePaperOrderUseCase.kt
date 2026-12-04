package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.core.common.AppError
import com.vivek.pulsetrade.core.common.AppResult
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.domain.model.OrderSide
import com.vivek.pulsetrade.domain.model.PaperOrder
import com.vivek.pulsetrade.domain.repository.TradeRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mutex-protected paper order executor applying deterministic slippage and validating
 * positive quantity and available funds/holdings before committing to local SSOT.
 */
@Singleton
class ExecutePaperOrderUseCase @Inject constructor(
    private val tradeRepository: TradeRepository,
    private val config: PulseTradeConfig,
) {
    private val executionMutex = Mutex()

    suspend operator fun invoke(
        symbol: String,
        side: OrderSide,
        quantity: Double,
        quotedPriceUsd: Double,
    ): AppResult<PaperOrder> {
        if (symbol.isBlank() || quantity <= 0.0 || !quantity.isFinite() || quotedPriceUsd <= 0.0) {
            return AppResult.Failure(AppError.InvalidOrderQuantity)
        }

        val slipFactor = config.slipBasisPoints / AppConstants.Trading.BPS_DIVISOR
        val effectivePrice = when (side) {
            OrderSide.BUY -> quotedPriceUsd * (1.0 + slipFactor)
            OrderSide.SELL -> quotedPriceUsd * (1.0 - slipFactor)
        }

        return executionMutex.withLock {
            tradeRepository.executePaperOrder(
                symbol = symbol,
                side = side,
                quantity = quantity,
                quotedPriceUsd = effectivePrice,
            )
        }
    }
}
