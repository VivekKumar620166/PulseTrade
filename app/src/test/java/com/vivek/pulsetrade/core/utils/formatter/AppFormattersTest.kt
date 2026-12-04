package com.vivek.pulsetrade.core.utils.formatter

import org.junit.Assert.assertEquals
import org.junit.Test

class AppFormattersTest {

    @Test
    fun `formats prices compact volumes signed percents and quantities consistently`() {
        assertEquals("$96,420.00", AppFormatters.formatUsd(96_420.0))
        assertEquals("$0.4250", AppFormatters.formatUsd(0.425))
        assertEquals("$2.50M", AppFormatters.formatCompactUsd(2_500_000.0))
        assertEquals("+2.35%", AppFormatters.formatSignedPercent(2.35))
        assertEquals("-1.10%", AppFormatters.formatSignedPercent(-1.1))
        assertEquals("0.0500", AppFormatters.formatQuantity(0.05))
    }
}
