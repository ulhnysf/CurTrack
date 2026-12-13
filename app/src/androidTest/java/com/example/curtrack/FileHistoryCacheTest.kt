package com.example.curtrack

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.curtrack.data.local.FileHistoryCache
import com.example.curtrack.model.HistoricalBar
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.HistorySnapshot
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FileHistoryCacheTest {

    private lateinit var directory: File
    private lateinit var cache: FileHistoryCache

    private val now =
        Instant.parse("2026-12-13T18:00:00Z").epochSecond

    private val request = HistoryRequest("USD", "1h")

    @Before
    fun setUp() {

        val context =
            InstrumentationRegistry.getInstrumentation()
                .targetContext

        directory = File(
            context.cacheDir,
            "history_test_${UUID.randomUUID()}"
        )

        check(directory.mkdirs())

        cache = FileHistoryCache(
            directory = directory,
            clock = { now }
        )
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    private fun snapshot(
        request: HistoryRequest = this.request,
        price: Double = 51.0
    ): HistorySnapshot {

        return HistorySnapshot(
            request = request,
            fetchedAt = now,
            bars = listOf(
                HistoricalBar(
                    openTime = now - 3600,
                    open = price,
                    high = price + 1.0,
                    low = price - 1.0,
                    close = price,
                    isOpen = true
                )
            )
        )
    }

    @Test
    fun missingFileReturnsNull() = runBlocking {

        assertNull(cache.read(request))
    }

    @Test
    fun historySurvivesNewCacheInstance() = runBlocking {

        val original = snapshot()

        cache.write(original)

        val reopened = FileHistoryCache(
            directory = directory,
            clock = { now }
        )

        assertEquals(
            original,
            reopened.read(request)
        )
    }

    @Test
    fun writeReplacesPreviousSnapshot() = runBlocking {

        cache.write(snapshot(price = 51.0))

        val updated = snapshot(price = 52.0)

        cache.write(updated)

        assertEquals(updated, cache.read(request))
    }

    @Test
    fun separateCurrenciesAndIntervalsRemainIndependent() =
        runBlocking {

            val usdHourly = snapshot()

            val usdDaily = snapshot(
                request = HistoryRequest("USD", "1d")
            )

            val jpyHourly = snapshot(
                request = HistoryRequest("JPY", "1h"),
                price = 0.317
            )

            // Keep the JPY fixture's entire OHLC range positive.
            val validJpy = jpyHourly.copy(
                bars = listOf(
                    HistoricalBar(
                        openTime = now - 3600,
                        open = 0.317,
                        high = 0.320,
                        low = 0.315,
                        close = 0.318,
                        isOpen = false
                    )
                )
            )

            cache.write(usdHourly)
            cache.write(usdDaily)
            cache.write(validJpy)

            assertEquals(
                usdHourly,
                cache.read(usdHourly.request)
            )

            assertEquals(
                usdDaily,
                cache.read(usdDaily.request)
            )

            assertEquals(
                validJpy,
                cache.read(validJpy.request)
            )
        }

    @Test
    fun malformedJsonIsRejected() = runBlocking {

        File(directory, "USD_1h.json")
            .writeText("{invalid json")

        try {
            cache.read(request)
            fail("Malformed cache was accepted.")
        } catch (_: Exception) {
            // Expected rejection.
        }
    }

    @Test
    fun invalidWritePreservesExistingHistory() = runBlocking {

        val original = snapshot()

        cache.write(original)

        val invalid = original.copy(
            bars = listOf(
                original.bars.single().copy(close = -1.0)
            )
        )

        try {
            cache.write(invalid)
            fail("Invalid history was stored.")
        } catch (_: IllegalArgumentException) {
            // Expected rejection.
        }

        assertEquals(original, cache.read(request))
    }

    @Test
    fun oversizedFileIsRejected() = runBlocking {

        File(directory, "USD_1h.json")
            .writeBytes(ByteArray(128 * 1024 + 1))

        try {
            cache.read(request)
            fail("Oversized cache was accepted.")
        } catch (_: IllegalArgumentException) {
            // Expected rejection.
        }
    }
}
