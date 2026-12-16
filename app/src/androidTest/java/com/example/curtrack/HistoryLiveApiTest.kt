package com.example.curtrack

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.curtrack.data.repository.HistoryRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class HistoryLiveApiTest {

    companion object {
        private const val TAG = "CurTrackHistoryTest"
    }

    private val currencies = listOf(
        "USD", "EUR", "GBP", "JPY",
        "CHF", "CAD", "AUD",
        "QAR", "SAR", "ZAR"
    )

    @Before
    fun requireLiveApi() {
        assumeTrue(
            InstrumentationRegistry.getArguments()
                .getString("liveApi") == "true"
        )
    }

    @Test
    fun dailyHistoryIsAvailableForAllCurrencies() =
        runBlocking {

            verifyHistory(
                interval = "1d",
                limit = 45
            )
        }

    @Test
    fun hourlyHistoryIsAvailableForAllCurrencies() =
        runBlocking {

            verifyHistory(
                interval = "1h",
                limit = 200
            )
        }

    private suspend fun verifyHistory(
        interval: String,
        limit: Int
    ) {

        val repository = HistoryRepository()

        for (currency in currencies) {

            val start = System.nanoTime()

            val bars = repository.loadHistory(
                currency = currency,
                interval = interval,
                limit = limit
            )

            val elapsed =
                (System.nanoTime() - start) / 1_000_000

            val now = Instant.now().epochSecond

            assertTrue(
                "$currency: insufficient history",
                bars.size >= 2
            )

            assertTrue(
                "$currency: unordered timestamps",
                bars.zipWithNext().all { (a, b) ->
                    a.openTime < b.openTime
                }
            )

            assertTrue(
                "$currency: invalid OHLC",
                bars.all { bar ->
                    listOf(
                        bar.open,
                        bar.high,
                        bar.low,
                        bar.close
                    ).all {
                        it.isFinite() && it > 0.0
                    } &&
                    bar.high >= bar.low &&
                    bar.open in bar.low..bar.high &&
                    bar.close in bar.low..bar.high &&
                    bar.openTime <= now
                }
            )

            val first = bars.first()
            val last = bars.last()

            val last24Hours = bars.count {
                it.openTime >= now - 86_400L
            }

            val last5Days = bars.count {
                it.openTime >= now - 5 * 86_400L
            }

            val last30Days = bars.count {
                it.openTime >= now - 30 * 86_400L
            }

            Log.i(
                TAG,
                "$currency | interval=$interval" +
                    " | count=${bars.size}" +
                    " | responseMs=$elapsed"
            )

            Log.i(
                TAG,
                "First=${Instant.ofEpochSecond(first.openTime)}" +
                    " | Last=${Instant.ofEpochSecond(last.openTime)}" +
                    " | LastIsOpen=${last.isOpen}"
            )

            Log.i(
                TAG,
                "Open=${last.open}" +
                    " | High=${last.high}" +
                    " | Low=${last.low}" +
                    " | Close=${last.close}"
            )

            Log.i(
                TAG,
                "Last24h=$last24Hours" +
                    " | Last5d=$last5Days" +
                    " | Last30d=$last30Days"
            )
        }
    }
}
