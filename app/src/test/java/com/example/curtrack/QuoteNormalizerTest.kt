package com.example.curtrack

import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.domain.QuoteNormalizer
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class QuoteNormalizerTest {

    private val now = Instant.parse(
        "2026-12-08T18:00:00Z"
    ).epochSecond

    private fun quote(
        symbol: String,
        mid: Double,
        age: Long = 10,
        stale: Boolean? = false,
        market: String = "open"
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
            marketState = market,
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
            "GBPTRY" to quote("GBPTRY", 71.0)
        )
    }

    @Test
    fun normalize_prefersDirectTryQuotes() {

        val snapshot = QuoteNormalizer.normalize(
            sample(),
            now
        )

        assertEquals(9, snapshot.quotes.size)
        assertEquals(7, snapshot.tryQuotes.size)
        assertEquals(8, snapshot.rates.size)

        assertEquals(
            61.0,
            snapshot.tryRates["EUR"]!!,
            0.000001
        )

        assertEquals(
            71.0,
            snapshot.tryRates["GBP"]!!,
            0.000001
        )

        assertFalse(
            snapshot.tryQuotes["EUR"]!!.isDerived
        )
    }

    @Test
    fun normalize_calculatesCrossRatesCorrectly() {

        val snapshot = QuoteNormalizer.normalize(
            sample(),
            now
        )

        assertEquals(
            50.0 / 150.0,
            snapshot.tryRates["JPY"]!!,
            0.000001
        )

        assertEquals(
            62.5,
            snapshot.tryRates["CHF"]!!,
            0.000001
        )

        assertEquals(
            40.0,
            snapshot.tryRates["CAD"]!!,
            0.000001
        )

        assertEquals(
            32.5,
            snapshot.tryRates["AUD"]!!,
            0.000001
        )
    }

    @Test
    fun normalize_createsConsistentUsdRates() {

        val snapshot = QuoteNormalizer.normalize(
            sample(),
            now
        )

        assertEquals(
            1.0,
            snapshot.rates["USD"]!!,
            0.000001
        )

        assertEquals(
            50.0,
            snapshot.rates["TRY"]!!,
            0.000001
        )

        assertEquals(
            50.0 / 61.0,
            snapshot.rates["EUR"]!!,
            0.000001
        )

        for ((code, tryRate) in snapshot.tryRates) {

            val calculated =
                snapshot.rates["TRY"]!! /
                snapshot.rates[code]!!

            assertEquals(
                tryRate,
                calculated,
                0.000001
            )
        }
    }

    @Test
    fun normalize_usesDerivedRateWhenDirectMissing() {

        val raw = sample()
        raw.remove("EURTRY")

        val snapshot = QuoteNormalizer.normalize(
            raw,
            now
        )

        val eur = snapshot.tryQuotes["EUR"]!!

        assertEquals(60.0, eur.mid, 0.000001)
        assertTrue(eur.isDerived)

        assertNull(eur.high)
        assertNull(eur.low)
        assertNull(eur.dayChangePercent)
        assertNull(eur.direction)
    }

    @Test
    fun normalize_prefersFreshDerivedRateOverStaleDirect() {

        val raw = sample()

        raw["EURTRY"] = quote(
            "EURTRY",
            61.0,
            age = 300
        )

        val snapshot = QuoteNormalizer.normalize(
            raw,
            now
        )

        val eur = snapshot.tryQuotes["EUR"]!!

        assertEquals(60.0, eur.mid, 0.000001)
        assertTrue(eur.isDerived)
        assertFalse(eur.isStale)

        assertTrue(
            snapshot.quotes["EURTRY"]!!.isStale
        )
    }

    @Test
    fun normalize_rejectsInvalidMandatoryPrices() {

        for (invalid in listOf(
            0.0,
            -1.0,
            Double.NaN,
            Double.POSITIVE_INFINITY
        )) {

            val raw = sample()
            raw["USDTRY"] = quote(
                "USDTRY",
                invalid
            )

            try {
                QuoteNormalizer.normalize(raw, now)
                fail("Invalid price accepted: $invalid")

            } catch (exception: IllegalStateException) {
                assertTrue(
                    exception.message!!.contains("USD/TRY")
                )
            }
        }
    }

    @Test(expected = IllegalStateException::class)
    fun normalize_rejectsMissingMandatoryTimestamp() {

        val raw = sample()

        raw["USDTRY"] = raw["USDTRY"]!!.copy(
            timestamp = null
        )

        QuoteNormalizer.normalize(raw, now)
    }

    @Test(expected = IllegalStateException::class)
    fun normalize_rejectsFutureTimestamp() {

        val raw = sample()

        raw["USDTRY"] = quote(
            "USDTRY",
            50.0,
            age = -60
        )

        QuoteNormalizer.normalize(raw, now)
    }

    @Test(expected = IllegalStateException::class)
    fun normalize_rejectsMismatchedSymbol() {

        val raw = sample()

        raw["USDTRY"] = quote(
            "EURTRY",
            50.0
        )

        QuoteNormalizer.normalize(raw, now)
    }

    @Test(expected = IllegalStateException::class)
    fun normalize_rejectsIncompleteCurrencyTable() {

        val raw = sample()
        raw.remove("USDJPY")

        QuoteNormalizer.normalize(raw, now)
    }

    @Test
    fun normalize_discardsInvalidOptionalPrices() {

        val raw = sample()

        raw["USDTRY"] = raw["USDTRY"]!!.copy(
            bid = 52.0,
            ask = 48.0,
            high = 49.0,
            low = 51.0
        )

        val snapshot = QuoteNormalizer.normalize(
            raw,
            now
        )

        val usd = snapshot.tryQuotes["USD"]!!

        assertEquals(50.0, usd.mid, 0.000001)

        assertNull(usd.bid)
        assertNull(usd.ask)
        assertNull(usd.high)
        assertNull(usd.low)
    }

    @Test
    fun normalize_calculatesDerivedBidAndAsk() {

        val raw = sample()

        val snapshot = QuoteNormalizer.normalize(
            raw,
            now
        )

        val usd = raw["USDTRY"]!!
        val jpy = raw["USDJPY"]!!

        val derived = snapshot.tryQuotes["JPY"]!!

        assertTrue(derived.isDerived)

        assertEquals(
            usd.bid!! / jpy.ask!!,
            derived.bid!!,
            0.000001
        )

        assertEquals(
            usd.ask!! / jpy.bid!!,
            derived.ask!!,
            0.000001
        )
    }

    @Test
    fun normalize_propagatesOldestTimestampAndMarket() {

        val raw = sample()

        raw["USDJPY"] = quote(
            "USDJPY",
            150.0,
            age = 60,
            market = "closed"
        )

        val snapshot = QuoteNormalizer.normalize(
            raw,
            now
        )

        val jpy = snapshot.tryQuotes["JPY"]!!

        assertEquals(
            now - 60,
            jpy.lastUpdated
        )

        assertEquals(
            "closed",
            jpy.marketState
        )

        assertEquals(
            now - 60,
            snapshot.lastUpdated
        )
    }

    @Test
    fun normalize_marksUnknownStaleStatus() {

        val raw = sample()

        raw["USDTRY"] = quote(
            "USDTRY",
            50.0,
            stale = null
        )

        val snapshot = QuoteNormalizer.normalize(
            raw,
            now
        )

        assertTrue(
            snapshot.tryQuotes["USD"]!!.isStale
        )

        assertTrue(
            snapshot.tryQuotes["JPY"]!!.isStale
        )
    }

    @Test
    fun age_marksPreviouslyFreshDataAsStale() {

        val snapshot = QuoteNormalizer.normalize(
            sample(),
            now
        )

        assertFalse(
            snapshot.tryQuotes["USD"]!!.isStale
        )

        val aged = QuoteNormalizer.age(
            snapshot,
            now + 300
        )

        assertTrue(
            aged.tryQuotes.values.all {
                it.isStale
            }
        )

        assertEquals(
            snapshot.rates,
            aged.rates
        )

        assertEquals(
            snapshot.lastUpdated,
            aged.lastUpdated
        )
    }
}
