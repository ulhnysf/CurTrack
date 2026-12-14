package com.example.curtrack

import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.domain.GoldQuoteNormalizer
import com.example.curtrack.model.GoldInstrument
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class GoldQuoteNormalizerTest {

    private val now =
        Instant.parse("2026-12-14T14:45:00Z").epochSecond

    private fun dto(
        instrument: GoldInstrument,
        mid: Double = 6000.0,
        timestamp: Long = now
    ): BiquoteQuoteDto {

        return BiquoteQuoteDto(
            symbol = instrument.symbol,
            mid = mid,
            bid = mid - 1.0,
            ask = mid + 1.0,
            high = mid + 50.0,
            low = mid - 50.0,
            timestamp = Instant.ofEpochSecond(
                timestamp
            ).toString(),
            marketState = "open",
            stale = false,
            source = instrument.providerSource
        )
    }

    @Test
    fun allThreeGoldInstrumentsAreNormalized() {

        val raw = mapOf(
            GoldInstrument.GRAM.symbol to
                dto(GoldInstrument.GRAM, 6126.30025),

            GoldInstrument.OUNCE.symbol to
                dto(GoldInstrument.OUNCE, 3687.572),

            GoldInstrument.QUARTER.symbol to
                dto(GoldInstrument.QUARTER, 9960.84)
        )

        val result = GoldQuoteNormalizer.normalize(raw, now)

        assertEquals(3, result.size)

        val gram = requireNotNull(
            result[GoldInstrument.GRAM]
        )

        val ounce = requireNotNull(
            result[GoldInstrument.OUNCE]
        )

        val quarter = requireNotNull(
            result[GoldInstrument.QUARTER]
        )

        assertEquals(6126.30025, gram.mid, 1e-8)
        assertEquals(3687.572, ounce.mid, 1e-8)
        assertEquals(9960.84, quarter.mid, 1e-8)

        assertEquals("TRY", gram.quoteCurrency)
        assertEquals("USD", ounce.quoteCurrency)
        assertEquals("TRY", quarter.quoteCurrency)

        assertFalse(gram.isDerived)
        assertFalse(ounce.isDerived)
        assertFalse(quarter.isDerived)
    }

    @Test
    fun missingGoldProductDoesNotBlockValidProducts() {

        val result = GoldQuoteNormalizer.normalize(
            mapOf(
                GoldInstrument.GRAM.symbol to
                    dto(GoldInstrument.GRAM)
            ),
            now
        )

        assertEquals(1, result.size)
        assertNotNull(result[GoldInstrument.GRAM])
        assertNull(result[GoldInstrument.OUNCE])
        assertNull(result[GoldInstrument.QUARTER])
    }

    @Test
    fun invalidPricesAreRejected() {

        val instrument = GoldInstrument.GRAM

        for (price in listOf(
            0.0,
            -1.0,
            Double.NaN,
            Double.POSITIVE_INFINITY
        )) {

            val result = GoldQuoteNormalizer.normalize(
                mapOf(
                    instrument.symbol to dto(
                        instrument
                    ).copy(mid = price)
                ),
                now
            )

            assertTrue(result.isEmpty())
        }
    }

    @Test
    fun incorrectSymbolOrSourceIsRejected() {

        val instrument = GoldInstrument.QUARTER

        val invalidQuotes = listOf(
            dto(instrument).copy(
                symbol = "CEYREKYENI_HRM"
            ),
            dto(instrument).copy(
                source = "haremaltin"
            ),
            dto(instrument).copy(
                source = null
            )
        )

        for (invalid in invalidQuotes) {

            val result = GoldQuoteNormalizer.normalize(
                mapOf(instrument.symbol to invalid),
                now
            )

            assertTrue(result.isEmpty())
        }
    }

    @Test
    fun invalidTimestampIsRejected() {

        val instrument = GoldInstrument.OUNCE

        for (timestamp in listOf(
            "invalid",
            null,
            Instant.ofEpochSecond(
                now + 60
            ).toString()
        )) {

            val result = GoldQuoteNormalizer.normalize(
                mapOf(
                    instrument.symbol to dto(
                        instrument
                    ).copy(timestamp = timestamp)
                ),
                now
            )

            assertTrue(result.isEmpty())
        }
    }

    @Test
    fun invalidSpreadDoesNotExposeWrongBidAndAsk() {

        val instrument = GoldInstrument.GRAM

        val result = GoldQuoteNormalizer.normalize(
            mapOf(
                instrument.symbol to dto(
                    instrument
                ).copy(
                    bid = 6100.0,
                    ask = 5900.0
                )
            ),
            now
        )

        val quote = requireNotNull(result[instrument])

        assertEquals(6000.0, quote.mid, 1e-8)
        assertNull(quote.bid)
        assertNull(quote.ask)
    }

    @Test
    fun oldPricesAndProviderStaleFlagsArePreserved() {

        val instrument = GoldInstrument.GRAM

        val old = GoldQuoteNormalizer.normalize(
            mapOf(
                instrument.symbol to dto(
                    instrument,
                    timestamp = now - 300
                )
            ),
            now
        )

        assertTrue(
            requireNotNull(old[instrument]).isStale
        )

        val providerStale = GoldQuoteNormalizer.normalize(
            mapOf(
                instrument.symbol to dto(
                    instrument
                ).copy(stale = true)
            ),
            now
        )

        assertTrue(
            requireNotNull(
                providerStale[instrument]
            ).isStale
        )

        val fresh = GoldQuoteNormalizer.normalize(
            mapOf(
                instrument.symbol to dto(instrument)
            ),
            now
        )

        assertFalse(
            requireNotNull(fresh[instrument]).isStale
        )

        val aged = GoldQuoteNormalizer.age(
            fresh,
            now + 121
        )

        assertTrue(
            requireNotNull(aged[instrument]).isStale
        )
    }
}
