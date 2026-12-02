package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.domain.model.AlertDirection
import com.vivek.pulsetrade.domain.model.PriceAlert
import com.vivek.pulsetrade.domain.model.TickerQuote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluatePriceAlertsUseCaseTest {

    private val useCase = EvaluatePriceAlertsUseCase()

    @Test
    fun `detects crossed above and below thresholds while ignoring already triggered alerts`() {
        val alerts = listOf(
            PriceAlert("a1", "BTC/USDT", 96_000.0, AlertDirection.ABOVE, isTriggered = false, createdAtMs = 1L),
            PriceAlert("a2", "ETH/USDT", 3_200.0, AlertDirection.BELOW, isTriggered = false, createdAtMs = 1L),
            PriceAlert("a3", "SOL/USDT", 150.0, AlertDirection.ABOVE, isTriggered = true, createdAtMs = 1L),
        )
        val quotes = mapOf(
            "BTC/USDT" to TickerQuote("BTC/USDT", "Bitcoin", "BTC", 96_250.0, 1.5, 100.0, 96_500.0, 94_000.0, 2L, true),
            "ETH/USDT" to TickerQuote("ETH/USDT", "Ethereum", "ETH", 3_350.0, 0.2, 80.0, 3_400.0, 3_250.0, 2L, true),
            "SOL/USDT" to TickerQuote("SOL/USDT", "Solana", "SOL", 160.0, 2.0, 50.0, 165.0, 145.0, 2L, true),
        )

        val triggered = useCase(alerts, quotes)
        assertEquals(setOf("a1"), triggered)
        assertTrue("a3" !in triggered)
    }
}
