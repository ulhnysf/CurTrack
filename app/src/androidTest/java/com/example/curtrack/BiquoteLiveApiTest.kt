package com.example.curtrack

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.curtrack.data.repository.CurrencyRepository
import com.example.curtrack.domain.CurrencyConverter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class BiquoteLiveApiTest {

    @Test
    fun realApi_returnsUsableCurrencySnapshot() {

        assumeTrue(
            "Live API test must be explicitly enabled.",
            InstrumentationRegistry
                .getArguments()
                .getString("liveApi") == "true"
        )

        runBlocking {

            val repository = CurrencyRepository()

            val startedAt = System.nanoTime()

            val snapshot = repository.refresh()

            val elapsedMs =
                (System.nanoTime() - startedAt) / 1_000_000L

            val expectedCurrencies = setOf(
                "USD", "TRY", "EUR", "GBP",
                "JPY", "CHF", "CAD", "AUD",
                "QAR", "SAR", "ZAR"
            )

            assertEquals(
                expectedCurrencies,
                snapshot.rates.keys
            )

            assertEquals(
                expectedCurrencies - "TRY",
                snapshot.tryQuotes.keys
            )

            assertTrue(
                snapshot.rates.values.all {
                    it.isFinite() && it > 0.0
                }
            )

            assertEquals(
                1.0,
                snapshot.rates["USD"]!!,
                0.000001
            )

            val now = Instant.now().epochSecond

            assertTrue(
                snapshot.lastUpdated in 1L..(now + 5L)
            )

            assertEquals(
                snapshot.tryQuotes.values.minOf {
                    it.lastUpdated
                },
                snapshot.lastUpdated
            )

            for ((currency, quote) in snapshot.tryQuotes) {

                assertEquals(currency, quote.baseCurrency)
                assertEquals("TRY", quote.quoteCurrency)

                assertTrue(
                    quote.mid.isFinite() &&
                        quote.mid > 0.0
                )

                assertEquals(
                    quote.mid,
                    snapshot.tryRates[currency]!!,
                    0.000001
                )

                val converted = CurrencyConverter.convert(
                    "1",
                    currency,
                    "TRY",
                    snapshot.rates
                )

                assertEquals(
                    quote.mid,
                    converted,
                    quote.mid * 0.00000001
                )

                Log.i(
                    "CurTrackLiveTest",
                    "Currency=$currency, " +
                        "market=${quote.marketState}, " +
                        "stale=${quote.isStale}, " +
                        "derived=${quote.isDerived}, " +
                        "ageSeconds=${now - quote.lastUpdated}"
                )
            }

            val cached = requireNotNull(
                repository.cached()
            )

            assertEquals(snapshot.rates, cached.rates)
            assertEquals(snapshot.lastUpdated, cached.lastUpdated)

            Log.i(
                "CurTrackLiveTest",
                "LIVE_API_SUCCESS: " +
                    "rawQuotes=${snapshot.quotes.size}, " +
                    "normalizedCurrencies=${snapshot.rates.size}, " +
                    "tryQuotes=${snapshot.tryQuotes.size}, " +
                    "elapsedMs=$elapsedMs"
            )
        }
    }
}
