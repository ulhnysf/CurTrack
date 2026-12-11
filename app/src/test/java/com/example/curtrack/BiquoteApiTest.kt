package com.example.curtrack

import com.example.curtrack.data.remote.RetrofitInstance
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import java.util.concurrent.TimeUnit

class BiquoteApiTest {

    private val symbols = listOf(
        "USDTRY",
        "EURUSD",
        "GBPUSD",
        "USDJPY",
        "USDCHF",
        "USDCAD",
        "AUDUSD",
        "EURTRY",
        "GBPTRY"
    )

    @Test
    fun latest_sendsAllSymbolsAndParsesResponse() {
        runBlocking {
            MockWebServer().use { server ->
                server.start()

                val json = symbols.joinToString(
                    prefix = "{",
                    postfix = "}"
                ) { symbol ->
                    """
                    "$symbol": {
                        "symbol": "$symbol",
                        "mid": 1.5,
                        "bid": 1.4,
                        "ask": 1.6,
                        "high": 1.7,
                        "low": 1.3,
                        "dayDiffPercent": 0.25,
                        "timestamp": "2026-12-08T17:30:54Z",
                        "marketState": "open",
                        "stale": false,
                        "direction": "UP",
                        "source": "Test Source"
                    }
                    """.trimIndent()
                }

                server.enqueue(
                    MockResponse()
                        .setResponseCode(200)
                        .setHeader(
                            "Content-Type",
                            "application/json"
                        )
                        .setBody(json)
                )

                val api = RetrofitInstance.createApi(
                    server.url("/").toString()
                )

                val result = api.latest(symbols)

                assertEquals(9, result.size)
                assertEquals(
                    symbols.toSet(),
                    result.keys
                )

                val quote = requireNotNull(
                    result["USDTRY"]
                )

                assertEquals("USDTRY", quote.symbol)
                assertEquals(1.5, quote.mid!!, 0.000001)
                assertEquals(1.4, quote.bid!!, 0.000001)
                assertEquals(1.6, quote.ask!!, 0.000001)
                assertEquals(
                    0.25,
                    quote.dayDiffPercent!!,
                    0.000001
                )
                assertEquals(
                    "2026-12-08T17:30:54Z",
                    quote.timestamp
                )
                assertEquals("open", quote.marketState)
                assertEquals(false, quote.stale)

                val request = requireNotNull(
                    server.takeRequest(
                        2,
                        TimeUnit.SECONDS
                    )
                )

                val url = requireNotNull(
                    request.requestUrl
                )

                assertEquals("GET", request.method)
                assertEquals(
                    "/api/latest",
                    url.encodedPath
                )
                assertEquals(
                    symbols,
                    url.queryParameterValues("symbols")
                )
                assertEquals(1, server.requestCount)
            }
        }
    }

    @Test
    fun latest_handlesMissingAndNullFields() {
        runBlocking {
            MockWebServer().use { server ->
                server.start()

                val json = """
                    {
                        "USDTRY": {
                            "symbol": "USDTRY",
                            "mid": 51.0
                        },
                        "EURUSD": null
                    }
                """.trimIndent()

                server.enqueue(
                    MockResponse()
                        .setResponseCode(200)
                        .setHeader(
                            "Content-Type",
                            "application/json"
                        )
                        .setBody(json)
                )

                val api = RetrofitInstance.createApi(
                    server.url("/").toString()
                )

                val result = api.latest(symbols)

                val quote = requireNotNull(
                    result["USDTRY"]
                )

                assertEquals(
                    51.0,
                    quote.mid!!,
                    0.000001
                )
                assertNull(quote.bid)
                assertNull(quote.ask)
                assertNull(quote.timestamp)
                assertNull(quote.stale)
                assertTrue(
                    result.containsKey("EURUSD")
                )
                assertNull(result["EURUSD"])
                assertFalse(
                    result.containsKey("GBPUSD")
                )
            }
        }
    }

    @Test
    fun latest_throwsHttpExceptionOnServerError() {
        runBlocking {
            MockWebServer().use { server ->
                server.start()

                server.enqueue(
                    MockResponse()
                        .setResponseCode(503)
                        .setBody(
                            "Service Unavailable"
                        )
                )

                val api = RetrofitInstance.createApi(
                    server.url("/").toString()
                )

                try {
                    api.latest(symbols)
                    fail("Expected HTTP 503 error")
                } catch (exception: HttpException) {
                    assertEquals(
                        503,
                        exception.code()
                    )
                }
            }
        }
    }
}
