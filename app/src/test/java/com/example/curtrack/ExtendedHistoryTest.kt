package com.example.curtrack

import com.example.curtrack.data.model.BiquoteBarDto
import com.example.curtrack.data.model.BiquoteHistoryDto
import com.example.curtrack.data.remote.BiquoteHistoryApi
import com.example.curtrack.data.repository.HistoryRepository
import com.example.curtrack.model.HistoryRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class ExtendedHistoryTest {

    private val now =
        Instant.parse("2026-12-14T18:00:00Z")
            .epochSecond

    private class FakeApi : BiquoteHistoryApi {

        val calls =
            mutableListOf<Triple<String, String, Int>>()

        var response = BiquoteHistoryDto()

        override suspend fun history(
            symbol: String,
            interval: String,
            limit: Int
        ): BiquoteHistoryDto {

            calls.add(
                Triple(symbol, interval, limit)
            )

            return response
        }
    }

    private fun bar(
        open: Double = 10.0,
        high: Double = 12.0,
        low: Double = 8.0,
        close: Double = 11.0
    ): BiquoteBarDto {

        return BiquoteBarDto(
            openTime = Instant.ofEpochSecond(
                now - 3600
            ).toString(),
            open = open,
            high = high,
            low = low,
            close = close,
            isOpen = false
        )
    }

    @Test
    fun allNewCurrenciesSupportBothIntervals() {

        for (code in listOf("QAR", "SAR", "ZAR")) {

            assertEquals(
                200,
                HistoryRequest(code, "1h").limit
            )

            assertEquals(
                45,
                HistoryRequest(code, "1d").limit
            )
        }
    }

    @Test
    fun historyUsesCorrectSymbolsForAllNewCurrencies() =
        runTest {

            val api = FakeApi().apply {

                response = BiquoteHistoryDto(
                    bars = listOf(bar())
                )
            }

            val repository = HistoryRepository(
                api = api,
                clock = { now }
            )

            val expected = mapOf(
                "QAR" to "QARTRY_HKN",
                "SAR" to "SARTRY_HKN",
                "ZAR" to "TRYZAR"
            )

            for ((code, symbol) in expected) {

                for (interval in listOf("1h", "1d")) {

                    val request =
                        HistoryRequest(code, interval)

                    val result = repository.loadHistory(
                        currency = code,
                        interval = interval,
                        limit = request.limit
                    )

                    assertEquals(1, result.size)

                    assertEquals(
                        Triple(
                            symbol,
                            interval,
                            request.limit
                        ),
                        api.calls.last()
                    )
                }
            }

            assertEquals(6, api.calls.size)
        }

    @Test
    fun directHistoryPricesAreNotInverted() =
        runTest {

            val api = FakeApi().apply {

                response = BiquoteHistoryDto(
                    bars = listOf(bar())
                )
            }

            val repository = HistoryRepository(
                api = api,
                clock = { now }
            )

            for (code in listOf("QAR", "SAR")) {

                val result = repository.loadHistory(
                    currency = code,
                    interval = "1h",
                    limit = 200
                ).single()

                assertEquals(10.0, result.open, 1e-9)
                assertEquals(12.0, result.high, 1e-9)
                assertEquals(8.0, result.low, 1e-9)
                assertEquals(11.0, result.close, 1e-9)
            }
        }

    @Test
    fun zarHistoryInvertsAllPricesCorrectly() =
        runTest {

            val api = FakeApi().apply {

                response = BiquoteHistoryDto(
                    bars = listOf(
                        bar(
                            open = 0.25,
                            high = 0.30,
                            low = 0.20,
                            close = 0.28
                        )
                    )
                )
            }

            val repository = HistoryRepository(
                api = api,
                clock = { now }
            )

            val result = repository.loadHistory(
                currency = "ZAR",
                interval = "1h",
                limit = 200
            ).single()

            assertEquals(
                1.0 / 0.25,
                result.open,
                1e-9
            )

            assertEquals(
                1.0 / 0.20,
                result.high,
                1e-9
            )

            assertEquals(
                1.0 / 0.30,
                result.low,
                1e-9
            )

            assertEquals(
                1.0 / 0.28,
                result.close,
                1e-9
            )

            assertTrue(
                result.high >= result.open &&
                    result.high >= result.close &&
                    result.low <= result.open &&
                    result.low <= result.close
            )
        }

    @Test
    fun excludedCurrenciesRemainUnsupported() {

        for (
            code in listOf(
                "DKK", "KWD", "JOD", "AED", "NZD"
            )
        ) {

            val failure = runCatching {
                HistoryRequest(code, "1h")
            }.exceptionOrNull()

            assertTrue(
                failure is IllegalArgumentException
            )
        }
    }
}
