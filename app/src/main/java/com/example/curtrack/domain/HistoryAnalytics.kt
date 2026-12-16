package com.example.curtrack.domain

import com.example.curtrack.model.HistoricalBar
import com.example.curtrack.model.HistorySnapshot
import java.time.Instant

enum class HistoryPeriod(
    val label: String,
    val interval: String,
    val durationSeconds: Long
) {
    ONE_DAY("1G", "1h", 86_400L),
    FIVE_DAYS("5G", "1h", 432_000L),
    ONE_MONTH("1A", "1d", 2_592_000L)
}

data class PriceChange(
    val absolute: Double,
    val percent: Double?
)

data class DailyRateStatistics(
    val latestBar: HistoricalBar,
    val previousClose: Double?,
    val referenceTime: Long?,
    val change: PriceChange?
)

data class HistorySeries(
    val period: HistoryPeriod,
    val bars: List<HistoricalBar>,
    val windowStartExclusive: Long,
    val windowEndInclusive: Long,
    val usesLastAvailableWindow: Boolean,
    val change: PriceChange?
)

object HistoryAnalytics {

    private fun calculateChange(
        start: Double,
        end: Double
    ): PriceChange? {

        if (
            !start.isFinite() ||
            !end.isFinite() ||
            start <= 0.0 ||
            end <= 0.0
        ) {
            return null
        }

        val difference = end - start

        if (!difference.isFinite()) {
            return null
        }

        val percentage =
            (difference / start) * 100.0

        return PriceChange(
            absolute = difference,
            percent = percentage.takeIf {
                it.isFinite()
            }
        )
    }

    fun dailyStatistics(
        snapshot: HistorySnapshot
    ): DailyRateStatistics? {

        require(snapshot.request.interval == "1d")

        val bars = snapshot.bars
            .sortedBy { it.openTime }

        val latest = bars.lastOrNull()
            ?: return null

        val previous = bars
            .getOrNull(bars.lastIndex - 1)
            ?.takeIf { it.isOpen == false }

        return DailyRateStatistics(
            latestBar = latest,
            previousClose = previous?.close,
            referenceTime = previous?.openTime,
            change = previous?.let {
                calculateChange(
                    start = it.close,
                    end = latest.close
                )
            }
        )
    }

    fun series(
        snapshot: HistorySnapshot,
        period: HistoryPeriod,
        now: Long = Instant.now().epochSecond,
        preferStoredWindow: Boolean = false
    ): HistorySeries {

        require(
            snapshot.request.interval == period.interval
        ) {
            "History interval does not match period."
        }

        require(now > 0L)

        val available = snapshot.bars
            .filter { it.openTime <= now }
            .sortedBy { it.openTime }

        // A cached graph retains its original observation window,
        // rather than losing records as the device clock advances.
        var end = if (preferStoredWindow && snapshot.fetchedAt > 0L) {
            minOf(now, snapshot.fetchedAt)
        } else {
            now
        }

        var start = end - period.durationSeconds

        fun withinWindow(windowEnd: Long): List<HistoricalBar> {
            val windowStart = windowEnd - period.durationSeconds
            return available.filter {
                it.openTime > windowStart &&
                    it.openTime <= windowEnd
            }
        }

        var selected = withinWindow(end)
        var fallback = end < now

        if (preferStoredWindow && selected.size < 2 && available.isNotEmpty()) {

            // Find the most recent real window containing a drawable series.
            // Never manufacture points or extend the requested duration.
            val stored = available.filter { it.openTime <= end }
            val bestEnd = stored.asReversed().firstOrNull { bar ->
                withinWindow(bar.openTime).size >= 2
            }?.openTime ?: stored.lastOrNull()?.openTime

            if (bestEnd != null) {
                end = bestEnd
                start = end - period.durationSeconds
                selected = withinWindow(end)
                fallback = true
            }
        }

        if (
            !preferStoredWindow &&
            period == HistoryPeriod.ONE_DAY &&
            selected.isEmpty() &&
            available.isNotEmpty()
        ) {

            end = available.last().openTime

            start = end - period.durationSeconds

            selected = available.filter {
                it.openTime > start &&
                    it.openTime <= end
            }

            fallback = true
        }

        val change = if (selected.isNotEmpty()) {

            calculateChange(
                start = selected.first().open,
                end = selected.last().close
            )

        } else {
            null
        }

        return HistorySeries(
            period = period,
            bars = selected,
            windowStartExclusive = start,
            windowEndInclusive = end,
            usesLastAvailableWindow = fallback,
            change = change
        )
    }
}
