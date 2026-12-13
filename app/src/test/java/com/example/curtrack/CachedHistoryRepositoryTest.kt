package com.example.curtrack

import com.example.curtrack.data.local.HistoryCache
import com.example.curtrack.data.model.BiquoteBarDto
import com.example.curtrack.data.model.BiquoteHistoryDto
import com.example.curtrack.data.remote.BiquoteHistoryApi
import com.example.curtrack.data.repository.CachedHistoryRepository
import com.example.curtrack.data.repository.HistoryRepository
import com.example.curtrack.model.HistoricalBar
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.HistorySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.Instant

class CachedHistoryRepositoryTest {

    private val now =
        Instant.parse("2026-12-13T18:00:00Z").epochSecond

    private val request = HistoryRequest("USD", "1h")

    private class FakeApi : BiquoteHistoryApi {

        var response = BiquoteHistoryDto()
        var failure: Exception? = null
        var calls = 0

        override suspend fun history(
            symbol: String,
            interval: String,
            limit: Int
        ): BiquoteHistoryDto {

            calls++

            failure?.let { throw it }

            return response
        }
    }

    private class FakeCache : HistoryCache {

        val snapshots =
            mutableMapOf<HistoryRequest, HistorySnapshot>()

        var readFailure: Exception? = null
        var writeFailure: Exception? = null

        override suspend fun read(
            request: HistoryRequest
        ): HistorySnapshot? {

            readFailure?.let { throw it }

            return snapshots[request]
        }

        override suspend fun write(
            snapshot: HistorySnapshot
        ) {

            writeFailure?.let { throw it }

            snapshots[snapshot.request] = snapshot
        }
    }

    private val api = FakeApi()
    private val cache = FakeCache()

    private val repository = CachedHistoryRepository(
        remote = HistoryRepository(
            api = api,
            clock = { now }
        ),
        cache = cache,
        clock = { now }
    )

    private fun bar(
        hoursAgo: Long,
        price: Double = 51.0
    ): HistoricalBar {

        return HistoricalBar(
            openTime = now - hoursAgo * 3600L,
            open = price,
            high = price + 1.0,
            low = price - 1.0,
            close = price,
            isOpen = false
        )
    }

    private fun response(
        vararg bars: HistoricalBar
    ): BiquoteHistoryDto {

        return BiquoteHistoryDto(
            bars = bars.map {
                BiquoteBarDto(
                    openTime = Instant.ofEpochSecond(
                        it.openTime
                    ).toString(),
                    open = it.open,
                    high = it.high,
                    low = it.low,
                    close = it.close,
                    isOpen = it.isOpen
                )
            }
        )
    }

    private fun seedCache(
        vararg bars: HistoricalBar
    ): HistorySnapshot {

        val snapshot = HistorySnapshot(
            request = request,
            fetchedAt = now - 60,
            bars = bars.toList()
        )

        cache.snapshots[request] = snapshot

        return snapshot
    }

    @Test
    fun successfulRefreshPersistsHistory() = runTest {

        api.response = response(bar(2), bar(1))

        val result = repository.refreshHistory(request)

        assertFalse(result.isFromCache)
        assertTrue(result.isPersisted)
        assertEquals(2, result.snapshot.bars.size)
        assertEquals(now, result.snapshot.fetchedAt)

        assertEquals(
            result.snapshot,
            cache.snapshots[request]
        )
    }

    @Test
    fun cachedHistoryDoesNotRequireNetwork() = runTest {

        val saved = seedCache(bar(2), bar(1))

        assertEquals(
            saved,
            repository.cachedHistory(request)
        )

        assertEquals(0, api.calls)
    }

    @Test
    fun networkFailureReturnsPersistentHistory() = runTest {

        val saved = seedCache(bar(2), bar(1))

        api.failure = IOException("Offline")

        val result = repository.refreshHistory(request)

        assertTrue(result.isFromCache)
        assertTrue(result.isPersisted)
        assertEquals(saved, result.snapshot)
    }

    @Test
    fun networkFailureWithoutCacheIsPropagated() = runTest {

        api.failure = IOException("Offline")

        try {
            repository.refreshHistory(request)
            fail("Network failure was ignored.")
        } catch (error: IOException) {
            assertEquals("Offline", error.message)
        }
    }

    @Test
    fun olderHistoryDoesNotReplaceNewerCache() = runTest {

        val saved = seedCache(bar(2), bar(1))

        api.response = response(bar(5), bar(4))

        val result = repository.refreshHistory(request)

        assertTrue(result.isFromCache)
        assertEquals(saved, result.snapshot)
        assertEquals(saved, cache.snapshots[request])
    }

    @Test
    fun partialResponsePreservesPreviousBars() = runTest {

        seedCache(bar(3), bar(2))

        api.response = response(
            bar(2, 53.0),
            bar(1, 54.0)
        )

        val result = repository.refreshHistory(request)
        val bars = result.snapshot.bars

        assertEquals(3, bars.size)

        assertEquals(bar(3), bars[0])
        assertEquals(bar(2, 53.0), bars[1])
        assertEquals(bar(1, 54.0), bars[2])

        assertTrue(result.isPersisted)
    }

    @Test
    fun mergedHistoryRespectsSizeLimit() = runTest {

        seedCache(
            *(201L downTo 1L)
                .map { bar(it) }
                .toTypedArray()
        )

        api.response = response(bar(0))

        val result = repository.refreshHistory(request)

        assertEquals(201, result.snapshot.bars.size)
        assertEquals(bar(200), result.snapshot.bars.first())
        assertEquals(bar(0), result.snapshot.bars.last())
    }

    @Test
    fun cacheWriteFailureDoesNotDiscardNetworkHistory() = runTest {

        api.response = response(bar(2), bar(1))

        cache.writeFailure = IOException("Disk error")

        val result = repository.refreshHistory(request)

        assertFalse(result.isFromCache)
        assertFalse(result.isPersisted)
        assertEquals(2, result.snapshot.bars.size)
    }

    @Test
    fun corruptedCacheDoesNotPreventNetworkRefresh() = runTest {

        cache.readFailure = IOException("Invalid cache")

        api.response = response(bar(2), bar(1))

        val result = repository.refreshHistory(request)

        assertFalse(result.isFromCache)
        assertTrue(result.isPersisted)
        assertEquals(2, result.snapshot.bars.size)
    }

    @Test
    fun cancellationIsNotConvertedIntoCachedSuccess() = runTest {

        seedCache(bar(2), bar(1))

        api.failure = CancellationException("Cancelled")

        try {
            repository.refreshHistory(request)
            fail("Cancellation was swallowed.")
        } catch (error: CancellationException) {
            assertEquals("Cancelled", error.message)
        }
    }

    @Test
    fun cacheEntriesAreSeparatedByCurrencyAndInterval() = runTest {

        seedCache(bar(2), bar(1))

        assertNull(
            repository.cachedHistory(
                HistoryRequest("EUR", "1h")
            )
        )

        assertNull(
            repository.cachedHistory(
                HistoryRequest("USD", "1d")
            )
        )
    }
}
