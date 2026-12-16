package com.example.curtrack

import com.example.curtrack.domain.HistoryAnalytics
import com.example.curtrack.domain.HistoryPeriod
import com.example.curtrack.model.HistoricalBar
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.HistorySnapshot
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class HistoryAnalyticsTest {

    private val now =
        Instant.parse("2026-12-13T20:00:00Z")
            .epochSecond

    private fun bar(
        hoursAgo: Long,
        open: Double = 50.0,
        close: Double = 51.0,
        high: Double = 53.0,
        low: Double = 49.0,
        isOpen: Boolean? = false
    ): HistoricalBar {

        return HistoricalBar(
            openTime = now - hoursAgo * 3600L,
            open = open,
            high = high,
            low = low,
            close = close,
            isOpen = isOpen
        )
    }

    private fun snapshot(
        interval: String,
        vararg bars: HistoricalBar
    ): HistorySnapshot {

        return HistorySnapshot(
            request = HistoryRequest("USD", interval),
            fetchedAt = now,
            bars = bars.toList()
        )
    }

    @Test
    fun dailyStatisticsUsePreviousCompletedClose() {

        val previous = bar(
            hoursAgo = 72,
            close = 50.0
        )

        val latest = bar(
            hoursAgo = 48,
            close = 52.0,
            high = 53.0,
            low = 49.0,
            isOpen = true
        )

        val result = requireNotNull(
            HistoryAnalytics.dailyStatistics(
                snapshot("1d", previous, latest)
            )
        )

        assertEquals(53.0, result.latestBar.high, 1e-8)
        assertEquals(49.0, result.latestBar.low, 1e-8)

        assertEquals(
            50.0,
            requireNotNull(result.previousClose),
            1e-8
        )

        assertEquals(
            previous.openTime,
            result.referenceTime
        )

        val change = requireNotNull(result.change)

        assertEquals(2.0, change.absolute, 1e-8)

        assertEquals(
            4.0,
            requireNotNull(change.percent),
            1e-8
        )

        assertEquals(true, result.latestBar.isOpen)
    }

    @Test
    fun negativeDailyChangeIsCalculatedCorrectly() {

        val result = requireNotNull(
            HistoryAnalytics.dailyStatistics(
                snapshot(
                    "1d",
                    bar(72, close = 52.0),
                    bar(48, close = 50.0)
                )
            )
        )

        val change = requireNotNull(result.change)

        assertEquals(-2.0, change.absolute, 1e-8)

        assertEquals(
            (-2.0 / 52.0) * 100.0,
            requireNotNull(change.percent),
            1e-8
        )
    }

    @Test
    fun missingPreviousCloseDoesNotInventDailyChange() {

        val result = requireNotNull(
            HistoryAnalytics.dailyStatistics(
                snapshot("1d", bar(48))
            )
        )

        assertNull(result.previousClose)
        assertNull(result.referenceTime)
        assertNull(result.change)
    }

    @Test
    fun unconfirmedPreviousBarDoesNotSupplyDailyChange() {

        for (status in listOf(true, null)) {

            val result = requireNotNull(
                HistoryAnalytics.dailyStatistics(
                    snapshot(
                        "1d",
                        bar(72, isOpen = status),
                        bar(48)
                    )
                )
            )

            assertNull(result.previousClose)
            assertNull(result.change)
        }
    }

    @Test
    fun oneDayUsesRecentHourlyBars() {

        val result = HistoryAnalytics.series(
            snapshot(
                "1h",
                bar(30),
                bar(24),
                bar(23),
                bar(12),
                bar(1)
            ),
            HistoryPeriod.ONE_DAY,
            now
        )

        assertEquals(3, result.bars.size)
        assertEquals(bar(23), result.bars.first())
        assertEquals(bar(1), result.bars.last())

        assertFalse(result.usesLastAvailableWindow)
    }

    @Test
    fun oneDayFallsBackToLastAvailableWindow() {

        val result = HistoryAnalytics.series(
            snapshot(
                "1h",
                bar(90),
                bar(72),
                bar(71),
                bar(60),
                bar(48)
            ),
            HistoryPeriod.ONE_DAY,
            now
        )

        assertTrue(result.usesLastAvailableWindow)

        assertEquals(
            bar(48).openTime,
            result.windowEndInclusive
        )

        assertEquals(3, result.bars.size)
        assertEquals(bar(71), result.bars.first())
        assertEquals(bar(48), result.bars.last())
    }

    @Test
    fun fiveDaysUsesHourlyDataWithinFiveDays() {

        val result = HistoryAnalytics.series(
            snapshot(
                "1h",
                bar(121),
                bar(120),
                bar(119),
                bar(72),
                bar(48)
            ),
            HistoryPeriod.FIVE_DAYS,
            now
        )

        assertEquals(3, result.bars.size)
        assertEquals(bar(119), result.bars.first())
        assertFalse(result.usesLastAvailableWindow)
    }

    @Test
    fun oneMonthUsesDailyDataWithinThirtyDays() {

        val result = HistoryAnalytics.series(
            snapshot(
                "1d",
                bar(744),
                bar(720),
                bar(696),
                bar(240),
                bar(48)
            ),
            HistoryPeriod.ONE_MONTH,
            now
        )

        assertEquals(3, result.bars.size)
        assertEquals(bar(696), result.bars.first())
        assertFalse(result.usesLastAvailableWindow)
    }

    @Test
    fun periodChangeUsesFirstOpenAndLastClose() {

        val result = HistoryAnalytics.series(
            snapshot(
                "1h",
                bar(3, open = 50.0, close = 51.0),
                bar(1, open = 51.0, close = 52.0)
            ),
            HistoryPeriod.ONE_DAY,
            now
        )

        val change = requireNotNull(result.change)

        assertEquals(2.0, change.absolute, 1e-8)

        assertEquals(
            4.0,
            requireNotNull(change.percent),
            1e-8
        )
    }

    @Test
    fun emptyHistoryDoesNotCreateArtificialData() {

        val result = HistoryAnalytics.series(
            snapshot("1h"),
            HistoryPeriod.ONE_DAY,
            now
        )

        assertTrue(result.bars.isEmpty())
        assertNull(result.change)
        assertFalse(result.usesLastAvailableWindow)

        assertNull(
            HistoryAnalytics.dailyStatistics(
                snapshot("1d")
            )
        )
    }

    @Test
    fun incorrectIntervalIsRejected() {

        try {

            HistoryAnalytics.series(
                snapshot("1d", bar(48)),
                HistoryPeriod.ONE_DAY,
                now
            )

            fail("Incorrect interval was accepted.")

        } catch (_: IllegalArgumentException) {
            // Expected validation failure.
        }
    }

    @Test
    fun futureBarsAreExcludedFromSeries() {

        val result = HistoryAnalytics.series(
            snapshot(
                "1h",
                bar(2),
                bar(1),
                bar(-1)
            ),
            HistoryPeriod.ONE_DAY,
            now
        )

        assertEquals(2, result.bars.size)
        assertEquals(bar(1), result.bars.last())
    }

    @Test
    fun offlineDayRetainsOriginalWindowAfterClockAdvances() {

        val stored = snapshot(
            "1h",
            bar(23),
            bar(12),
            bar(1)
        )

        val result = HistoryAnalytics.series(
            snapshot = stored,
            period = HistoryPeriod.ONE_DAY,
            now = now + 3 * 86_400L,
            preferStoredWindow = true
        )

        assertEquals(stored.bars, result.bars)
        assertEquals(now, result.windowEndInclusive)
        assertTrue(result.usesLastAvailableWindow)
    }

    @Test
    fun offlineSparseDayUsesLatestDrawableStoredWindow() {

        val stored = snapshot(
            "1h",
            bar(90),
            bar(70),
            bar(69),
            bar(1)
        )

        val result = HistoryAnalytics.series(
            snapshot = stored,
            period = HistoryPeriod.ONE_DAY,
            now = now,
            preferStoredWindow = true
        )

        assertEquals(bar(69).openTime, result.windowEndInclusive)
        assertEquals(listOf(bar(90), bar(70), bar(69)), result.bars)
        assertEquals(86_400L, result.windowEndInclusive - result.windowStartExclusive)
        assertTrue(result.usesLastAvailableWindow)
    }

    @Test
    fun offlineLongerPeriodsRetainStoredWindows() {

        for (period in listOf(HistoryPeriod.FIVE_DAYS, HistoryPeriod.ONE_MONTH)) {

            val stored = if (period == HistoryPeriod.FIVE_DAYS) {
                snapshot("1h", bar(110), bar(72), bar(5))
            } else {
                snapshot("1d", bar(696), bar(240), bar(48))
            }

            val result = HistoryAnalytics.series(
                snapshot = stored,
                period = period,
                now = now + 40 * 86_400L,
                preferStoredWindow = true
            )

            assertEquals(stored.bars, result.bars)
            assertEquals(now, result.windowEndInclusive)
            assertTrue(result.usesLastAvailableWindow)
        }
    }

    @Test
    fun offlineSingleRecordIsNeverDuplicated() {

        val stored = snapshot("1h", bar(72))

        val result = HistoryAnalytics.series(
            snapshot = stored,
            period = HistoryPeriod.ONE_DAY,
            now = now,
            preferStoredWindow = true
        )

        assertEquals(stored.bars, result.bars)
        assertEquals(bar(72).openTime, result.windowEndInclusive)
    }

    @Test
    fun offlineEmptySnapshotDoesNotInventRecords() {

        val result = HistoryAnalytics.series(
            snapshot = snapshot("1h"),
            period = HistoryPeriod.ONE_DAY,
            now = now,
            preferStoredWindow = true
        )

        assertTrue(result.bars.isEmpty())
        assertNull(result.change)
    }
}
