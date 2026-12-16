package com.example.curtrack

import androidx.lifecycle.viewModelScope
import com.example.curtrack.data.local.HistoryCache
import com.example.curtrack.data.model.BiquoteBarDto
import com.example.curtrack.data.model.BiquoteHistoryDto
import com.example.curtrack.data.remote.BiquoteHistoryApi
import com.example.curtrack.data.repository.CachedHistoryRepository
import com.example.curtrack.data.repository.HistoryRepository
import com.example.curtrack.domain.HistoryPeriod
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.HistorySnapshot
import com.example.curtrack.ui.history.HistoryViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val now =
        Instant.parse("2026-12-13T20:00:00Z")
            .epochSecond

    private class FakeCache : HistoryCache {

        val records =
            mutableMapOf<HistoryRequest, HistorySnapshot>()

        override suspend fun read(
            request: HistoryRequest
        ): HistorySnapshot? = records[request]

        override suspend fun write(
            snapshot: HistorySnapshot
        ) {
            records[snapshot.request] = snapshot
        }
    }

    private class FakeApi : BiquoteHistoryApi {

        val calls = mutableListOf<Pair<String, String>>()

        val failedSymbols = mutableSetOf<String>()

        val delayedSymbols = mutableSetOf<String>()

        val cancelledSymbols = mutableSetOf<String>()

        var offline = false

        override suspend fun history(
            symbol: String,
            interval: String,
            limit: Int
        ): BiquoteHistoryDto {

            calls.add(symbol to interval)

            if (symbol in delayedSymbols) {
                try {
                    delay(1000)
                } catch (error: CancellationException) {
                    cancelledSymbols.add(symbol)
                    throw error
                }
            }

            if (offline || symbol in failedSymbols) {
                throw IOException("Network unavailable")
            }

            val times = if (interval == "1d") {
                listOf(
                    "2026-12-10T00:00:00Z",
                    "2026-12-11T00:00:00Z"
                )
            } else {
                listOf(
                    "2026-12-11T20:00:00Z",
                    "2026-12-11T21:00:00Z"
                )
            }

            return BiquoteHistoryDto(
                bars = times.mapIndexed { index, time ->

                    BiquoteBarDto(
                        openTime = time,
                        open = 50.0,
                        high = 53.0,
                        low = 49.0,
                        close = 51.0 + index,
                        isOpen = index == 1
                    )
                }
            )
        }
    }

    private val api = FakeApi()

    private val cache = FakeCache()

    private lateinit var viewModel: HistoryViewModel

    @Before
    fun setUp() {

        Dispatchers.setMain(dispatcher)

        viewModel = HistoryViewModel(
            repository = CachedHistoryRepository(
                remote = HistoryRepository(
                    api = api,
                    clock = { now }
                ),
                cache = cache,
                clock = { now }
            ),
            clock = { now }
        )
    }

    @After
    fun tearDown() {

        viewModel.viewModelScope.cancel()

        Dispatchers.resetMain()
    }

    @Test
    fun dailyRefreshLoadsAllSevenCurrencies() =
        runTest(dispatcher) {

            viewModel.refreshDaily()

            advanceUntilIdle()

            val daily = viewModel.uiState.value.daily

            assertEquals(10, daily.size)
            assertEquals(10, api.calls.size)
            assertEquals(10, cache.records.size)

            assertTrue(
                daily.values.all {
                    it.dailyStatistics != null &&
                        !it.isLoading &&
                        !it.isFromCache &&
                        it.errorMessage == null
                }
            )

            val usd = requireNotNull(
                daily["USD"]?.dailyStatistics
            )

            assertEquals(
                53.0, usd.latestBar.high, 1e-8
            )

            assertEquals(
                49.0, usd.latestBar.low, 1e-8
            )

            assertEquals(
                1.0,
                requireNotNull(usd.change).absolute,
                1e-8
            )
        }

    @Test
    fun freshDailyDataAvoidsDuplicateRequests() =
        runTest(dispatcher) {

            viewModel.refreshDaily()

            advanceUntilIdle()

            viewModel.refreshDaily()

            advanceUntilIdle()

            assertEquals(10, api.calls.size)

            viewModel.refreshDaily(force = true)

            advanceUntilIdle()

            assertEquals(20, api.calls.size)
        }

    @Test
    fun oneCurrencyFailureDoesNotBlockOtherCurrencies() =
        runTest(dispatcher) {

            api.failedSymbols.add("EURTRY")

            viewModel.refreshDaily()

            advanceUntilIdle()

            val daily = viewModel.uiState.value.daily

            assertEquals(10, daily.size)

            assertNotNull(
                daily["EUR"]?.errorMessage
            )

            assertNull(
                daily["EUR"]?.snapshot
            )

            assertEquals(
                9,
                daily.values.count {
                    it.snapshot != null
                }
            )
        }

    @Test
    fun hourlyPeriodsReuseFreshHistory() =
        runTest(dispatcher) {

            viewModel.openCurrency("USD")

            advanceUntilIdle()

            val first = requireNotNull(
                viewModel.uiState.value.chart
            )

            assertEquals(
                HistoryPeriod.ONE_DAY,
                first.period
            )

            assertTrue(
                requireNotNull(first.series)
                    .usesLastAvailableWindow
            )

            viewModel.selectPeriod(
                HistoryPeriod.FIVE_DAYS
            )

            advanceUntilIdle()

            val second = requireNotNull(
                viewModel.uiState.value.chart
            )

            assertEquals(
                HistoryPeriod.FIVE_DAYS,
                second.period
            )

            assertFalse(
                requireNotNull(second.series)
                    .usesLastAvailableWindow
            )

            assertEquals(1, api.calls.size)
        }

    @Test
    fun monthlyPeriodReusesDailyHistory() =
        runTest(dispatcher) {

            viewModel.refreshDaily()

            advanceUntilIdle()

            viewModel.openCurrency("USD")

            advanceUntilIdle()

            assertEquals(11, api.calls.size)

            viewModel.selectPeriod(
                HistoryPeriod.ONE_MONTH
            )

            advanceUntilIdle()

            val chart = requireNotNull(
                viewModel.uiState.value.chart
            )

            assertEquals(
                HistoryPeriod.ONE_MONTH,
                chart.period
            )

            assertEquals(
                "1d",
                chart.history.snapshot?.request?.interval
            )

            assertEquals(
                2,
                requireNotNull(chart.series).bars.size
            )

            assertEquals(11, api.calls.size)
        }

    @Test
    fun offlineChartPreservesStoredHistory() =
        runTest(dispatcher) {

            viewModel.openCurrency("USD")

            advanceUntilIdle()

            val saved = requireNotNull(
                viewModel.uiState.value.chart
                    ?.history?.snapshot
            )

            viewModel.closeChart()

            api.offline = true

            viewModel.openCurrency("USD")

            advanceUntilIdle()

            val history = requireNotNull(
                viewModel.uiState.value.chart?.history
            )

            assertEquals(saved, history.snapshot)

            assertTrue(history.isFromCache)
            assertTrue(history.isPersisted)
            assertFalse(history.isLoading)
            assertNotNull(history.errorMessage)
        }

    @Test
    fun firstOfflineRequestShowsErrorWithoutFakeData() =
        runTest(dispatcher) {

            api.offline = true

            viewModel.openCurrency("USD")

            advanceUntilIdle()

            val chart = requireNotNull(
                viewModel.uiState.value.chart
            )

            assertNull(chart.history.snapshot)
            assertNull(chart.series)

            assertNotNull(
                chart.history.errorMessage
            )

            assertFalse(chart.history.isLoading)
        }

    @Test
    fun switchingCurrencyCancelsPreviousRequest() =
        runTest(dispatcher) {

            api.delayedSymbols.add("USDTRY")

            viewModel.openCurrency("USD")

            runCurrent()

            viewModel.openCurrency("EUR")

            advanceUntilIdle()

            val chart = requireNotNull(
                viewModel.uiState.value.chart
            )

            assertEquals("EUR", chart.currency)

            assertEquals(
                "EUR",
                chart.history.snapshot?.request?.currency
            )

            assertTrue(
                "USDTRY" in api.cancelledSymbols
            )

            assertFalse(chart.history.isLoading)
        }

    @Test
    fun closingChartCancelsPendingRequest() =
        runTest(dispatcher) {

            api.delayedSymbols.add("USDTRY")

            viewModel.openCurrency("USD")

            runCurrent()

            viewModel.closeChart()

            advanceUntilIdle()

            assertNull(viewModel.uiState.value.chart)

            assertTrue(
                "USDTRY" in api.cancelledSymbols
            )
        }

    @Test
    fun pausingDailyCancelsRefreshAndAllowsRestart() =
        runTest(dispatcher) {

            api.delayedSymbols.add("USDTRY")

            viewModel.refreshDaily()

            runCurrent()

            viewModel.pauseDaily()

            advanceUntilIdle()

            assertTrue(
                "USDTRY" in api.cancelledSymbols
            )

            assertTrue(
                viewModel.uiState.value.daily.values.all {
                    !it.isLoading
                }
            )

            api.delayedSymbols.clear()

            viewModel.refreshDaily()

            advanceUntilIdle()

            assertEquals(
                10,
                viewModel.uiState.value.daily.values.count {
                    it.snapshot != null &&
                        !it.isLoading
                }
            )
        }

    @Test
    fun pausingChartPreservesPeriodAndAllowsResume() =
        runTest(dispatcher) {

            api.delayedSymbols.add("USDTRY")

            viewModel.openCurrency("USD")

            runCurrent()

            viewModel.selectPeriod(
                HistoryPeriod.FIVE_DAYS
            )

            viewModel.pauseChart()

            advanceUntilIdle()

            assertTrue(
                "USDTRY" in api.cancelledSymbols
            )

            val paused = requireNotNull(
                viewModel.uiState.value.chart
            )

            assertEquals("USD", paused.currency)

            assertEquals(
                HistoryPeriod.FIVE_DAYS,
                paused.period
            )

            assertFalse(paused.history.isLoading)

            api.delayedSymbols.clear()

            viewModel.refreshChartIfNeeded()

            advanceUntilIdle()

            val resumed = requireNotNull(
                viewModel.uiState.value.chart
            )

            assertEquals(
                HistoryPeriod.FIVE_DAYS,
                resumed.period
            )

            assertNotNull(resumed.series)
            assertNotNull(resumed.history.snapshot)
            assertFalse(resumed.history.isLoading)
            assertNull(resumed.history.errorMessage)
        }

    @Test
    fun automaticChartRefreshReusesFreshData() =
        runTest(dispatcher) {

            viewModel.openCurrency("USD")

            advanceUntilIdle()

            assertEquals(1, api.calls.size)

            viewModel.refreshChartIfNeeded()

            advanceUntilIdle()

            assertEquals(1, api.calls.size)

            viewModel.refreshChart()

            advanceUntilIdle()

            assertEquals(2, api.calls.size)

            val chart = requireNotNull(
                viewModel.uiState.value.chart
            )

            assertNotNull(chart.series)
            assertFalse(chart.history.isLoading)
            assertNull(chart.history.errorMessage)
        }

    @Test
    fun optionalCurrencyHistoryFailureIsIsolated() =
        runTest(dispatcher) {

            api.failedSymbols.add("QARTRY_HKN")

            viewModel.refreshDaily()

            advanceUntilIdle()

            val daily = viewModel.uiState.value.daily

            assertEquals(10, daily.size)

            assertNotNull(daily["QAR"]?.errorMessage)
            assertNull(daily["QAR"]?.snapshot)

            assertNotNull(daily["SAR"]?.snapshot)
            assertNotNull(daily["ZAR"]?.snapshot)
            assertNotNull(daily["USD"]?.snapshot)

            assertTrue(
                api.calls.contains("QARTRY_HKN" to "1d")
            )

            assertTrue(
                api.calls.contains("SARTRY_HKN" to "1d")
            )

            assertTrue(
                api.calls.contains("TRYZAR" to "1d")
            )
        }

    @Test
    fun dailyRefreshIncludesTenCurrenciesAndThreeGoldInstruments() =
        runTest(dispatcher) {

            viewModel.refreshDaily(includeGold = true)

            advanceUntilIdle()

            val daily = viewModel.uiState.value.daily

            assertEquals(13, daily.size)
            assertEquals(13, api.calls.size)
            assertEquals(13, cache.records.size)

            val expected = setOf(
                "USD", "EUR", "GBP", "JPY",
                "CHF", "CAD", "AUD",
                "QAR", "SAR", "ZAR",
                "HASTRY_HKN",
                "XAUUSD",
                "YENICEYREKALTIN_HKN"
            )

            assertEquals(expected, daily.keys)

            assertTrue(
                daily.values.all {
                    it.dailyStatistics != null &&
                        !it.isLoading
                }
            )
        }


    @Test
    fun offlinePreparationWarmsEveryInstrumentWithoutOpeningCharts() =
        runTest(dispatcher) {

            viewModel.refreshDaily(includeGold = true, prepareHourly = true)
            advanceUntilIdle()

            val instruments = viewModel.uiState.value.daily.keys
            assertEquals(13, instruments.size)
            assertEquals(26, api.calls.size)
            assertEquals(26, cache.records.size)

            for (currency in instruments) {
                for (period in HistoryPeriod.entries) {
                    val request = HistoryRequest(currency, period.interval)
                    assertNotNull(cache.records[request])
                }
            }

            viewModel.refreshDaily(includeGold = true, prepareHourly = true)
            advanceUntilIdle()

            assertEquals(26, api.calls.size)
        }

    @Test
    fun preparedChartsRemainDrawableInNewOfflineViewModel() =
        runTest(dispatcher) {

            viewModel.refreshDaily(includeGold = true, prepareHourly = true)
            advanceUntilIdle()

            val instruments = viewModel.uiState.value.daily.keys
            assertEquals(13, instruments.size)

            api.offline = true
            val later = now + 40 * 86_400L

            val restarted = HistoryViewModel(
                repository = CachedHistoryRepository(
                    remote = HistoryRepository(api = api, clock = { later }),
                    cache = cache,
                    clock = { later }
                ),
                clock = { later }
            )

            try {
                for (currency in instruments) {
                    restarted.openCurrency(currency)
                    advanceUntilIdle()

                    for (period in HistoryPeriod.entries) {
                        restarted.selectPeriod(period)
                        advanceUntilIdle()

                        val chart = requireNotNull(restarted.uiState.value.chart)
                        val series = requireNotNull(chart.series)

                        assertEquals(currency, chart.currency)
                        assertEquals(period, chart.period)
                        assertTrue(chart.history.isFromCache)
                        assertTrue(chart.history.isPersisted)
                        assertTrue("$currency / $period", series.bars.size >= 2)
                        assertTrue(series.bars.all {
                            it in cache.records.getValue(chart.request).bars
                        })
                    }

                    restarted.closeChart()
                }
            } finally {
                restarted.viewModelScope.cancel()
            }
        }

    @Test
    fun offlineDailyFailureDoesNotTriggerExtraHourlyNetworkRequests() =
        runTest(dispatcher) {

            api.offline = true

            viewModel.refreshDaily(includeGold = true, prepareHourly = true)
            advanceUntilIdle()

            assertEquals(13, api.calls.size)
            assertTrue(api.calls.all { it.second == "1d" })
            assertTrue(cache.records.isEmpty())
        }
}
