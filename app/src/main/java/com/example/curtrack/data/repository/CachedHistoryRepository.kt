package com.example.curtrack.data.repository

import com.example.curtrack.data.local.HistoryCache
import com.example.curtrack.model.HistoryLoadResult
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.HistorySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import kotlin.coroutines.coroutineContext

class CachedHistoryRepository(
    private val remote: HistoryRepository = HistoryRepository(),
    private val cache: HistoryCache,
    private val clock: () -> Long = {
        Instant.now().epochSecond
    }
) {

    private val mutex = Mutex()

    private suspend fun readCache(
        request: HistoryRequest
    ): HistorySnapshot? {

        return try {

            cache.read(request)

        } catch (error: CancellationException) {

            throw error

        } catch (_: Exception) {

            null
        }
    }

    suspend fun cachedHistory(
        request: HistoryRequest
    ): HistorySnapshot? = mutex.withLock {

        readCache(request)
    }

    suspend fun refreshHistory(
        request: HistoryRequest
    ): HistoryLoadResult = mutex.withLock {

        val cached = readCache(request)

        val snapshot = try {

            val bars = remote.loadHistory(
                currency = request.currency,
                interval = request.interval,
                limit = request.limit
            )

            check(
                bars.size in 1..(request.limit + 1)
            )

            if (cached != null) {

                check(
                    bars.last().openTime >=
                        cached.bars.last().openTime
                ) {
                    "Historical data timestamp regressed."
                }
            }

            val mergedBars = (
                cached?.bars.orEmpty() + bars
            )
                .associateBy { it.openTime }
                .values
                .sortedBy { it.openTime }
                .takeLast(request.limit + 1)

            HistorySnapshot(
                request = request,
                fetchedAt = clock(),
                bars = mergedBars
            )

        } catch (error: CancellationException) {

            throw error

        } catch (error: Exception) {

            if (cached != null) {

                coroutineContext.ensureActive()

                return@withLock HistoryLoadResult(
                    snapshot = cached,
                    isFromCache = true,
                    isPersisted = true
                )
            }

            throw error
        }

        coroutineContext.ensureActive()

        val persisted = try {

            cache.write(snapshot)

            true

        } catch (error: CancellationException) {

            throw error

        } catch (_: Exception) {

            false
        }

        coroutineContext.ensureActive()

        HistoryLoadResult(
            snapshot = snapshot,
            isFromCache = false,
            isPersisted = persisted
        )
    }
}
