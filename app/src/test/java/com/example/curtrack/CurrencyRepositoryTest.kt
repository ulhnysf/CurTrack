package com.example.curtrack

import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.repository.CurrencyRepository
import com.example.curtrack.domain.QuoteNormalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.Instant

class CurrencyRepositoryTest {

    private var now = Instant.parse(
        "2026-12-08T18:00:00Z"
    ).epochSecond

    private fun sample():
        Map<String, BiquoteQuoteDto?> {

        val prices = mapOf(
            "USDTRY" to 50.0,
            "EURUSD" to 1.2,
            "GBPUSD" to 1.4,
            "USDJPY" to 150.0,
            "USDCHF" to 0.8,
            "USDCAD" to 1.25,
            "AUDUSD" to 0.65,
            "EURTRY" to 61.0,
            "GBPTRY" to 71.0
        )

        return prices.mapValues { (symbol, mid) ->

            BiquoteQuoteDto(
                symbol = symbol,
                mid = mid,
                bid = mid * 0.999,
                ask = mid * 1.001,
                timestamp = Instant.ofEpochSecond(
                    now - 10
                ).toString(),
                stale = false,
                marketState = "open"
            )
        }
    }

    private class FakeApi(
        var response: Map<String, BiquoteQuoteDto?>
    ) : BiquoteApi {

        var failure: Exception? = null

        var callCount = 0

        var requestedSymbols = emptyList<String>()

        override suspend fun latest(
            symbols: List<String>
        ): Map<String, BiquoteQuoteDto?> {

            callCount++

            requestedSymbols = symbols

            failure?.let { throw it }

            return response
        }
    }

    @Test
    fun cached_returnsNullBeforeFirstRefresh() {

        runBlocking {

            val repository = CurrencyRepository(
                FakeApi(sample())
            ) { now }

            assertNull(repository.cached())
        }
    }

    @Test
    fun refresh_requestsAndCachesValidRates() {

        runBlocking {

            val api = FakeApi(sample())

            val repository = CurrencyRepository(
                api
            ) { now }

            val snapshot = repository.refresh()

            assertEquals(1, api.callCount)

            assertEquals(
                QuoteNormalizer.symbols,
                api.requestedSymbols
            )

            assertEquals(
                50.0,
                snapshot.rates["TRY"]!!,
                0.000001
            )

            assertEquals(
                61.0,
                snapshot.tryRates["EUR"]!!,
                0.000001
            )

            assertEquals(
                snapshot,
                repository.cached()
            )
        }
    }

    @Test
    fun refresh_preservesCacheAfterNetworkFailure() {

        runBlocking {

            val api = FakeApi(sample())

            val repository = CurrencyRepository(
                api
            ) { now }

            val previous = repository.refresh()

            api.failure = IOException(
                "Network unavailable"
            )

            try {

                repository.refresh()

                fail("Expected network error.")

            } catch (_: IOException) {
                // Expected.
            }

            assertEquals(
                previous,
                repository.cached()
            )
        }
    }

    @Test
    fun refresh_preservesCacheAfterInvalidResponse() {

        runBlocking {

            val api = FakeApi(sample())

            val repository = CurrencyRepository(
                api
            ) { now }

            val previous = repository.refresh()

            api.response = emptyMap()

            try {

                repository.refresh()

                fail("Expected invalid response error.")

            } catch (_: IllegalStateException) {
                // Expected.
            }

            assertEquals(
                previous,
                repository.cached()
            )
        }
    }

    @Test
    fun cached_marksOldPricesAsStale() {

        runBlocking {

            val api = FakeApi(sample())

            val repository = CurrencyRepository(
                api
            ) { now }

            repository.refresh()

            now += 300

            val cached = requireNotNull(
                repository.cached()
            )

            assertTrue(
                cached.tryQuotes.values.all {
                    it.isStale
                }
            )

            assertEquals(1, api.callCount)
        }
    }

    @Test
    fun refresh_propagatesCancellation() {

        runBlocking {

            val api = FakeApi(sample())

            val repository = CurrencyRepository(
                api
            ) { now }

            val previous = repository.refresh()

            api.failure = CancellationException(
                "Request cancelled"
            )

            try {

                repository.refresh()

                fail("Expected cancellation.")

            } catch (_: CancellationException) {
                // Expected.
            }

            assertEquals(
                previous,
                repository.cached()
            )
        }
    }
}
