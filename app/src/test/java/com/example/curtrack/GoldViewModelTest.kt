package com.example.curtrack

import com.example.curtrack.data.local.QuoteCache
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.repository.GoldRepository
import com.example.curtrack.model.GoldInstrument
import com.example.curtrack.ui.gold.GoldViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.TestScope
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class GoldViewModelTest {

    private val now = Instant.parse(
        "2026-12-14T15:15:00Z"
    ).epochSecond

    private val dispatcher =
        StandardTestDispatcher()

    private class FakeApi : BiquoteApi {

        var response:
            Map<String, BiquoteQuoteDto?> = emptyMap()

        var failure: Exception? = null

        var calls = 0

        var delayMs = 0L

        override suspend fun latest(
            symbols: List<String>
        ): Map<String, BiquoteQuoteDto?> {

            calls++

            if (delayMs > 0) delay(delayMs)

            failure?.let { throw it }

            return response
        }
    }

    private class FakeCache : QuoteCache {

        var saved:
            Map<String, BiquoteQuoteDto?>? = null

        var writeFailure: Exception? = null

        override suspend fun read():
            Map<String, BiquoteQuoteDto?>? {

            return saved
        }

        override suspend fun write(
            quotes: Map<String, BiquoteQuoteDto?>
        ) {

            writeFailure?.let { throw it }

            saved = quotes.toMap()
        }
    }

    private val api = FakeApi()

    private val cache = FakeCache()

    private lateinit var viewModel: GoldViewModel

    private fun allQuotes():
        Map<String, BiquoteQuoteDto?> {

        return GoldInstrument.entries.associate {
            instrument ->

            val price = when (instrument) {

                GoldInstrument.GRAM -> 6126.30

                GoldInstrument.OUNCE -> 3687.57

                GoldInstrument.QUARTER -> 9960.84
            }

            instrument.symbol to BiquoteQuoteDto(
                symbol = instrument.symbol,
                mid = price,
                bid = price - 1.0,
                ask = price + 1.0,
                timestamp = Instant.ofEpochSecond(
                    now
                ).toString(),
                source = instrument.providerSource,
                marketState = "open",
                stale = false
            )
        }
    }

    @Before
    fun setup() {

        Dispatchers.setMain(dispatcher)

        api.response = allQuotes()

        viewModel = GoldViewModel(
            repository = GoldRepository(
                api = api,
                cache = cache,
                clock = { now }
            ),
            clock = { now },
            elapsedMs = { dispatcher.scheduler.currentTime }
        )
    }

    @After
    fun teardown() {

        viewModel.stopAutoRefresh()

        Dispatchers.resetMain()
    }

    private fun runGoldTest(
        block: suspend TestScope.() -> Unit
    ) = runTest(
        dispatcher,
        timeout = 30.seconds
    ) {

        try {

            block()

        } finally {

            viewModel.stopAutoRefresh()

            runCurrent()
        }
    }

    @Test
    fun initialRefreshLoadsAllGoldPrices() =
        runGoldTest {

            viewModel.startAutoRefresh()

            runCurrent()

            val state = viewModel.state.value

            assertEquals(3, state.quotes.size)

            assertEquals(1, api.calls)

            assertFalse(state.isLoading)

            assertNull(state.errorMessage)

            assertFalse(state.isFromCache)

            assertEquals(
                3687.57,
                requireNotNull(
                    state.quotes[GoldInstrument.OUNCE]
                ).mid,
                1e-8
            )
        }

    @Test
    fun automaticRefreshRunsEveryTenSeconds() =
        runGoldTest {

            viewModel.startAutoRefresh()

            runCurrent()

            assertEquals(1, api.calls)

            advanceTimeBy(9_999)

            runCurrent()

            assertEquals(1, api.calls)

            advanceTimeBy(1)

            runCurrent()

            assertEquals(2, api.calls)
        }

    @Test
    fun manualRefreshTriggersNewRequest() =
        runGoldTest {

            viewModel.startAutoRefresh()

            runCurrent()

            viewModel.refresh()

            runCurrent()

            assertEquals(2, api.calls)
        }

    @Test
    fun repeatedStartDoesNotCreateDuplicateRequests() =
        runGoldTest {

            viewModel.startAutoRefresh()

            viewModel.startAutoRefresh()

            viewModel.startAutoRefresh()

            runCurrent()

            assertEquals(1, api.calls)

            advanceTimeBy(10_000)

            runCurrent()

            assertEquals(2, api.calls)
        }

    @Test
    fun stoppingRefreshPreventsFurtherRequests() =
        runGoldTest {

            viewModel.startAutoRefresh()

            runCurrent()

            viewModel.stopAutoRefresh()

            advanceTimeBy(120_000)

            runCurrent()

            assertEquals(1, api.calls)

            assertFalse(
                viewModel.state.value.isLoading
            )
        }

    @Test
    fun offlineStartupUsesPersistedGoldPrices() =
        runGoldTest {

            cache.saved = allQuotes()

            api.failure = IOException("Offline")

            viewModel.startAutoRefresh()

            runCurrent()

            val state = viewModel.state.value

            assertEquals(3, state.quotes.size)

            assertTrue(state.isFromCache)

            assertTrue(state.isRetryDelayed)

            assertEquals(
                "Altın fiyatları güncellenemedi.",
                state.errorMessage
            )

            assertTrue(
                state.quotes.values.all {
                    it.isStale
                }
            )
        }

    @Test
    fun partialRefreshReportsRetainedPrices() = runGoldTest {

        viewModel.startAutoRefresh()
        runCurrent()

        api.response = allQuotes() - GoldInstrument.GRAM.symbol
        viewModel.refresh()
        runCurrent()

        val state = viewModel.state.value
        assertEquals(3, state.quotes.size)
        assertEquals(setOf(GoldInstrument.GRAM), state.snapshot?.retained)
        assertTrue(state.isFromCache)
        assertTrue(state.isRetryDelayed)
        assertTrue(state.quotes.getValue(GoldInstrument.GRAM).isStale)
        assertFalse(state.quotes.getValue(GoldInstrument.OUNCE).isStale)
        assertEquals(
            "Bazı altın fiyatları güncellenemedi. Son geçerli fiyatlar gösteriliyor.",
            state.errorMessage
        )
    }

    @Test
    fun offlineWithoutCacheShowsErrorInsteadOfPrices() =
        runGoldTest {

            api.failure = IOException("Offline")

            viewModel.startAutoRefresh()

            runCurrent()

            val state = viewModel.state.value

            assertTrue(state.quotes.isEmpty())

            assertNotNull(state.errorMessage)

            assertTrue(state.isRetryDelayed)

            assertFalse(state.isLoading)
        }

    @Test
    fun failedRefreshBacksOffAndRecovers() =
        runGoldTest {

            api.failure = IOException("Offline")

            viewModel.startAutoRefresh()

            runCurrent()

            assertEquals(1, api.calls)

            viewModel.refresh()

            advanceTimeBy(59_999)

            runCurrent()

            assertEquals(1, api.calls)

            api.failure = null

            advanceTimeBy(1)

            runCurrent()

            assertEquals(2, api.calls)

            assertEquals(
                3,
                viewModel.state.value.quotes.size
            )

            assertNull(
                viewModel.state.value.errorMessage
            )

            assertFalse(
                viewModel.state.value.isRetryDelayed
            )
        }

    @Test
    fun preparationPersistsAllGoldPricesWithoutOpeningSection() =
        runGoldTest {

            viewModel.prepareCache()

            runCurrent()

            assertEquals(1, api.calls)
            assertEquals(allQuotes(), cache.saved)
            assertEquals(3, viewModel.state.value.quotes.size)
            assertTrue(viewModel.state.value.snapshot?.isPersisted == true)

            advanceTimeBy(10_000)
            runCurrent()

            assertEquals(1, api.calls)
        }

    @Test
    fun successfulPreparationIsThrottledForFiveMinutes() =
        runGoldTest {

            viewModel.prepareCache()
            runCurrent()

            viewModel.prepareCache()
            runCurrent()

            advanceTimeBy(299_999)
            viewModel.prepareCache()
            runCurrent()

            assertEquals(1, api.calls)

            advanceTimeBy(1)
            viewModel.prepareCache()
            runCurrent()

            assertEquals(2, api.calls)
        }

    @Test
    fun failedPreparationRetriesAfterOneMinuteWhenRequestedAgain() =
        runGoldTest {

            api.failure = IOException("Offline")

            viewModel.prepareCache()
            runCurrent()

            assertEquals(1, api.calls)
            assertTrue(viewModel.state.value.quotes.isEmpty())

            api.failure = null

            advanceTimeBy(59_999)
            viewModel.prepareCache()
            runCurrent()

            assertEquals(1, api.calls)

            advanceTimeBy(1)
            viewModel.prepareCache()
            runCurrent()

            assertEquals(2, api.calls)
            assertEquals(allQuotes(), cache.saved)
            assertEquals(3, viewModel.state.value.quotes.size)
        }

    @Test
    fun incompletePreparationRetriesAfterOneMinute() =
        runGoldTest {

            api.response = allQuotes().filterKeys {
                it != GoldInstrument.QUARTER.symbol
            }

            viewModel.prepareCache()
            runCurrent()

            assertEquals(2, viewModel.state.value.quotes.size)

            advanceTimeBy(59_999)
            viewModel.prepareCache()
            runCurrent()

            assertEquals(1, api.calls)

            api.response = allQuotes()

            advanceTimeBy(1)
            viewModel.prepareCache()
            runCurrent()

            assertEquals(2, api.calls)
            assertEquals(3, viewModel.state.value.quotes.size)
            assertEquals(allQuotes(), cache.saved)
        }

    @Test
    fun offlinePreparationKeepsPreviouslyPersistedQuotes() =
        runGoldTest {

            val previous = allQuotes()
            cache.saved = previous
            api.failure = IOException("Offline")

            viewModel.prepareCache()
            runCurrent()

            assertEquals(1, api.calls)
            assertEquals(previous, cache.saved)
            assertTrue(viewModel.state.value.isFromCache)
            assertEquals(3, viewModel.state.value.quotes.size)
        }

    @Test
    fun openingGoldDuringPreparationReusesRequestAndContinuesPolling() =
        runGoldTest {

            api.delayMs = 1_000

            viewModel.prepareCache()
            runCurrent()

            assertEquals(1, api.calls)

            viewModel.prepareCache()
            viewModel.startAutoRefresh()
            runCurrent()

            assertEquals(1, api.calls)

            advanceTimeBy(1_000)
            runCurrent()

            assertEquals(3, viewModel.state.value.quotes.size)
            assertEquals(1, api.calls)

            advanceTimeBy(10_000)
            runCurrent()

            assertEquals(2, api.calls)
        }

    @Test
    fun stoppingDuringPreparationCancelsTheRequest() =
        runGoldTest {

            api.delayMs = 1_000

            viewModel.prepareCache()
            runCurrent()

            assertEquals(1, api.calls)

            viewModel.stopAutoRefresh()

            advanceTimeBy(120_000)
            runCurrent()

            assertEquals(1, api.calls)
            assertNull(cache.saved)
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun preparationRetriesWhenPricesCouldNotBePersisted() =
        runGoldTest {

            cache.writeFailure = IOException("Storage unavailable")

            viewModel.prepareCache()
            runCurrent()

            assertEquals(3, viewModel.state.value.quotes.size)
            assertFalse(viewModel.state.value.snapshot?.isPersisted == true)
            assertNull(cache.saved)

            cache.writeFailure = null

            advanceTimeBy(59_999)
            viewModel.prepareCache()
            runCurrent()

            assertEquals(1, api.calls)

            advanceTimeBy(1)
            viewModel.prepareCache()
            runCurrent()

            assertEquals(2, api.calls)
            assertEquals(allQuotes(), cache.saved)
            assertTrue(viewModel.state.value.snapshot?.isPersisted == true)
        }
}
