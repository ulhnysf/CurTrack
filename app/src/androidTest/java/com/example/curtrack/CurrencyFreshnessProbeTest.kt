package com.example.curtrack

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.model.RateSnapshot
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.remote.RetrofitInstance
import com.example.curtrack.data.repository.CurrencyRepository
import com.example.curtrack.domain.QuoteNormalizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class CurrencyFreshnessProbeTest {

    @Test
    fun observeConsecutiveLiveSnapshots() {

        assumeTrue(
            "Live freshness probe must be explicitly enabled.",
            InstrumentationRegistry
                .getArguments()
                .getString("liveProbe") == "true"
        )

        runBlocking {

            val tag = "CurTrackFreshness"

            var raw: Map<String, BiquoteQuoteDto?>? = null
            var observedAt = 0L

            val api = object : BiquoteApi {

                override suspend fun latest(
                    symbols: List<String>
                ): Map<String, BiquoteQuoteDto?> {

                    val response =
                        RetrofitInstance.api.latest(symbols)

                    observedAt = Instant.now().epochSecond
                    raw = response

                    return response
                }
            }

            val repository = CurrencyRepository(api)

            var previous: RateSnapshot? = null
            var accepted = 0
            var rejected = 0

            Log.i(tag, "PROBE_START")

            for (round in 1..5) {

                if (round > 1) {
                    delay(10_000L)
                }

                raw = null

                val before = previous
                val started = System.nanoTime()

                val updated = try {

                    repository.refresh()

                } catch (exception: IllegalStateException) {

                    if (
                        exception.message?.startsWith(
                            "Older quote received for "
                        ) != true
                    ) {
                        throw exception
                    }

                    rejected++

                    Log.w(
                        tag,
                        "ROUND=$round REJECTED: ${exception.message}"
                    )

                    val retained =
                        requireNotNull(repository.cached())

                    assertNotNull(before)
                    assertEquals(before!!.rates, retained.rates)
                    assertEquals(
                        before.lastUpdated,
                        retained.lastUpdated
                    )

                    null
                }

                val elapsedMs =
                    (System.nanoTime() - started) / 1_000_000L

                val candidate = QuoteNormalizer.normalize(
                    requireNotNull(raw),
                    observedAt
                )

                val advanced = candidate.tryQuotes.filter {
                    (currency, quote) ->

                    val old = before?.tryQuotes?.get(currency)

                    old != null &&
                        quote.lastUpdated > old.lastUpdated
                }.keys

                val regressed = candidate.tryQuotes.filter {
                    (currency, quote) ->

                    val old = before?.tryQuotes?.get(currency)

                    old != null &&
                        quote.lastUpdated < old.lastUpdated
                }.keys

                val stale = candidate.tryQuotes.filterValues {
                    it.isStale
                }.keys

                Log.i(
                    tag,
                    "ROUND=$round, elapsedMs=$elapsedMs, " +
                        "advanced=$advanced, " +
                        "regressed=$regressed, stale=$stale"
                )

                for ((currency, quote) in candidate.tryQuotes) {

                    val old =
                        before?.tryQuotes?.get(currency)

                    Log.i(
                        tag,
                        "ROUND=$round, currency=$currency, " +
                            "mid=${quote.mid}, " +
                            "timestamp=${quote.lastUpdated}, " +
                            "ageSeconds=${observedAt - quote.lastUpdated}, " +
                            "previousTimestamp=${old?.lastUpdated}, " +
                            "stale=${quote.isStale}, " +
                            "derived=${quote.isDerived}, " +
                            "previousDerived=${old?.isDerived}, " +
                            "source=${quote.source}"
                    )
                }

                if (updated != null) {

                    accepted++
                    previous = updated

                    Log.i(tag, "ROUND=$round ACCEPTED")

                } else {

                    Log.w(
                        tag,
                        "ROUND=$round BLOCKED_NEWER_QUOTES=$advanced"
                    )
                }
            }

            assertTrue(accepted > 0)
            assertEquals(5, accepted + rejected)

            Log.i(
                tag,
                "PROBE_COMPLETE accepted=$accepted rejected=$rejected"
            )
        }
    }
}