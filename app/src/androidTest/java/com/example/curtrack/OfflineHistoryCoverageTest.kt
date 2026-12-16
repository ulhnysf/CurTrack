package com.example.curtrack

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.curtrack.data.local.FileHistoryCache
import com.example.curtrack.domain.HistoryPeriod
import com.example.curtrack.domain.QuoteNormalizer
import com.example.curtrack.model.GoldInstrument
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.ui.history.ChartUiState
import com.example.curtrack.ui.history.HistoryDataState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class OfflineHistoryCoverageTest {

    @Test
    fun allThirtyNineChartsHaveDrawablePersistedHistory() = runBlocking {

        val instrumentation = InstrumentationRegistry.getInstrumentation()

        assumeTrue(
            InstrumentationRegistry.getArguments()
                .getString("offlineCharts") == "true"
        )

        // Read the installed application's real cache, not test fixtures.
        // No live API calls or cache writes are made by this test.
        val cache = FileHistoryCache(instrumentation.targetContext)
        val now = Instant.now().epochSecond
        val instruments = QuoteNormalizer.currencies +
            GoldInstrument.entries.map { it.symbol }
        val insufficient = mutableListOf<String>()
        var passed = 0

        for (currency in instruments) {
            for (period in HistoryPeriod.entries) {

                val request = HistoryRequest(currency, period.interval)
                val snapshot = try {
                    cache.read(request)
                } catch (error: kotlinx.coroutines.CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }

                val series = ChartUiState(
                    currency = currency,
                    period = period,
                    history = HistoryDataState(
                        snapshot = snapshot,
                        isFromCache = snapshot != null,
                        isPersisted = snapshot != null
                    ),
                    evaluatedAt = now
                ).series

                val count = series?.bars?.size ?: 0
                val label = "$currency / ${period.label}"
                Log.i(
                    "CurTrackOffline",
                    "$label | points=$count | " +
                        "first=${series?.bars?.firstOrNull()?.openTime} | " +
                        "last=${series?.bars?.lastOrNull()?.openTime} | " +
                        "fetchedAt=${snapshot?.fetchedAt}"
                )

                if (count >= 2) {
                    passed++
                } else {
                    insufficient.add("$label ($count)")
                }
            }
        }

        Log.i("CurTrackOffline", "COVERAGE=$passed/39")
        assertEquals(13, instruments.size)
        assertEquals(39, passed + insufficient.size)
        assertTrue(
            "Insufficient persisted charts: ${insufficient.joinToString()}",
            insufficient.isEmpty()
        )
    }
}
