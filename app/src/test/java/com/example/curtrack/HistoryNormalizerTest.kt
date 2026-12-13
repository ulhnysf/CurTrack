package com.example.curtrack

import com.example.curtrack.data.model.BiquoteBarDto
import com.example.curtrack.domain.HistoryNormalizer
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class HistoryNormalizerTest {

    private val now =
        Instant.parse("2026-12-13T18:00:00Z")
            .epochSecond

    private fun bar(
        time: String = "2026-12-11T00:00:00Z"
    ): BiquoteBarDto {

        return BiquoteBarDto(
            openTime = time,
            open = 50.0,
            high = 52.0,
            low = 49.0,
            close = 51.0,
            volume = 0.0,
            tickVolume = 150,
            isOpen = false
        )
    }

    @Test
    fun validBarsAreSortedChronologically() {

        val result = HistoryNormalizer.normalize(
            bars = listOf(
                bar("2026-12-11T00:00:00Z")
                    .copy(isOpen = true),
                bar("2026-12-09T00:00:00Z"),
                bar("2026-12-10T00:00:00Z")
            ),
            now = now
        )

        assertEquals(3, result.size)

        assertEquals(
            Instant.parse(
                "2026-12-09T00:00:00Z"
            ).epochSecond,
            result.first().openTime
        )

        assertEquals(51.0, result.last().close, 1e-8)
        assertEquals(true, result.last().isOpen)
    }

    @Test
    fun nullAndIncompleteBarsAreDiscarded() {

        val result = HistoryNormalizer.normalize(
            bars = listOf(
                null,
                bar().copy(open = null),
                bar().copy(high = null),
                bar().copy(low = null),
                bar().copy(close = null),
                bar().copy(openTime = null)
            ),
            now = now
        )

        assertTrue(result.isEmpty())

        assertTrue(
            HistoryNormalizer.normalize(
                bars = null,
                now = now
            ).isEmpty()
        )
    }

    @Test
    fun invalidPricesAreDiscarded() {

        val result = HistoryNormalizer.normalize(
            bars = listOf(
                bar().copy(close = 0.0),
                bar().copy(close = -1.0),
                bar().copy(high = Double.NaN),
                bar().copy(
                    high = Double.POSITIVE_INFINITY
                )
            ),
            now = now
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun inconsistentOhlcValuesAreDiscarded() {

        val result = HistoryNormalizer.normalize(
            bars = listOf(
                bar().copy(high = 48.0),
                bar().copy(open = 53.0),
                bar().copy(open = 48.0),
                bar().copy(close = 53.0),
                bar().copy(close = 48.0)
            ),
            now = now
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun invalidAndFutureTimestampsAreDiscarded() {

        val result = HistoryNormalizer.normalize(
            bars = listOf(
                bar("invalid-date"),
                bar("1970-01-01T00:00:00Z"),
                bar("2026-12-14T00:00:00Z")
            ),
            now = now
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun identicalDuplicateBarsAreDeduplicated() {

        val original = bar()

        val result = HistoryNormalizer.normalize(
            bars = listOf(
                original,
                original.copy(),
                original.copy()
            ),
            now = now
        )

        assertEquals(1, result.size)
    }

    @Test
    fun conflictingDuplicateBarsAreDiscarded() {

        val result = HistoryNormalizer.normalize(
            bars = listOf(
                bar(),
                bar().copy(close = 51.5),
                bar("2026-12-10T00:00:00Z")
            ),
            now = now
        )

        assertEquals(1, result.size)

        assertEquals(
            Instant.parse(
                "2026-12-10T00:00:00Z"
            ).epochSecond,
            result.single().openTime
        )
    }

    @Test
    fun inversePricesAreCalculatedCorrectly() {

        val original = BiquoteBarDto(
            openTime = "2026-12-11T00:00:00Z",
            open = 3.2,
            high = 3.4,
            low = 3.0,
            close = 3.1,
            isOpen = true
        )

        val result = HistoryNormalizer.normalize(
            bars = listOf(original),
            inverse = true,
            now = now
        ).single()

        assertEquals(1.0 / 3.2, result.open, 1e-8)
        assertEquals(1.0 / 3.0, result.high, 1e-8)
        assertEquals(1.0 / 3.4, result.low, 1e-8)
        assertEquals(1.0 / 3.1, result.close, 1e-8)

        assertTrue(result.high >= result.low)
        assertTrue(result.close >= result.low)
        assertTrue(result.close <= result.high)
        assertEquals(true, result.isOpen)
    }

    @Test
    fun inverseOverflowIsDiscarded() {

        val result = HistoryNormalizer.normalize(
            bars = listOf(
                bar().copy(
                    open = Double.MIN_VALUE,
                    high = Double.MIN_VALUE,
                    low = Double.MIN_VALUE,
                    close = Double.MIN_VALUE
                )
            ),
            inverse = true,
            now = now
        )

        assertTrue(result.isEmpty())
    }
}
