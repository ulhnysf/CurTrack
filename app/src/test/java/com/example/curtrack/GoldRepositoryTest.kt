package com.example.curtrack

import com.example.curtrack.data.local.QuoteCache
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.repository.GoldRepository
import com.example.curtrack.domain.GoldQuoteNormalizer
import com.example.curtrack.model.GoldInstrument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.Instant

class GoldRepositoryTest {

    private val now =
        Instant.parse("2026-12-14T14:50:00Z")
            .epochSecond

    private class FakeApi : BiquoteApi {

        var response:
            Map<String, BiquoteQuoteDto?> = emptyMap()

        var failure: Exception? = null

        val requests =
            mutableListOf<List<String>>()

        override suspend fun latest(
            symbols: List<String>
        ): Map<String, BiquoteQuoteDto?> {

            requests.add(symbols)

            failure?.let { throw it }

            return response
        }
    }

    private class FakeCache : QuoteCache {

        var records:
            Map<String, BiquoteQuoteDto?>? = null

        var readFailure: Exception? = null

        var writeFailure: Exception? = null

        var writes = 0

        override suspend fun read():
            Map<String, BiquoteQuoteDto?>? {

            readFailure?.let { throw it }

            return records
        }

        override suspend fun write(
            quotes: Map<String, BiquoteQuoteDto?>
        ) {

            writeFailure?.let { throw it }

            records = quotes.toMap()

            writes++
        }
    }

    private val api = FakeApi()

    private val cache = FakeCache()

    private fun repository() =
        GoldRepository(
            api = api,
            cache = cache,
            clock = { now }
        )

    private fun dto(
        instrument: GoldInstrument,
        price: Double = 6000.0,
        time: Long = now
    ): BiquoteQuoteDto {

        return BiquoteQuoteDto(
            symbol = instrument.symbol,
            mid = price,
            bid = price - 1.0,
            ask = price + 1.0,
            timestamp = Instant.ofEpochSecond(
                time
            ).toString(),
            source = instrument.providerSource,
            marketState = "open",
            stale = false
        )
    }

    private fun allQuotes():
        Map<String, BiquoteQuoteDto?> {

        return GoldInstrument.entries.associate {
            it.symbol to dto(it)
        }
    }

    @Test
    fun allGoldQuotesAreRequestedAndPersisted() =
        runTest {

            api.response = allQuotes()

            val result = repository().refreshGold()

            assertEquals(3, result.quotes.size)

            assertTrue(result.isComplete)
            assertTrue(result.isPersisted)
            assertFalse(result.isFromCache)

            assertEquals(1, api.requests.size)

            assertEquals(
                GoldQuoteNormalizer.symbols,
                api.requests.single()
            )

            assertEquals(1, cache.writes)

            assertEquals(
                allQuotes(),
                cache.records
            )
        }

    @Test
    fun partialResponseRetainsOnlyMissingProducts() =
        runTest {

            val repo = repository()

            api.response = allQuotes()

            repo.refreshGold()

            val gram = GoldInstrument.GRAM

            api.response = mapOf(
                gram.symbol to dto(gram, 6100.0)
            )

            val result = repo.refreshGold()

            assertTrue(result.isComplete)

            assertEquals(
                setOf(
                    GoldInstrument.OUNCE,
                    GoldInstrument.QUARTER
                ),
                result.retained
            )

            val gramQuote = requireNotNull(
                result.quotes[gram]
            )

            assertEquals(6100.0, gramQuote.mid, 1e-8)

            assertFalse(gramQuote.isStale)

            assertTrue(
                requireNotNull(
                    result.quotes[GoldInstrument.OUNCE]
                ).isStale
            )

            assertEquals(3, cache.records?.size)
        }

    @Test
    fun firstPartialResponseDoesNotInventMissingPrices() =
        runTest {

            val ounce = GoldInstrument.OUNCE

            api.response = mapOf(
                ounce.symbol to dto(
                    ounce,
                    price = 3687.572
                )
            )

            val result = repository().refreshGold()

            assertEquals(1, result.quotes.size)

            assertFalse(result.isComplete)

            assertEquals(
                setOf(
                    GoldInstrument.GRAM,
                    GoldInstrument.QUARTER
                ),
                result.missing
            )
        }

    @Test
    fun offlineRestartRestoresPersistedGoldQuotes() =
        runTest {

            api.response = allQuotes()

            repository().refreshGold()

            api.failure = IOException("Offline")

            val reopened = repository()

            val cached = requireNotNull(
                reopened.cachedGold()
            )

            assertEquals(3, cached.quotes.size)

            assertTrue(cached.isFromCache)

            val result = reopened.refreshGold()

            assertTrue(result.isPersisted)

            assertEquals(
                GoldInstrument.entries.toSet(),
                result.retained
            )

            assertTrue(
                result.quotes.values.all {
                    it.isStale
                }
            )
        }

    @Test
    fun offlineWithoutCacheDoesNotCreatePrices() =
        runTest {

            api.failure = IOException("Offline")

            val repo = repository()

            assertNull(repo.cachedGold())

            try {

                repo.refreshGold()

                fail("Offline request should fail.")

            } catch (error: IOException) {

                assertEquals("Offline", error.message)
            }
        }

    @Test
    fun olderTimestampCannotOverwriteNewerQuote() =
        runTest {

            val gram = GoldInstrument.GRAM

            val repo = repository()

            api.response = mapOf(
                gram.symbol to dto(
                    gram,
                    price = 6100.0
                )
            )

            repo.refreshGold()

            api.response = mapOf(
                gram.symbol to dto(
                    gram,
                    price = 5000.0,
                    time = now - 1
                )
            )

            val result = repo.refreshGold()

            assertEquals(
                6100.0,
                requireNotNull(
                    result.quotes[gram]
                ).mid,
                1e-8
            )

            assertTrue(gram in result.retained)

            assertEquals(1, cache.writes)
        }

    @Test
    fun cacheReadFailureDoesNotBlockOnlinePrices() =
        runTest {

            cache.readFailure =
                IOException("Invalid cache")

            api.response = allQuotes()

            val result = repository().refreshGold()

            assertTrue(result.isComplete)

            assertTrue(result.isPersisted)

            assertFalse(result.isFromCache)
        }

    @Test
    fun diskWriteFailureKeepsValidPricesInMemory() =
        runTest {

            api.response = allQuotes()

            cache.writeFailure =
                IOException("Disk error")

            val repo = repository()

            val online = repo.refreshGold()

            assertTrue(online.isComplete)

            assertFalse(online.isPersisted)

            assertFalse(online.isFromCache)

            api.failure = IOException("Offline")

            val offline = repo.refreshGold()

            assertTrue(offline.isComplete)

            assertTrue(offline.isFromCache)

            assertFalse(offline.isPersisted)
        }

    @Test
    fun cancelledRefreshDoesNotBecomeCachedSuccess() =
        runTest {

            val repo = repository()

            api.response = allQuotes()

            repo.refreshGold()

            api.failure =
                CancellationException("Cancelled")

            try {

                repo.refreshGold()

                fail("Cancellation was swallowed.")

            } catch (error: CancellationException) {

                assertEquals(
                    "Cancelled",
                    error.message
                )
            }
        }

    @Test
    fun olderSubsecondTimestampIsRejected() =
        runTest {

            val gram = GoldInstrument.GRAM

            val repo = repository()

            api.response = mapOf(
                gram.symbol to dto(
                    gram,
                    price = 6100.0
                ).copy(
                    timestamp = Instant.ofEpochSecond(
                        now - 1,
                        900_000_000
                    ).toString()
                )
            )

            repo.refreshGold()

            api.response = mapOf(
                gram.symbol to dto(
                    gram,
                    price = 6000.0
                ).copy(
                    timestamp = Instant.ofEpochSecond(
                        now - 1,
                        100_000_000
                    ).toString()
                )
            )

            val result = repo.refreshGold()

            assertEquals(
                6100.0,
                requireNotNull(
                    result.quotes[gram]
                ).mid,
                1e-8
            )

            assertTrue(gram in result.retained)

            assertEquals(1, cache.writes)
        }
}
