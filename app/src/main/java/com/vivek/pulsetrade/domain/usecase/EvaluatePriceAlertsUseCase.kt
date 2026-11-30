package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.domain.model.AlertDirection
import com.vivek.pulsetrade.domain.model.PriceAlert
import com.vivek.pulsetrade.domain.model.TickerQuote
import javax.inject.Inject

class EvaluatePriceAlertsUseCase @Inject constructor() {

    operator fun invoke(
        alerts: List<PriceAlert>,
        quotesBySymbol: Map<String, TickerQuote>,
    ): Set<String> {
        val triggeredIds = LinkedHashSet<String>()
        for (alert in alerts) {
            if (alert.isTriggered) continue
            val quote = quotesBySymbol[alert.symbol] ?: continue
            val crossed = when (alert.direction) {
                AlertDirection.ABOVE -> quote.priceUsd >= alert.targetPriceUsd
                AlertDirection.BELOW -> quote.priceUsd <= alert.targetPriceUsd
            }
            if (crossed) {
                triggeredIds.add(alert.id)
            }
        }
        return triggeredIds
    }
}
