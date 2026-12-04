package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.domain.model.CandlePoint
import com.vivek.pulsetrade.domain.model.ChartTimeframe
import org.junit.Assert.assertEquals
import org.junit.Test

class AggregateCandlesUseCaseTest {

    private val useCase = AggregateCandlesUseCase()

    @Test
    fun `aggregates OHLC high low close across bucket span cleanly`() {
        val raw = listOf(
            CandlePoint(1L, open = 100.0, high = 105.0, low = 99.0, close = 102.0),
            CandlePoint(2L, open = 102.0, high = 108.0, low = 97.0, close = 104.0),
            CandlePoint(3L, open = 104.0, high = 106.0, low = 101.0, close = 103.0),
            CandlePoint(4L, open = 103.0, high = 110.0, low = 102.0, close = 109.0),
        )

        val m1 = useCase(raw, ChartTimeframe.M1)
        assertEquals(4, m1.size)

        val m5 = useCase(raw, ChartTimeframe.M5)
        assertEquals(2, m5.size)
        assertEquals(100.0, m5[0].open, 0.0)
        assertEquals(108.0, m5[0].high, 0.0)
        assertEquals(97.0, m5[0].low, 0.0)
        assertEquals(104.0, m5[0].close, 0.0)
        assertEquals(110.0, m5[1].high, 0.0)
        assertEquals(109.0, m5[1].close, 0.0)
    }
}
