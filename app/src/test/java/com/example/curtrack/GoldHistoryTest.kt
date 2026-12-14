package com.example.curtrack

import com.example.curtrack.data.model.BiquoteBarDto
import com.example.curtrack.data.model.BiquoteHistoryDto
import com.example.curtrack.data.remote.BiquoteHistoryApi
import com.example.curtrack.data.repository.HistoryRepository
import com.example.curtrack.domain.HistoryAnalytics
import com.example.curtrack.domain.HistoryPeriod
import com.example.curtrack.model.GoldInstrument
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.HistorySnapshot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class GoldHistoryTest {

    private val now =
        Instant.parse("2026-12-14T15:00:00Z")
            .epochSecond

    private class FakeHistoryApi : BiquoteHistoryApi {

        data class Request(
            val symbol: String,
            val interval: String,
            val limit: Int
        )

        val requests = mutableListOf<Request>()

        var response = BiquoteHistoryDto()

        override suspend fun history(
            symbol: String,
            interval: String,
            limit: Int
        ): BiquoteHistoryDto {

            requests.add(
                Request(symbol, interval, limit)
            )

            return response
        }
    }

    private val api = FakeHistoryApi()

    private val repository = HistoryRepository(
        api = api,
        clock = { now }
    )

    private fun bar(
        timestamp: Long,
        open: Double = 6100.0,
        high: Double = 6200.0,
        low: Double = 6000.0,
        close: Double = 6150.0
    ): BiquoteBarDto {

        return BiquoteBarDto(
            openTime = Instant.ofEpochSecond(
                timestamp
            ).toString(),
            open = open,
            high = high,
            low = low,
            close = close,
            isOpen = false
        )
    }

    @Test
    fun allGoldInstrumentsSupportBothHistoryIntervals() {

        for (instrument in GoldInstrument.entries) {

            val hourly = HistoryRequest(
                instrument.symbol,
                "1h"
            )

            val daily = HistoryRequest(
                instrument.symbol,
                "1d"
            )

            assertEquals(200, hourly.limit)
            assertEquals(45, daily.limit)

            assertNotEquals(hourly, daily)
        }
    }

    @Test
    fun allGoldHistoryRequestsUseExactProviderSymbols() =
        runTest {

            api.response = BiquoteHistoryDto(
                bars = listOf(bar(now - 3600))
            )

            for (instrument in GoldInstrument.entries) {

                for (interval in listOf("1h", "1d")) {

                    val request = HistoryRequest(
                        instrument.symbol,
                        interval
                    )

                    val result = repository.loadHistory(
                        currency = request.currency,
                        interval = request.interval,
                        limit = request.limit
                    )

                    assertEquals(1, result.size)

                    assertEquals(
                        FakeHistoryApi.Request(
                            instrument.symbol,
                            request.interval,
                            request.limit
                        ),
                        api.requests.last()
                    )
                }
            }

            assertEquals(6, api.requests.size)
        }

    @Test
    fun goldPricesAreNotInverted() = runTest {

        api.response = BiquoteHistoryDto(
            bars = listOf(bar(now - 3600))
        )

        for (instrument in GoldInstrument.entries) {

            val result = repository.loadHistory(
                currency = instrument.symbol,
                interval = "1h",
                limit = 200
            ).single()

            assertEquals(6100.0, result.open, 1e-8)
            assertEquals(6200.0, result.high, 1e-8)
            assertEquals(6000.0, result.low, 1e-8)
            assertEquals(6150.0, result.close, 1e-8)
        }
    }

    @Test
    fun invalidGoldHistoryIsRejected() = runTest {

        api.response = BiquoteHistoryDto(
            bars = listOf(
                bar(
                    timestamp = now - 3600,
                    close = -100.0
                )
            )
        )

        try {

            repository.loadHistory(
                currency = GoldInstrument.GRAM.symbol,
                interval = "1h",
                limit = 200
            )

            fail("Invalid gold history accepted.")

        } catch (_: IllegalStateException) {
            // Expected validation failure.
        }
    }

    @Test
    fun unsupportedGoldSymbolIsRejected() = runTest {

        try {

            repository.loadHistory(
                currency = "UNSUPPORTED_GOLD",
                interval = "1h",
                limit = 200
            )

            fail("Unsupported symbol accepted.")

        } catch (_: IllegalArgumentException) {
            // Expected validation failure.
        }

        assertTrue(api.requests.isEmpty())
    }

    @Test
    fun dailyGoldStatisticsReuseHistoryAnalytics() =
        runTest {

            val today = Instant.parse(
                "2026-12-14T00:00:00Z"
            ).epochSecond

            api.response = BiquoteHistoryDto(
                bars = listOf(
                    bar(
                        timestamp = today - 86400,
                        close = 6100.0
                    ),
                    bar(
                        timestamp = today,
                        close = 6150.0
                    )
                )
            )

            val request = HistoryRequest(
                GoldInstrument.GRAM.symbol,
                "1d"
            )

            val bars = repository.loadHistory(
                currency = request.currency,
                interval = request.interval,
                limit = request.limit
            )

            val snapshot = HistorySnapshot(
                request = request,
                fetchedAt = now,
                bars = bars
            )

            val statistics = requireNotNull(
                HistoryAnalytics.dailyStatistics(
                    snapshot
                )
            )

            val change = requireNotNull(
                statistics.change
            )

            assertEquals(
                6200.0,
                statistics.latestBar.high,
                1e-8
            )

            assertEquals(
                6000.0,
                statistics.latestBar.low,
                1e-8
            )

            assertEquals(
                50.0,
                change.absolute,
                1e-8
            )

            assertEquals(
                50.0 / 6100.0 * 100.0,
                requireNotNull(change.percent),
                1e-8
            )

            val series = HistoryAnalytics.series(
                snapshot = snapshot,
                period = HistoryPeriod.ONE_MONTH,
                now = now
            )

            assertEquals(2, series.bars.size)
        }

    @Test
    fun hourlyGoldHistorySupportsOneAndFiveDayCharts() =
        runTest {

            api.response = BiquoteHistoryDto(
                bars = listOf(
                    bar(now - 48 * 3600),
                    bar(now - 12 * 3600),
                    bar(now - 3600)
                )
            )

            for (instrument in GoldInstrument.entries) {

                val request = HistoryRequest(
                    instrument.symbol,
                    "1h"
                )

                val bars = repository.loadHistory(
                    currency = request.currency,
                    interval = request.interval,
                    limit = request.limit
                )

                val snapshot = HistorySnapshot(
                    request = request,
                    fetchedAt = now,
                    bars = bars
                )

                val oneDay = HistoryAnalytics.series(
                    snapshot,
                    HistoryPeriod.ONE_DAY,
                    now
                )

                val fiveDays = HistoryAnalytics.series(
                    snapshot,
                    HistoryPeriod.FIVE_DAYS,
                    now
                )

                assertEquals(2, oneDay.bars.size)
                assertEquals(3, fiveDays.bars.size)
            }
        }
}
