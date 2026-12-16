package com.example.curtrack

import com.example.curtrack.data.local.QuoteCache
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.repository.CurrencyRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.Instant

class CurrencyRepositoryCacheTest {

    private var now = Instant.parse(
        "2026-12-08T18:00:00Z"
    ).epochSecond

    private fun sample(
        usdTry: Double = 50.0,
        timestamp: Long = now - 10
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
                marketState = "open",
                stale = false
            )
        }
    }

    private class FakeApi(
        var response: Map<String, BiquoteQuoteDto?>
    ) : BiquoteApi {

        var failure: Exception? = null

        var callCount = 0

        override suspend fun latest(
            symbols: List<String>
        ): Map<String, BiquoteQuoteDto?> {

            callCount++

            failure?.let { throw it }

            return response
        }
    }

    private class FakeCache(
        var stored: Map<String, BiquoteQuoteDto?>? = null
    ) : QuoteCache {

        var readFailure: Exception? = null

        var writeFailure: Exception? = null

        var readCount = 0

        var writeCount = 0

        override suspend fun read():
            Map<String, BiquoteQuoteDto?>? {

            readCount++

            readFailure?.let { throw it }

            return stored?.toMap()
        }

        override suspend fun write(
            quotes: Map<String, BiquoteQuoteDto?>
        ) {

            writeCount++

            writeFailure?.let { throw it }

            stored = quotes.toMap()
        }
    }

    @Test
    fun cached_restoresDataWithoutNetworkRequest() =
        runTest {

            val api = FakeApi(sample())

            val cache = FakeCache(sample())

            val repository = CurrencyRepository(
                api = api,
                cache = cache,
                clock = { now }
            )

            val restored = requireNotNull(
                repository.cached()
            )

            assertEquals(8, restored.rates.size)

            assertEquals(
                50.0,
                restored.tryRates["USD"]!!,
                0.000001
            )

            assertEquals(0, api.callCount)

            assertEquals(1, cache.readCount)
        }

    @Test
    fun refresh_savesDataForNewRepositoryInstance() =
        runTest {

            val api = FakeApi(sample())

            val cache = FakeCache()

            val firstRepository = CurrencyRepository(
                api = api,
                cache = cache,
                clock = { now }
            )

            val original = firstRepository.refresh()

            assertEquals(1, cache.writeCount)

            assertNotNull(cache.stored)

            val offlineApi = FakeApi(
                emptyMap()
            ).apply {

                failure = IOException("Offline")
            }

            val reopenedRepository = CurrencyRepository(
                api = offlineApi,
                cache = cache,
                clock = { now }
            )

            val restored = requireNotNull(
                reopenedRepository.cached()
            )

            assertEquals(original.rates, restored.rates)

            assertEquals(
                original.lastUpdated,
                restored.lastUpdated
            )

            try {

                reopenedRepository.refresh()

                fail("Expected network failure.")

            } catch (_: IOException) {
                // Expected.
            }

            assertEquals(
                restored,
                reopenedRepository.cached()
            )
        }

    @Test
    fun cached_marksPersistedOldQuotesAsStale() =
        runTest {

            val cache = FakeCache(sample())

            now += 300

            val repository = CurrencyRepository(
                api = FakeApi(emptyMap()),
                cache = cache,
                clock = { now }
            )

            val restored = requireNotNull(
                repository.cached()
            )

            assertTrue(
                restored.tryQuotes.values.all {
                    it.isStale
                }
            )
        }

    @Test
    fun cached_ignoresInvalidCache() = runTest {

        val cache = FakeCache(
            sample() - "USDTRY"
        )

        val repository = CurrencyRepository(
            api = FakeApi(sample()),
            cache = cache,
            clock = { now }
        )

        assertNull(repository.cached())

        val updated = repository.refresh()

        assertEquals(8, updated.rates.size)

        assertEquals(1, cache.writeCount)
    }

    @Test
    fun cached_recoversFromCacheReadFailure() =
        runTest {

            val cache = FakeCache().apply {

                readFailure = IOException(
                    "Unreadable cache"
                )
            }

            val repository = CurrencyRepository(
                api = FakeApi(sample()),
                cache = cache,
                clock = { now }
            )

            assertNull(repository.cached())

            assertEquals(
                8,
                repository.refresh().rates.size
            )

            assertEquals(1, cache.readCount)

            assertEquals(1, cache.writeCount)
        }

    @Test
    fun refresh_preservesValidNetworkDataOnWriteFailure() =
        runTest {

            val previous = sample(
                usdTry = 50.0,
                timestamp = now - 20
            )

            val cache = FakeCache(previous).apply {

                writeFailure = IOException(
                    "Storage unavailable"
                )
            }

            val repository = CurrencyRepository(
                api = FakeApi(sample(55.0)),
                cache = cache,
                clock = { now }
            )

            val result = repository.refresh()

            assertEquals(
                55.0,
                result.tryRates["USD"]!!,
                0.000001
            )

            assertEquals(
                result,
                repository.cached()
            )

            assertEquals(
                previous,
                cache.stored
            )
        }

    @Test
    fun refresh_doesNotOverwriteCacheWithInvalidData() =
        runTest {

            val previous = sample()

            val cache = FakeCache(previous)

            val repository = CurrencyRepository(
                api = FakeApi(emptyMap()),
                cache = cache,
                clock = { now }
            )

            try {

                repository.refresh()

                fail("Invalid response accepted.")

            } catch (_: IllegalStateException) {
                // Expected.
            }

            assertEquals(0, cache.writeCount)

            assertEquals(previous, cache.stored)

            assertNotNull(repository.cached())
        }

    @Test
    fun refresh_rejectsDataOlderThanPersistedSnapshot() =
        runTest {

            val previous = sample(
                timestamp = now - 5
            )

            val cache = FakeCache(previous)

            val api = FakeApi(
                sample(
                    usdTry = 49.0,
                    timestamp = now - 60
                )
            )

            val repository = CurrencyRepository(
                api = api,
                cache = cache,
                clock = { now }
            )

            try {

                repository.refresh()

                fail("Older data accepted.")

            } catch (_: IllegalStateException) {
                // Expected.
            }

            assertEquals(0, cache.writeCount)

            assertEquals(previous, cache.stored)

            assertEquals(
                50.0,
                repository.cached()!!
                    .tryRates["USD"]!!,
                0.000001
            )
        }

    @Test
    fun refresh_retainsRegressedQuoteAcrossRestart() = runTest {

        val api = FakeApi(sample())
        val cache = FakeCache()
        val repository = CurrencyRepository(api, cache) { now }
        repository.refresh()

        val changed = sample(timestamp = now - 5).toMutableMap()
        changed["USDJPY"] = changed.getValue("USDJPY")!!.copy(
            timestamp = Instant.ofEpochSecond(now - 60).toString(),
            mid = 100.0
        )
        api.response = changed
        val updated = repository.refresh()

        val reopened = CurrencyRepository(api, cache) { now }
        val restored = requireNotNull(reopened.cached())

        assertEquals(updated, restored)
        assertEquals(150.0, restored.quotes.getValue("USDJPY").mid, 1e-9)
        assertTrue(restored.tryQuotes.getValue("JPY").isStale)
        assertEquals(now - 5, restored.tryQuotes.getValue("USD").lastUpdated)
        assertEquals(2, cache.writeCount)
    }

    @Test
    fun cached_readsPersistentStorageOnlyOnce() =
        runTest {

            val cache = FakeCache(sample())

            val repository = CurrencyRepository(
                api = FakeApi(sample()),
                cache = cache,
                clock = { now }
            )

            repeat(5) {

                assertNotNull(repository.cached())
            }

            repository.refresh()

            assertEquals(1, cache.readCount)
        }
}
