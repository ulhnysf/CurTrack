package com.example.curtrack

import com.example.curtrack.data.local.QuoteCache
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.repository.GoldRepository
import com.example.curtrack.model.GoldInstrument
import com.example.curtrack.ui.gold.GoldViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

        override suspend fun latest(
            symbols: List<String>
        ): Map<String, BiquoteQuoteDto?> {

            calls++

            failure?.let { throw it }

            return response
        }
    }

    private class FakeCache : QuoteCache {

        var saved:
            Map<String, BiquoteQuoteDto?>? = null

        override suspend fun read():
            Map<String, BiquoteQuoteDto?>? {

            return saved
        }

        override suspend fun write(
            quotes: Map<String, BiquoteQuoteDto?>
        ) {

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
            clock = { now }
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

            assertNotNull(state.errorMessage)

            assertTrue(
                state.quotes.values.all {
                    it.isStale
                }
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
}
