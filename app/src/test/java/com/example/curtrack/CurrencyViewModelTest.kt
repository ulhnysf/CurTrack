package com.example.curtrack

import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.repository.CurrencyRepository
import com.example.curtrack.viewmodel.CurrencyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class CurrencyViewModelTest {

    private lateinit var dispatcher: TestDispatcher

    private lateinit var viewModel: CurrencyViewModel

    private val epoch = Instant.parse(
        "2026-12-08T18:00:00Z"
    ).epochSecond

    @Before
    fun setup() {

        dispatcher = StandardTestDispatcher()

        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {

        if (::viewModel.isInitialized) {

            viewModel.stopAutoRefresh()

            dispatcher.scheduler.runCurrent()
        }

        Dispatchers.resetMain()
    }

    private fun now(): Long {

        return epoch +
            dispatcher.scheduler.currentTime / 1000L
    }

    private inner class FakeApi : BiquoteApi {

        var usdTry = 50.0

        var failure: Exception? = null

        var responseDelay = 0L

        var callCount = 0

        var activeRequests = 0

        var maxActiveRequests = 0

        override suspend fun latest(
            symbols: List<String>
        ): Map<String, BiquoteQuoteDto?> {

            callCount++

            activeRequests++

            maxActiveRequests = maxOf(
                maxActiveRequests,
                activeRequests
            )

            try {

                delay(responseDelay.milliseconds)

                failure?.let { throw it }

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

                return prices.mapValues {
                    (symbol, mid) ->

                    BiquoteQuoteDto(
                        symbol = symbol,
                        mid = mid,
                        bid = mid * 0.999,
                        ask = mid * 1.001,
                        timestamp = Instant.ofEpochSecond(
                            now()
                        ).toString(),
                        stale = false,
                        marketState = "open"
                    )
                }

            } finally {

                activeRequests--
            }
        }
    }

    private fun createViewModel(
        api: FakeApi
    ): CurrencyViewModel {

        val repository = CurrencyRepository(
            api = api,
            clock = { now() }
        )

        viewModel = CurrencyViewModel(
            repository = repository,
            monotonicMillis = {
                dispatcher.scheduler.currentTime
            },
            epochSeconds = { now() }
        )

        return viewModel
    }

    @Test
    fun loadRates_updatesLoadingAndData() = runTest {

        val api = FakeApi().apply {
            responseDelay = 2000L
        }

        val vm = createViewModel(api)

        vm.loadRates()

        runCurrent()

        assertTrue(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.isRefreshing)

        advanceTimeBy(2000L.milliseconds)

        runCurrent()

        val state = vm.uiState.value

        assertFalse(state.isLoading)
        assertFalse(state.isRefreshing)
        assertFalse(state.isFromCache)
        assertNull(state.errorMessage)

        assertEquals(8, state.rates.size)
        assertEquals(7, state.tryQuotes.size)

        assertEquals(
            50.0,
            state.rates["TRY"]!!,
            0.000001
        )
    }

    @Test
    fun loadRates_usesRefreshingForExistingData() = runTest {

        val api = FakeApi()

        val vm = createViewModel(api)

        vm.loadRates()

        runCurrent()

        api.responseDelay = 2000L

        vm.loadRates()

        runCurrent()

        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.isRefreshing)

        advanceTimeBy(2000L.milliseconds)

        runCurrent()

        assertFalse(vm.uiState.value.isRefreshing)
    }

    @Test
    fun convert_calculatesExpectedResult() = runTest {

        val vm = createViewModel(FakeApi())

        vm.loadRates()

        runCurrent()

        vm.updateAmount("100")

        vm.convert()

        assertEquals(
            5000.0,
            vm.uiState.value.conversionResult!!,
            0.000001
        )

        assertNull(vm.uiState.value.inputError)
    }

    @Test
    fun updateAmount_rejectsInvalidInput() = runTest {

        val vm = createViewModel(FakeApi())

        vm.updateAmount("-10")

        vm.convert()

        assertNotNull(vm.uiState.value.inputError)

        assertNull(vm.uiState.value.conversionResult)
    }

    @Test
    fun changingAmountAndCurrency_clearsResult() = runTest {

        val vm = createViewModel(FakeApi())

        vm.loadRates()

        runCurrent()

        vm.updateAmount("100")
        vm.convert()

        assertNotNull(vm.uiState.value.conversionResult)

        vm.updateAmount("200")

        assertNull(vm.uiState.value.conversionResult)

        vm.convert()

        assertNotNull(vm.uiState.value.conversionResult)

        vm.selectFromCurrency("EUR")

        assertNull(vm.uiState.value.conversionResult)
        assertEquals("EUR", vm.uiState.value.fromCurrency)

        vm.convert()

        assertNotNull(vm.uiState.value.conversionResult)

        vm.selectToCurrency("GBP")

        assertNull(vm.uiState.value.conversionResult)
        assertEquals("GBP", vm.uiState.value.toCurrency)
    }

    @Test
    fun swapCurrencies_swapsSelectionAndClearsResult() = runTest {

        val vm = createViewModel(FakeApi())

        vm.loadRates()

        runCurrent()

        vm.convert()

        vm.swapCurrencies()

        assertEquals("TRY", vm.uiState.value.fromCurrency)
        assertEquals("USD", vm.uiState.value.toCurrency)
        assertNull(vm.uiState.value.conversionResult)
    }

    @Test
    fun selectFromCurrency_preservesInvalidAmountError() = runTest {

        val vm = createViewModel(FakeApi())

        vm.updateAmount("-10")

        assertNotNull(vm.uiState.value.inputError)

        vm.selectFromCurrency("EUR")

        assertEquals("EUR", vm.uiState.value.fromCurrency)
        assertEquals("-10", vm.uiState.value.amount)
        assertNotNull(vm.uiState.value.inputError)
        assertNull(vm.uiState.value.conversionResult)
    }

    @Test
    fun selectToCurrency_preservesInvalidAmountError() = runTest {

        val vm = createViewModel(FakeApi())

        vm.updateAmount("abc")

        assertNotNull(vm.uiState.value.inputError)

        vm.selectToCurrency("GBP")

        assertEquals("GBP", vm.uiState.value.toCurrency)
        assertEquals("abc", vm.uiState.value.amount)
        assertNotNull(vm.uiState.value.inputError)
        assertNull(vm.uiState.value.conversionResult)
    }

    @Test
    fun swapCurrencies_preservesInvalidAmountError() = runTest {

        val vm = createViewModel(FakeApi())

        vm.updateAmount("1..5")

        assertNotNull(vm.uiState.value.inputError)

        vm.swapCurrencies()

        assertEquals("TRY", vm.uiState.value.fromCurrency)
        assertEquals("USD", vm.uiState.value.toCurrency)
        assertEquals("1..5", vm.uiState.value.amount)
        assertNotNull(vm.uiState.value.inputError)
        assertNull(vm.uiState.value.conversionResult)
    }

    @Test
    fun manualRefreshDuringAutoRefreshWait_keepsSnapshotConsistent() =
        runTest {

            val api = FakeApi()

            val vm = createViewModel(api)

            vm.startAutoRefresh()

            runCurrent()

            vm.updateAmount("100")
            vm.convert()

            assertEquals(
                5000.0,
                vm.uiState.value.conversionResult!!,
                0.000001
            )

            advanceTimeBy(500L.milliseconds)
            runCurrent()

            api.usdTry = 55.0
            api.responseDelay = 2000L

            vm.loadRates()

            runCurrent()

            advanceTimeBy(2000L.milliseconds)
            runCurrent()

            val state = vm.uiState.value

            assertEquals(2, api.callCount)
            assertEquals(1, api.maxActiveRequests)

            assertEquals(
                55.0,
                state.rates["TRY"]!!,
                0.000001
            )

            assertEquals(
                55.0,
                state.tryRates["USD"]!!,
                0.000001
            )

            assertEquals(
                55.0,
                state.tryQuotes["USD"]!!.mid,
                0.000001
            )

            assertEquals(
                55.0,
                state.quotes["USDTRY"]!!.mid,
                0.000001
            )

            assertEquals(
                5500.0,
                state.conversionResult!!,
                0.000001
            )

            assertEquals(now(), state.lastUpdated)
            assertFalse(state.isRefreshing)
            assertFalse(state.isFromCache)

            vm.stopAutoRefresh()

            runCurrent()
        }


    @Test
    fun selectCurrency_rejectsUnsupportedCurrency() = runTest {

        val vm = createViewModel(FakeApi())

        vm.selectFromCurrency("INR")

        assertEquals("USD", vm.uiState.value.fromCurrency)
        assertNotNull(vm.uiState.value.inputError)
    }

    @Test
    fun refresh_recalculatesExistingConversion() = runTest {

        val api = FakeApi()

        val vm = createViewModel(api)

        vm.loadRates()

        runCurrent()

        vm.updateAmount("100")
        vm.convert()

        assertEquals(
            5000.0,
            vm.uiState.value.conversionResult!!,
            0.000001
        )

        api.usdTry = 55.0

        vm.loadRates()

        runCurrent()

        val state = vm.uiState.value

        assertEquals("100", state.amount)
        assertEquals("USD", state.fromCurrency)
        assertEquals("TRY", state.toCurrency)

        assertEquals(
            5500.0,
            state.conversionResult!!,
            0.000001
        )
    }

    @Test
    fun loadRates_preservesDataAfterNetworkFailure() = runTest {

        val api = FakeApi()

        val vm = createViewModel(api)

        vm.loadRates()

        runCurrent()

        val previous = vm.uiState.value

        api.failure = IOException(
            "Connection unavailable"
        )

        vm.loadRates()

        runCurrent()

        val failed = vm.uiState.value

        assertEquals(previous.rates, failed.rates)
        assertEquals(previous.tryRates, failed.tryRates)
        assertEquals(previous.lastUpdated, failed.lastUpdated)

        assertTrue(failed.isFromCache)
        assertNotNull(failed.errorMessage)
        assertFalse(failed.isLoading)
        assertFalse(failed.isRefreshing)
    }

    @Test
    fun loadRates_handlesInitialFailureWithoutCache() = runTest {

        val api = FakeApi().apply {

            failure = IOException(
                "Connection unavailable"
            )
        }

        val vm = createViewModel(api)

        vm.loadRates()

        runCurrent()

        val state = vm.uiState.value

        assertTrue(state.rates.isEmpty())
        assertFalse(state.isFromCache)
        assertFalse(state.isLoading)
        assertNotNull(state.errorMessage)
    }

    @Test
    fun autoRefresh_waitsTenSecondsBetweenRequests() = runTest {

        val api = FakeApi()

        val vm = createViewModel(api)

        vm.startAutoRefresh()

        runCurrent()

        assertEquals(1, api.callCount)

        advanceTimeBy(9999L.milliseconds)

        runCurrent()

        assertEquals(1, api.callCount)

        advanceTimeBy(1L.milliseconds)

        runCurrent()

        assertEquals(2, api.callCount)

        vm.stopAutoRefresh()

        runCurrent()
    }

    @Test
    fun refresh_doesNotStartOverlappingRequests() = runTest {

        val api = FakeApi().apply {
            responseDelay = 2000L
        }

        val vm = createViewModel(api)

        vm.startAutoRefresh()
        vm.startAutoRefresh()
        vm.loadRates()
        vm.loadRates()

        runCurrent()

        assertEquals(1, api.callCount)

        advanceTimeBy(1000L.milliseconds)

        vm.loadRates()

        runCurrent()

        assertEquals(1, api.callCount)
        assertEquals(1, api.maxActiveRequests)

        advanceTimeBy(1000L.milliseconds)

        runCurrent()

        vm.stopAutoRefresh()

        runCurrent()
    }

    @Test
    fun stopAutoRefresh_cancelsRequestsAndPolling() = runTest {

        val api = FakeApi().apply {
            responseDelay = 20_000L
        }

        val vm = createViewModel(api)

        vm.startAutoRefresh()

        runCurrent()

        assertEquals(1, api.activeRequests)

        vm.stopAutoRefresh()

        runCurrent()

        assertEquals(0, api.activeRequests)

        assertFalse(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.isRefreshing)

        advanceTimeBy(60_000L.milliseconds)

        runCurrent()

        assertEquals(1, api.callCount)
    }

    @Test
    fun autoRefresh_canRestartAfterCancellation() = runTest {

        val api = FakeApi().apply {
            responseDelay = 2000L
        }

        val vm = createViewModel(api)

        vm.startAutoRefresh()

        runCurrent()

        vm.stopAutoRefresh()

        vm.startAutoRefresh()

        runCurrent()

        advanceTimeBy(2000L.milliseconds)

        runCurrent()

        assertEquals(2, api.callCount)
        assertEquals(1, api.maxActiveRequests)
        assertEquals(8, vm.uiState.value.rates.size)

        vm.stopAutoRefresh()

        runCurrent()
    }

    @Test
    fun autoRefresh_backsOffAndRecovers() = runTest {

        val api = FakeApi().apply {

            failure = IOException("Network error")
        }

        val vm = createViewModel(api)

        vm.startAutoRefresh()

        runCurrent()

        assertEquals(1, api.callCount)

        assertNotNull(vm.uiState.value.errorMessage)

        api.failure = null

        vm.loadRates()

        runCurrent()

        assertEquals(1, api.callCount)

        advanceTimeBy(9999L.milliseconds)

        runCurrent()

        assertEquals(1, api.callCount)

        advanceTimeBy(1L.milliseconds)

        runCurrent()

        assertEquals(2, api.callCount)

        assertNull(vm.uiState.value.errorMessage)

        assertEquals(8, vm.uiState.value.rates.size)

        vm.stopAutoRefresh()

        runCurrent()
    }

    @Test
    fun autoRefresh_respectsRetryAfterAndAgesCachedData() =
        runTest {

            val api = FakeApi()

            val vm = createViewModel(api)

            vm.loadRates()

            runCurrent()

            val rawResponse = okhttp3.Response.Builder()
                .request(
                    Request.Builder()
                        .url("https://example.invalid/")
                        .build()
                )
                .protocol(Protocol.HTTP_1_1)
                .code(429)
                .message("Too Many Requests")
                .header("Retry-After", "180")
                .build()

            api.failure = HttpException(
                Response.error<Any>(
                    "Rate limit exceeded".toResponseBody(),
                    rawResponse
                )
            )

            vm.loadRates()

            runCurrent()

            assertEquals(2, api.callCount)
            assertTrue(vm.uiState.value.isFromCache)

            vm.startAutoRefresh()

            runCurrent()

            advanceTimeBy(121_000L.milliseconds)

            runCurrent()

            assertEquals(2, api.callCount)

            assertTrue(
                vm.uiState.value.tryQuotes.values.all {
                    it.isStale
                }
            )

            api.failure = null

            advanceTimeBy(59_000L.milliseconds)

            runCurrent()

            assertEquals(3, api.callCount)

            assertFalse(vm.uiState.value.isFromCache)

            assertNull(vm.uiState.value.errorMessage)

            vm.stopAutoRefresh()

            runCurrent()
        }
}
