package com.example.curtrack

import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.domain.QuoteNormalizer
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class DirectTryQuoteTest {

    private val now =
        Instant.parse("2026-12-13T17:00:00Z").epochSecond

    private fun quote(
        symbol: String,
        mid: Double,
        age: Long = 10L,
        stale: Boolean = false
    ): BiquoteQuoteDto {

        return BiquoteQuoteDto(
            symbol = symbol,
            mid = mid,
            bid = mid * 0.999,
            ask = mid * 1.001,
            high = mid * 1.01,
            low = mid * 0.99,
            dayDiffPercent = 0.5,
            direction = "UP",
            timestamp = Instant.ofEpochSecond(
                now - age
            ).toString(),
            marketState = "open",
            stale = stale,
            source = "Test Source"
        )
    }

    private fun sample():
        MutableMap<String, BiquoteQuoteDto?> {

        return mutableMapOf(
            "USDTRY" to quote("USDTRY", 50.0),
            "EURUSD" to quote("EURUSD", 1.2),
            "GBPUSD" to quote("GBPUSD", 1.4),
            "USDJPY" to quote("USDJPY", 150.0),
            "USDCHF" to quote("USDCHF", 0.8),
            "USDCAD" to quote("USDCAD", 1.25),
            "AUDUSD" to quote("AUDUSD", 0.65),
            "EURTRY" to quote("EURTRY", 61.0),
            "GBPTRY" to quote("GBPTRY", 71.0),
            "CHFTRY" to quote("CHFTRY", 63.0),
            "CADTRY" to quote("CADTRY", 41.0),
            "AUDTRY" to quote("AUDTRY", 33.0),
            "TRYJPY" to quote("TRYJPY", 3.2)
        )
    }

    @Test
    fun directQuotesArePreferred() {

        val snapshot =
            QuoteNormalizer.normalize(sample(), now)

        assertEquals(13, snapshot.quotes.size)
        assertEquals(7, snapshot.tryQuotes.size)
        assertEquals(8, snapshot.rates.size)

        assertEquals(
            63.0, snapshot.tryRates["CHF"]!!, 1e-8
        )

        assertEquals(
            41.0, snapshot.tryRates["CAD"]!!, 1e-8
        )

        assertEquals(
            33.0, snapshot.tryRates["AUD"]!!, 1e-8
        )

        for (code in listOf("CHF", "CAD", "AUD")) {

            val quote = snapshot.tryQuotes[code]!!

            assertFalse(quote.isDerived)
            assertNotNull(quote.high)
            assertNotNull(quote.low)
            assertNotNull(quote.dayChangePercent)
        }
    }

    @Test
    fun japaneseYenIsInvertedCorrectly() {

        val raw = sample()

        val original = raw["TRYJPY"]!!

        val result = QuoteNormalizer
            .normalize(raw, now)
            .tryQuotes["JPY"]!!

        assertEquals("JPYTRY", result.symbol)

        assertEquals(
            1.0 / original.mid!!,
            result.mid,
            1e-8
        )

        assertEquals(
            1.0 / original.ask!!,
            result.bid!!,
            1e-8
        )

        assertEquals(
            1.0 / original.bid!!,
            result.ask!!,
            1e-8
        )

        assertEquals(
            1.0 / original.low!!,
            result.high!!,
            1e-8
        )

        assertEquals(
            1.0 / original.high!!,
            result.low!!,
            1e-8
        )

        assertEquals("DOWN", result.direction)

        assertEquals(
            -100.0 * 0.5 / 100.5,
            result.dayChangePercent!!,
            1e-8
        )

        assertTrue(result.isDerived)
    }

    @Test
    fun missingDirectQuotesUseExistingCrossRates() {

        val raw = sample()

        raw.remove("CHFTRY")
        raw.remove("CADTRY")
        raw.remove("AUDTRY")
        raw.remove("TRYJPY")

        val snapshot =
            QuoteNormalizer.normalize(raw, now)

        assertEquals(
            62.5, snapshot.tryRates["CHF"]!!, 1e-8
        )

        assertEquals(
            40.0, snapshot.tryRates["CAD"]!!, 1e-8
        )

        assertEquals(
            32.5, snapshot.tryRates["AUD"]!!, 1e-8
        )

        assertEquals(
            50.0 / 150.0,
            snapshot.tryRates["JPY"]!!,
            1e-8
        )
    }

    @Test
    fun freshCrossRateIsPreferredOverStaleDirect() {

        val raw = sample()

        raw["CHFTRY"] =
            quote("CHFTRY", 63.0, age = 300L)

        raw["TRYJPY"] =
            quote("TRYJPY", 3.2, age = 300L)

        val snapshot =
            QuoteNormalizer.normalize(raw, now)

        assertEquals(
            62.5, snapshot.tryRates["CHF"]!!, 1e-8
        )

        assertEquals(
            50.0 / 150.0,
            snapshot.tryRates["JPY"]!!,
            1e-8
        )
    }

    @Test
    fun invalidInversePriceUsesCrossRate() {

        val raw = sample()

        raw["TRYJPY"] =
            quote("TRYJPY", 0.0)

        val snapshot =
            QuoteNormalizer.normalize(raw, now)

        assertEquals(
            50.0 / 150.0,
            snapshot.tryRates["JPY"]!!,
            1e-8
        )
    }

    @Test
    fun invalidInverseDailyChangeIsDiscarded() {

        val raw = sample()

        raw["TRYJPY"] =
            raw["TRYJPY"]!!.copy(
                dayDiffPercent = -100.0
            )

        val quote = QuoteNormalizer
            .normalize(raw, now)
            .tryQuotes["JPY"]!!

        assertNull(quote.dayChangePercent)
        assertTrue(quote.mid > 0.0)
    }

    @Test
    fun staleDirectQuotesRetainMarketInformation() {

        val raw = sample().mapValues { (_, value) ->
            value!!.copy(
                marketState = "closed",
                stale = true
            )
        }

        val snapshot =
            QuoteNormalizer.normalize(raw, now)

        for (code in listOf("CHF", "CAD", "AUD", "JPY")) {

            val quote = snapshot.tryQuotes[code]!!

            assertEquals("closed", quote.marketState)
            assertTrue(quote.isStale)
            assertNotNull(quote.high)
            assertNotNull(quote.low)
            assertNotNull(quote.dayChangePercent)
        }

        assertEquals(
            63.0, snapshot.tryRates["CHF"]!!, 1e-8
        )
    }
}
