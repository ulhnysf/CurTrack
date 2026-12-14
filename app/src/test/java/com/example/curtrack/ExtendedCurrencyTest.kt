package com.example.curtrack

import com.example.curtrack.data.local.QuoteCache
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.repository.CurrencyRepository
import com.example.curtrack.domain.CurrencyConverter
import com.example.curtrack.domain.QuoteNormalizer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class ExtendedCurrencyTest {

    private val now = 1_800_000_000L

    private fun quote(
        symbol: String,
        mid: Double,
        age: Long = 0L,
        source: String = "Broker 1"
    ): BiquoteQuoteDto {

        return BiquoteQuoteDto(
            symbol = symbol,
            mid = mid,
            bid = mid * 0.99,
            ask = mid * 1.01,
            high = mid * 1.02,
            low = mid * 0.98,
            timestamp = Instant.ofEpochSecond(
                now - age
            ).toString(),
            stale = false,
            marketState = "open",
            dayDiffPercent = 2.0,
            direction = "UP",
            source = source
        )
    }

    private fun originalQuotes():
        Map<String, BiquoteQuoteDto?> {

        return mapOf(
            "USDTRY" to quote("USDTRY", 50.0),
            "EURTRY" to quote("EURTRY", 60.0),
            "GBPTRY" to quote("GBPTRY", 70.0),
            "CHFTRY" to quote("CHFTRY", 55.0),
            "CADTRY" to quote("CADTRY", 40.0),
            "AUDTRY" to quote("AUDTRY", 32.0),
            "TRYJPY" to quote("TRYJPY", 3.0)
        )
    }

    private fun extendedQuotes():
        Map<String, BiquoteQuoteDto?> {

        return originalQuotes() + mapOf(
            "QARTRY_HKN" to quote(
                "QARTRY_HKN",
                13.0,
                source = "hakandoviz"
            ),
            "SARTRY_HKN" to quote(
                "SARTRY_HKN",
                14.0,
                source = "hakandoviz"
            ),
            "TRYZAR" to quote(
                "TRYZAR",
                0.25
            )
        )
    }

    private class FakeApi(
        var response: Map<String, BiquoteQuoteDto?>
    ) : BiquoteApi {

        override suspend fun latest(
            symbols: List<String>
        ): Map<String, BiquoteQuoteDto?> {

            return response.filterKeys {
                it in symbols
            }
        }
    }

    private class MemoryCache(
        var content: Map<String, BiquoteQuoteDto?>? = null
    ) : QuoteCache {

        override suspend fun read():
            Map<String, BiquoteQuoteDto?>? {

            return content
        }

        override suspend fun write(
            quotes: Map<String, BiquoteQuoteDto?>
        ) {
            content = quotes.toMap()
        }
    }

    @Test
    fun allThreeNewCurrenciesAreNormalized() {

        val snapshot = QuoteNormalizer.normalize(
            extendedQuotes(),
            now
        )

        assertEquals(10, snapshot.tryRates.size)
        assertEquals(11, snapshot.rates.size)

        assertEquals(
            13.0, snapshot.tryRates["QAR"]!!, 1e-9
        )

        assertEquals(
            14.0, snapshot.tryRates["SAR"]!!, 1e-9
        )

        assertEquals(
            4.0, snapshot.tryRates["ZAR"]!!, 1e-9
        )
    }

    @Test
    fun suffixedSymbolsHaveCorrectCurrencyCodes() {

        val snapshot = QuoteNormalizer.normalize(
            extendedQuotes(),
            now
        )

        for (code in listOf("QAR", "SAR")) {

            val result = snapshot.tryQuotes[code]!!

            assertEquals(code, result.baseCurrency)
            assertEquals("TRY", result.quoteCurrency)
            assertEquals("hakandoviz", result.source)
            assertFalse(result.isDerived)
        }
    }

    @Test
    fun zarInversePricesAndDirectionAreCorrect() {

        val raw = extendedQuotes()

        val original = raw["TRYZAR"]!!

        val zar = QuoteNormalizer.normalize(
            raw,
            now
        ).tryQuotes["ZAR"]!!

        assertEquals("ZARTRY", zar.symbol)
        assertEquals("ZAR", zar.baseCurrency)
        assertEquals("TRY", zar.quoteCurrency)
        assertEquals(4.0, zar.mid, 1e-9)

        assertEquals(
            1.0 / original.ask!!,
            zar.bid!!,
            1e-9
        )

        assertEquals(
            1.0 / original.bid!!,
            zar.ask!!,
            1e-9
        )

        assertEquals(
            1.0 / original.low!!,
            zar.high!!,
            1e-9
        )

        assertEquals(
            1.0 / original.high!!,
            zar.low!!,
            1e-9
        )

        assertEquals(
            -200.0 / 102.0,
            zar.dayChangePercent!!,
            1e-9
        )

        assertEquals("DOWN", zar.direction)
        assertTrue(zar.isDerived)
    }

    @Test
    fun originalSevenCurrenciesWorkWithoutOptionalData() {

        val snapshot = QuoteNormalizer.normalize(
            originalQuotes(),
            now
        )

        assertEquals(7, snapshot.tryQuotes.size)
        assertEquals(8, snapshot.rates.size)

        assertFalse(snapshot.tryQuotes.containsKey("QAR"))
        assertFalse(snapshot.tryQuotes.containsKey("SAR"))
        assertFalse(snapshot.tryQuotes.containsKey("ZAR"))
    }

    @Test
    fun invalidOptionalQuoteDoesNotBlockOriginalCurrencies() {

        val raw = extendedQuotes().toMutableMap()

        raw["TRYZAR"] = quote("TRYZAR", 0.0)

        val snapshot = QuoteNormalizer.normalize(
            raw,
            now
        )

        assertEquals(9, snapshot.tryQuotes.size)
        assertFalse(snapshot.tryQuotes.containsKey("ZAR"))

        assertEquals(
            50.0, snapshot.tryRates["USD"]!!, 1e-9
        )
    }

    @Test
    fun incorrectHakanSourceIsRejected() {

        val raw = extendedQuotes().toMutableMap()

        raw["QARTRY_HKN"] = quote(
            "QARTRY_HKN",
            13.0,
            source = "unexpected-provider"
        )

        val snapshot = QuoteNormalizer.normalize(
            raw,
            now
        )

        assertFalse(snapshot.tryQuotes.containsKey("QAR"))
        assertEquals(9, snapshot.tryQuotes.size)
    }

    @Test
    fun staleOptionalQuoteIsMarkedStale() {

        val raw = extendedQuotes().toMutableMap()

        raw["SARTRY_HKN"] = quote(
            "SARTRY_HKN",
            14.0,
            age = 300L,
            source = "hakandoviz"
        )

        val snapshot = QuoteNormalizer.normalize(
            raw,
            now
        )

        assertTrue(snapshot.tryQuotes["SAR"]!!.isStale)
        assertFalse(snapshot.tryQuotes["USD"]!!.isStale)
    }

    @Test
    fun converterSupportsNewCurrencies() {

        val snapshot = QuoteNormalizer.normalize(
            extendedQuotes(),
            now
        )

        assertEquals(
            130.0,
            CurrencyConverter.convert(
                "10", "QAR", "TRY", snapshot.rates
            ),
            1e-9
        )

        assertEquals(
            10.0,
            CurrencyConverter.convert(
                "140", "TRY", "SAR", snapshot.rates
            ),
            1e-9
        )

        assertEquals(
            40.0,
            CurrencyConverter.convert(
                "10", "ZAR", "TRY", snapshot.rates
            ),
            1e-9
        )
    }

    @Test
    fun repositoryRetainsMissingAndOlderOptionalQuotes() =
        runTest {

            val api = FakeApi(extendedQuotes())

            val cache = MemoryCache()

            val repository = CurrencyRepository(
                api = api,
                cache = cache,
                clock = { now }
            )

            repository.refresh()

            api.response = originalQuotes() + mapOf(
                "USDTRY" to quote("USDTRY", 51.0),
                "SARTRY_HKN" to quote(
                    "SARTRY_HKN",
                    12.0,
                    age = 60L,
                    source = "hakandoviz"
                ),
                "TRYZAR" to quote("TRYZAR", 0.0)
            )

            val result = repository.refresh()

            assertEquals(10, result.tryQuotes.size)

            assertEquals(
                51.0, result.tryRates["USD"]!!, 1e-9
            )

            assertEquals(
                13.0, result.tryRates["QAR"]!!, 1e-9
            )

            assertEquals(
                14.0, result.tryRates["SAR"]!!, 1e-9
            )

            assertEquals(
                4.0, result.tryRates["ZAR"]!!, 1e-9
            )

            for (code in listOf("QAR", "SAR", "ZAR")) {
                assertTrue(result.tryQuotes[code]!!.isStale)
            }

            assertFalse(result.tryQuotes["USD"]!!.isStale)

            val restarted = CurrencyRepository(
                api = api,
                cache = cache,
                clock = { now }
            )

            val restored = restarted.cached()!!

            assertEquals(10, restored.tryQuotes.size)
            assertTrue(restored.tryQuotes["SAR"]!!.isStale)
        }

    @Test
    fun previousVersionCacheRemainsCompatible() =
        runTest {

            val repository = CurrencyRepository(
                api = FakeApi(extendedQuotes()),
                cache = MemoryCache(originalQuotes()),
                clock = { now }
            )

            val restored = repository.cached()!!

            assertEquals(7, restored.tryQuotes.size)

            val refreshed = repository.refresh()

            assertEquals(10, refreshed.tryQuotes.size)
            assertEquals(11, refreshed.rates.size)
        }
}
