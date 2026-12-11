package com.example.curtrack

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.curtrack.data.local.FileQuoteCache
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.google.gson.JsonParseException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FileQuoteCacheTest {

    private lateinit var directory: File

    private lateinit var cacheFile: File

    @Before
    fun setup() {

        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        directory = File(
            context.cacheDir,
            "quote_cache_test_${UUID.randomUUID()}"
        )

        check(directory.mkdirs())

        cacheFile = File(
            directory,
            "test_quotes.json"
        )
    }

    @After
    fun tearDown() {

        if (::directory.isInitialized) {
            directory.deleteRecursively()
        }
    }

    private fun sample(
        mid: Double = 50.0
    ): Map<String, BiquoteQuoteDto?> {

        return mapOf(

            "USDTRY" to BiquoteQuoteDto(
                symbol = "USDTRY",
                mid = mid,
                bid = mid * 0.999,
                ask = mid * 1.001,
                timestamp = "2026-12-08T18:00:00Z",
                stale = false,
                marketState = "open"
            ),

            "EURUSD" to BiquoteQuoteDto(
                symbol = "EURUSD",
                mid = 1.2,
                timestamp = "2026-12-08T18:00:00Z",
                stale = false,
                marketState = "open"
            )
        )
    }

    @Test
    fun read_returnsNullWhenCacheDoesNotExist() {

        runBlocking {

            val cache = FileQuoteCache(cacheFile)

            assertNull(cache.read())
        }
    }

    @Test
    fun writeAndRead_preservesQuoteData() {

        runBlocking {

            val original = sample()

            val cache = FileQuoteCache(cacheFile)

            cache.write(original)

            assertTrue(cacheFile.exists())

            assertEquals(original, cache.read())
        }
    }

    @Test
    fun read_preservesDataAcrossCacheInstances() {

        runBlocking {

            val original = sample()

            FileQuoteCache(cacheFile).write(original)

            val reopenedCache = FileQuoteCache(cacheFile)

            assertEquals(original, reopenedCache.read())
        }
    }

    @Test
    fun write_replacesPreviousSnapshot() {

        runBlocking {

            val cache = FileQuoteCache(cacheFile)

            cache.write(sample(50.0))

            val updated = sample(55.0)

            cache.write(updated)

            assertEquals(updated, cache.read())
        }
    }

    @Test
    fun read_rejectsMalformedJson() {

        runBlocking {

            cacheFile.writeText("{")

            try {

                FileQuoteCache(cacheFile).read()

                fail("Malformed JSON was accepted.")

            } catch (_: JsonParseException) {
                // Expected.
            }
        }
    }

    @Test
    fun write_rejectsOversizedDataAndPreservesCache() {

        runBlocking {

            val cache = FileQuoteCache(cacheFile)

            val original = sample()

            cache.write(original)

            val oversized = mapOf(
                "USDTRY" to BiquoteQuoteDto(
                    symbol = "USDTRY",
                    mid = 50.0,
                    source = "X".repeat(150_000)
                )
            )

            try {

                cache.write(oversized)

                fail("Oversized cache data was accepted.")

            } catch (_: IllegalArgumentException) {
                // Expected.
            }

            assertEquals(original, cache.read())
        }
    }
}
