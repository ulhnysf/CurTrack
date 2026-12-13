package com.example.curtrack

import com.example.curtrack.data.remote.RetrofitInstance
import com.example.curtrack.data.repository.HistoryRepository
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import java.time.Instant
import java.util.concurrent.TimeUnit

class HistoryRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: HistoryRepository

    private val now =
        Instant.parse("2026-12-13T18:00:00Z")
            .epochSecond

    private val validResponse = """
        {
            "bars": [
                {
                    "openTime": "2026-12-11T00:00:00Z",
                    "open": 50.0,
                    "high": 52.0,
                    "low": 49.0,
                    "close": 51.0,
                    "volume": 0,
                    "tickVolume": 150,
                    "isOpen": false
                }
            ]
        }
    """.trimIndent()

    @Before
    fun setUp() {

        server = MockWebServer()
        server.start()

        val api = RetrofitInstance.createHistoryApi(
            server.url("/").toString()
        )

        repository = HistoryRepository(
            api = api,
            clock = { now }
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun enqueueJson(body: String) {

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader(
                    "Content-Type",
                    "application/json"
                )
                .setBody(body)
        )
    }

    @Test
    fun directCurrencySymbolsAreRequestedCorrectly() = runTest {

        val currencies = listOf(
            "USD", "EUR", "GBP", "CHF", "CAD", "AUD"
        )

        for (currency in currencies) {

            enqueueJson(validResponse)

            val bars = repository.loadHistory(
                currency = currency,
                interval = "1d",
                limit = 45
            )

            assertEquals(1, bars.size)
            assertEquals(51.0, bars.single().close, 1e-8)

            val request = requireNotNull(
                server.takeRequest(2, TimeUnit.SECONDS)
            )

            assertEquals("GET", request.method)

            val url = requireNotNull(request.requestUrl)

            assertEquals(
                "/api/${currency}TRY/ohlc",
                url.encodedPath
            )

            assertEquals(
                "1d",
                url.queryParameter("interval")
            )

            assertEquals(
                "45",
                url.queryParameter("limit")
            )
        }
    }

    @Test
    fun japaneseYenUsesInverseHistory() = runTest {

        enqueueJson(
            """
            {
                "bars": [
                    {
                        "openTime": "2026-12-11T00:00:00Z",
                        "open": 3.2,
                        "high": 3.4,
                        "low": 3.0,
                        "close": 3.1,
                        "isOpen": true
                    }
                ]
            }
            """.trimIndent()
        )

        val bar = repository.loadHistory(
            currency = "JPY",
            interval = "1d",
            limit = 45
        ).single()

        val request = requireNotNull(
            server.takeRequest(2, TimeUnit.SECONDS)
        )

        assertEquals(
            "/api/TRYJPY/ohlc",
            request.requestUrl?.encodedPath
        )

        assertEquals(1.0 / 3.1, bar.close, 1e-8)
        assertEquals(1.0 / 3.0, bar.high, 1e-8)
        assertEquals(1.0 / 3.4, bar.low, 1e-8)
        assertEquals(true, bar.isOpen)
    }

    @Test
    fun hourlyHistoryParametersAreSentCorrectly() = runTest {

        enqueueJson(validResponse)

        repository.loadHistory(
            currency = "USD",
            interval = "1h",
            limit = 200
        )

        val request = requireNotNull(
            server.takeRequest(2, TimeUnit.SECONDS)
        )

        val url = requireNotNull(request.requestUrl)

        assertEquals(
            "1h",
            url.queryParameter("interval")
        )

        assertEquals(
            "200",
            url.queryParameter("limit")
        )
    }

    @Test
    fun invalidArgumentsDoNotSendNetworkRequests() = runTest {

        val invalidRequests = listOf(
            Triple("TRY", "1d", 45),
            Triple("XYZ", "1d", 45),
            Triple("USD", "invalid", 45),
            Triple("USD", "1d", 0),
            Triple("USD", "1d", 201)
        )

        for ((currency, interval, limit) in invalidRequests) {

            try {

                repository.loadHistory(
                    currency = currency,
                    interval = interval,
                    limit = limit
                )

                fail("Invalid argument was accepted.")

            } catch (_: IllegalArgumentException) {
                // Expected validation failure.
            }
        }

        assertEquals(0, server.requestCount)
    }

    @Test
    fun emptyHistoryIsRejected() = runTest {

        enqueueJson("""{"bars": []}""")

        try {

            repository.loadHistory("USD", "1d", 45)

            fail("Empty history was accepted.")

        } catch (error: IllegalStateException) {

            assertEquals(
                "Geçerli geçmiş kur verisi bulunamadı.",
                error.message
            )
        }
    }

    @Test
    fun historyWithOnlyInvalidBarsIsRejected() = runTest {

        enqueueJson(
            """
            {
                "bars": [
                    {
                        "openTime": "2026-12-11T00:00:00Z",
                        "open": 50,
                        "high": 52,
                        "low": 49,
                        "close": -1
                    }
                ]
            }
            """.trimIndent()
        )

        try {

            repository.loadHistory("USD", "1d", 45)

            fail("Invalid history was accepted.")

        } catch (error: IllegalStateException) {

            assertEquals(
                "Geçerli geçmiş kur verisi bulunamadı.",
                error.message
            )
        }
    }

    @Test
    fun httpErrorsAreNotTreatedAsValidHistory() = runTest {

        server.enqueue(
            MockResponse()
                .setResponseCode(503)
        )

        try {

            repository.loadHistory("USD", "1d", 45)

            fail("HTTP error was ignored.")

        } catch (error: HttpException) {

            assertEquals(503, error.code())
        }
    }
}
