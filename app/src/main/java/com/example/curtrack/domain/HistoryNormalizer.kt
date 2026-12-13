package com.example.curtrack.domain

import com.example.curtrack.data.model.BiquoteBarDto
import com.example.curtrack.model.HistoricalBar
import java.time.Instant

object HistoryNormalizer {

    private fun validPrice(value: Double?): Boolean {
        return value != null &&
            value.isFinite() &&
            value > 0.0
    }

    fun normalize(
        bars: List<BiquoteBarDto?>?,
        inverse: Boolean = false,
        now: Long = Instant.now().epochSecond
    ): List<HistoricalBar> {

        return bars.orEmpty()
            .mapNotNull { dto ->

                if (dto == null) {
                    return@mapNotNull null
                }

                val time = try {
                    Instant.parse(dto.openTime ?: "")
                        .epochSecond
                } catch (_: Exception) {
                    return@mapNotNull null
                }

                if (time <= 0L || time > now) {
                    return@mapNotNull null
                }

                val open = dto.open
                    ?: return@mapNotNull null

                val high = dto.high
                    ?: return@mapNotNull null

                val low = dto.low
                    ?: return@mapNotNull null

                val close = dto.close
                    ?: return@mapNotNull null

                val values = listOf(
                    open, high, low, close
                )

                if (!values.all { validPrice(it) }) {
                    return@mapNotNull null
                }

                if (
                    high < low ||
                    open < low ||
                    open > high ||
                    close < low ||
                    close > high
                ) {
                    return@mapNotNull null
                }

                val bar = if (inverse) {

                    HistoricalBar(
                        openTime = time,
                        open = 1.0 / open,
                        high = 1.0 / low,
                        low = 1.0 / high,
                        close = 1.0 / close,
                        isOpen = dto.isOpen
                    )

                } else {

                    HistoricalBar(
                        openTime = time,
                        open = open,
                        high = high,
                        low = low,
                        close = close,
                        isOpen = dto.isOpen
                    )
                }

                if (
                    !listOf(
                        bar.open,
                        bar.high,
                        bar.low,
                        bar.close
                    ).all { validPrice(it) }
                ) {
                    return@mapNotNull null
                }

                bar
            }
            .groupBy { it.openTime }
            .values
            .mapNotNull { group ->

                val distinct = group.distinct()

                if (distinct.size == 1) {
                    distinct.first()
                } else {
                    null
                }
            }
            .sortedBy { it.openTime }
    }
}
