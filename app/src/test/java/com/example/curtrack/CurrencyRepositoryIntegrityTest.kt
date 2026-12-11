package com.example.curtrack

import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.repository.CurrencyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CurrencyRepositoryIntegrityTest {

    private val now = Instant.parse(
        "2026-12-08T18:00:00Z"
    ).epochSecond

    private fun sample(
        timestamp: Long = now - 10,
        usdTry: Double = 50.0
    ): Map<String, BiquoteQuoteDto?> {

        val prices = mapOf(
            "USDTRY" to usdTry,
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
                    timestamp
                ).toString(),
                stale = false,
                marketState = "open"
            )
        }
    }

    private class FakeApi(
        var response: Map<String, BiquoteQuoteDto?>
    ) : BiquoteApi {

        var cancelBeforeReturn = false

        override suspend fun latest(
            symbols: List<String>
        ): Map<String, BiquoteQuoteDto?> {

            if (cancelBeforeReturn) {
                currentCoroutineContext().cancel()
            }

            return response
        }
    }

    @Test
    fun refresh_rejectsOlderSnapshot() = runTest {

        val api = FakeApi(sample())

        val repository = CurrencyRepository(
            api
        ) { now }

        val previous = repository.refresh()

        api.response = sample(
            timestamp = now - 60,
            usdTry = 49.0
        )

        try {

            repository.refresh()

            fail("Older snapshot accepted.")

        } catch (_: IllegalStateException) {
            // Expected.
        }

        assertEquals(
            previous,
            repository.cached()
        )
    }

    @Test
    fun refresh_rejectsRegressionInOneCurrency() = runTest {

        val api = FakeApi(sample())

        val repository = CurrencyRepository(
            api
        ) { now }

        val previous = repository.refresh()

        val changed = sample(
            timestamp = now - 5
        ).toMutableMap()

        changed["USDJPY"] =
            changed["USDJPY"]!!.copy(
                timestamp = Instant.ofEpochSecond(
                    now - 60
                ).toString()
            )

        api.response = changed

        try {

            repository.refresh()

            fail("Older currency quote accepted.")

        } catch (_: IllegalStateException) {
            // Expected.
        }

        assertEquals(
            previous,
            repository.cached()
        )
    }

    @Test
    fun refresh_acceptsSameTimestamp() = runTest {

        val api = FakeApi(sample())

        val repository = CurrencyRepository(
            api
        ) { now }

        val first = repository.refresh()

        val second = repository.refresh()

        assertEquals(first, second)
    }

    @Test
    fun refresh_acceptsNewerSnapshot() = runTest {

        val api = FakeApi(sample())

        val repository = CurrencyRepository(
            api
        ) { now }

        repository.refresh()

        api.response = sample(
            timestamp = now - 5,
            usdTry = 55.0
        )

        val updated = repository.refresh()

        assertEquals(
            55.0,
            updated.tryRates["USD"]!!,
            0.000001
        )

        assertEquals(
            now - 5,
            updated.lastUpdated
        )

        assertEquals(
            updated,
            repository.cached()
        )
    }

    @Test
    fun refresh_cancelledRequestCannotReplaceCache() = runTest {

        val api = FakeApi(sample())

        val repository = CurrencyRepository(
            api
        ) { now }

        val previous = repository.refresh()

        api.response = sample(
            timestamp = now - 5,
            usdTry = 55.0
        )

        api.cancelBeforeReturn = true

        var cancellationObserved = false

        val job = launch {

            try {

                repository.refresh()

                fail("Cancelled request completed.")

            } catch (exception: CancellationException) {

                cancellationObserved = true

                throw exception
            }
        }

        job.join()

        assertTrue(job.isCancelled)

        assertTrue(cancellationObserved)

        assertEquals(
            previous,
            repository.cached()
        )
    }
}
