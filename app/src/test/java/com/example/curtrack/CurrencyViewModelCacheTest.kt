package com.example.curtrack

import com.example.curtrack.data.local.QuoteCache
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.repository.CurrencyRepository
import com.example.curtrack.viewmodel.CurrencyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class CurrencyViewModelCacheTest {

    private val now = Instant.parse(
        "2026-12-08T18:00:00Z"
    ).epochSecond

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun sample(
        usdTry: Double = 50.0,
        timestamp: Long = now - 10
    ): Map<String, BiquoteQuoteDto?> {

        val prices = mapOf(
            "USDTRY" to usdTry,
            "EURUSD" to 1.2,
            "GBPUSD" to 1.4,
            "USDJPY" to 150.0,
            "USDCHF" to 0.8,
            "USDCAD" to 1.25,
            "AUDUSD" to 0.65,
            "EURTRY" to 61.0,
            "GBPTRY" to 71.0
        )

        return prices.mapValues { (symbol, mid) ->

            BiquoteQuoteDto(
                symbol = symbol,
                mid = mid,
                timestamp = Instant.ofEpochSecond(
                    timestamp
                ).toString(),
                stale = false,
                marketState = "open"
            )
        }
    }

    private class FakeCache(
        var stored: Map<String, BiquoteQuoteDto?>?
    ) : QuoteCache {

        override suspend fun read():
            Map<String, BiquoteQuoteDto?>? {

            return stored
        }

        override suspend fun write(
            quotes: Map<String, BiquoteQuoteDto?>
        ) {

            stored = quotes.toMap()
        }
    }

    private class FakeApi(
        val response: Map<String, BiquoteQuoteDto?>,
        val responseDelay: Long = 2000L,
        val failure: Exception? = null
    ) : BiquoteApi {

        var callCount = 0

        override suspend fun latest(
            symbols: List<String>
        ): Map<String, BiquoteQuoteDto?> {

            callCount++

            delay(responseDelay.milliseconds)

            failure?.let { throw it }

            return response
        }
    }

    @Test
    fun loadRates_displaysCacheBeforeNetworkCompletes() =
        runTest {

            val api = FakeApi(
                response = sample(
                    usdTry = 55.0,
                    timestamp = now - 5
                )
            )

            val repository = CurrencyRepository(
                api = api,
                cache = FakeCache(sample()),
                clock = { now }
            )

            val viewModel = CurrencyViewModel(
                repository = repository,
                monotonicMillis = {
                    testScheduler.currentTime
                },
                epochSeconds = { now }
            )

            try {

                viewModel.loadRates()

                runCurrent()

                val cached = viewModel.uiState.value

                assertTrue(cached.isFromCache)
                assertFalse(cached.isLoading)
                assertTrue(cached.isRefreshing)

                assertEquals(
                    50.0,
                    cached.tryRates["USD"]!!,
                    0.000001
                )

                assertEquals(1, api.callCount)

                advanceUntilIdle()

                val fresh = viewModel.uiState.value

                assertFalse(fresh.isFromCache)
                assertFalse(fresh.isLoading)
                assertFalse(fresh.isRefreshing)
                assertNull(fresh.errorMessage)

                assertEquals(
                    55.0,
                    fresh.tryRates["USD"]!!,
                    0.000001
                )

            } finally {

                viewModel.stopAutoRefresh()
                runCurrent()
            }
        }

    @Test
    fun loadRates_offlineStartupKeepsPersistedQuotes() =
        runTest {

            val api = FakeApi(
                response = emptyMap(),
                failure = IOException("Offline")
            )

            val repository = CurrencyRepository(
                api = api,
                cache = FakeCache(sample()),
                clock = { now }
            )

            val viewModel = CurrencyViewModel(
                repository = repository,
                monotonicMillis = {
                    testScheduler.currentTime
                },
                epochSeconds = { now }
            )

            try {

                viewModel.loadRates()

                advanceUntilIdle()

                val state = viewModel.uiState.value

                assertTrue(state.isFromCache)
                assertFalse(state.isLoading)
                assertFalse(state.isRefreshing)

                assertNotNull(state.errorMessage)

                assertEquals(
                    8,
                    state.rates.size
                )

                assertEquals(
                    50.0,
                    state.tryRates["USD"]!!,
                    0.000001
                )

                viewModel.updateAmount("100")
                viewModel.convert()

                assertEquals(
                    5000.0,
                    viewModel.uiState.value
                        .conversionResult!!,
                    0.000001
                )

            } finally {

                viewModel.stopAutoRefresh()
                runCurrent()
            }
        }

    @Test
    fun loadRates_invalidCacheFallsBackToNetwork() =
        runTest {

            val cache = FakeCache(
                sample() - "USDTRY"
            )

            val repository = CurrencyRepository(
                api = FakeApi(sample()),
                cache = cache,
                clock = { now }
            )

            val viewModel = CurrencyViewModel(
                repository = repository,
                monotonicMillis = {
                    testScheduler.currentTime
                },
                epochSeconds = { now }
            )

            try {

                viewModel.loadRates()

                runCurrent()

                val loading = viewModel.uiState.value

                assertTrue(loading.isLoading)
                assertTrue(loading.rates.isEmpty())

                advanceUntilIdle()

                val state = viewModel.uiState.value

                assertEquals(8, state.rates.size)
                assertFalse(state.isFromCache)
                assertFalse(state.isLoading)
                assertNull(state.errorMessage)

                assertNotNull(
                    cache.stored?.get("USDTRY")
                )

            } finally {

                viewModel.stopAutoRefresh()
                runCurrent()
            }
        }

    @Test
    fun stopRefresh_preservesRestoredCache() =
        runTest {

            val repository = CurrencyRepository(
                api = FakeApi(
                    response = sample(
                        usdTry = 55.0,
                        timestamp = now - 5
                    ),
                    responseDelay = 5000L
                ),
                cache = FakeCache(sample()),
                clock = { now }
            )

            val viewModel = CurrencyViewModel(
                repository = repository,
                monotonicMillis = {
                    testScheduler.currentTime
                },
                epochSeconds = { now }
            )

            try {

                viewModel.loadRates()

                runCurrent()

                assertTrue(
                    viewModel.uiState.value.isRefreshing
                )

                viewModel.stopAutoRefresh()

                runCurrent()

                advanceUntilIdle()

                val state = viewModel.uiState.value

                assertTrue(state.isFromCache)
                assertFalse(state.isLoading)
                assertFalse(state.isRefreshing)

                assertEquals(
                    50.0,
                    state.tryRates["USD"]!!,
                    0.000001
                )

            } finally {

                viewModel.stopAutoRefresh()
                runCurrent()
            }
        }
}
