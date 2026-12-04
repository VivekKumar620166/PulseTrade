package com.vivek.pulsetrade.domain.usecase

import com.vivek.pulsetrade.domain.model.CandlePoint
import com.vivek.pulsetrade.domain.model.ChartTimeframe
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import javax.inject.Inject

/**
 * Aggregates raw tick candles into coarser timeframe buckets in a single O(k) pass.
 */
class AggregateCandlesUseCase @Inject constructor() {

    operator fun invoke(
        rawPoints: List<CandlePoint>,
        timeframe: ChartTimeframe,
    ): ImmutableList<CandlePoint> {
        val span = timeframe.bucketSpan
        if (span <= 1 || rawPoints.size <= 2) {
            return rawPoints.toImmutableList()
        }

        val aggregated = ArrayList<CandlePoint>((rawPoints.size / span) + 1)
        var i = 0
        while (i < rawPoints.size) {
            val end = minOf(i + span, rawPoints.size)
            val first = rawPoints[i]
            var high = first.high
            var low = first.low
            for (j in i + 1 until end) {
                val c = rawPoints[j]
                if (c.high > high) high = c.high
                if (c.low < low) low = c.low
            }
            val last = rawPoints[end - 1]
            aggregated.add(
                CandlePoint(
                    timestampMs = last.timestampMs,
                    open = first.open,
                    high = high,
                    low = low,
                    close = last.close,
                ),
            )
            i = end
        }
        return aggregated.toImmutableList()
    }
}
