package com.example.curtrack.ui.history

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.curtrack.data.local.FileHistoryCache
import com.example.curtrack.data.repository.CachedHistoryRepository
import com.example.curtrack.domain.HistoryAnalytics
import com.example.curtrack.domain.HistoryPeriod
import com.example.curtrack.domain.QuoteNormalizer
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.GoldInstrument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import kotlin.coroutines.coroutineContext

class HistoryViewModel(
    private val repository: CachedHistoryRepository,
    private val clock: () -> Long = {
        Instant.now().epochSecond
    }
) : ViewModel() {

    companion object {

        private const val FRESH_SECONDS = 60L
        private const val HOURLY_CACHE_SECONDS = 3600L
        private const val HOURLY_RETRY_SECONDS = 900L

        private val currencies =
            QuoteNormalizer.currencies
    }

    private val goldSymbols =
        GoldInstrument.entries.map { it.symbol }

    private val _uiState =
        MutableStateFlow(HistoryUiState())

    val uiState: StateFlow<HistoryUiState> =
        _uiState.asStateFlow()

    private var dailyJob: Job? = null

    private var chartJob: Job? = null

    private val nextHourlyCheck = mutableMapOf<String, Long>()

    private fun isFresh(
        data: HistoryDataState
    ): Boolean {

        val snapshot = data.snapshot
            ?: return false

        return !data.isFromCache &&
            data.errorMessage == null &&
            clock() - snapshot.fetchedAt in
                0L until FRESH_SECONDS
    }

    private fun updateDaily(
        currency: String,
        data: HistoryDataState
    ) {

        _uiState.update { state ->

            state.copy(
                daily = state.daily + (
                    currency to data
                )
            )
        }
    }

    private fun dailyData(
        currency: String
    ): HistoryDataState {

        return _uiState.value.daily[currency]
            ?: HistoryDataState()
    }

    private suspend fun restoreCached(
        request: HistoryRequest,
        existing: HistoryDataState
    ): HistoryDataState {

        if (existing.snapshot != null) {
            return existing
        }

        val cached = repository.cachedHistory(request)
            ?: return existing

        coroutineContext.ensureActive()

        return HistoryDataState(
            snapshot = cached,
            isLoading = existing.isLoading,
            isFromCache = true,
            isPersisted = true
        )
    }

    private suspend fun refreshData(
        request: HistoryRequest,
        existing: HistoryDataState
    ): HistoryDataState {

        return try {

            val result =
                repository.refreshHistory(request)

            coroutineContext.ensureActive()

            val current = existing.snapshot

            val incoming = result.snapshot

            val keepCurrent = current != null && (
                current.bars.last().openTime >
                    incoming.bars.last().openTime ||
                (
                    current.bars.last().openTime ==
                        incoming.bars.last().openTime &&
                    current.fetchedAt > incoming.fetchedAt
                )
            )

            if (keepCurrent) {

                existing.copy(
                    isLoading = false,
                    isFromCache = true,
                    errorMessage =
                        "Son geçerli geçmiş veri gösteriliyor."
                )

            } else {

                HistoryDataState(
                    snapshot = incoming,
                    isFromCache = result.isFromCache,
                    isPersisted = result.isPersisted,
                    errorMessage =
                        if (result.isFromCache) {
                            "Güncel geçmiş veri alınamadı."
                        } else {
                            null
                        }
                )
            }

        } catch (error: CancellationException) {

            throw error

        } catch (_: Exception) {

            coroutineContext.ensureActive()

            existing.copy(
                isLoading = false,
                isFromCache = existing.snapshot != null,
                errorMessage =
                    "Geçmiş fiyat verileri alınamadı."
            )
        }
    }

    fun refreshDaily(
        force: Boolean = false,
        includeGold: Boolean = false,
        prepareHourly: Boolean = false
    ) {

        if (dailyJob?.isActive == true) {
            return
        }

        dailyJob = viewModelScope.launch {

            val instruments = if (includeGold) {
                currencies + goldSymbols
            } else {
                currencies
            }

            val pending = instruments.filter {
                force || !isFresh(dailyData(it))
            }

            // Restore all local records before network requests.
            for (currency in pending) {

                val request = HistoryRequest(
                    currency, "1d"
                )

                val existing = dailyData(currency)
                    .copy(
                        isLoading = true,
                        errorMessage = null
                    )

                updateDaily(currency, existing)

                val cached = restoreCached(
                    request,
                    existing
                )

                updateDaily(currency, cached)
            }

            // Refresh each currency independently.
            for (currency in pending) {

                val request = HistoryRequest(
                    currency, "1d"
                )

                val updated = refreshData(
                    request,
                    dailyData(currency)
                )

                updateDaily(currency, updated)
            }

            // Prepare both hourly chart periods even for instruments
            // the user has never opened. Avoid extra requests when
            // the daily refresh has no successful network data.
            if (prepareHourly && instruments.any {
                    isFresh(dailyData(it))
                }
            ) {
                prepareHourlyHistory(instruments)
            }
        }
    }

    private suspend fun prepareHourlyHistory(instruments: List<String>) {

        for (currency in instruments) {

            val now = clock()

            if (now < (nextHourlyCheck[currency] ?: 0L)) {
                continue
            }

            val request = HistoryRequest(currency, "1h")
            val cached = repository.cachedHistory(request)

            val usable = cached != null && listOf(
                HistoryPeriod.ONE_DAY,
                HistoryPeriod.FIVE_DAYS
            ).all { period ->
                HistoryAnalytics.series(
                    snapshot = cached,
                    period = period,
                    now = now,
                    preferStoredWindow = true
                ).bars.size >= 2
            }

            if (cached != null && usable &&
                now - cached.fetchedAt in 0L until HOURLY_CACHE_SECONDS
            ) {
                nextHourlyCheck[currency] =
                    cached.fetchedAt + HOURLY_CACHE_SECONDS
                continue
            }

            // Set the retry deadline before the request so failures
            // do not create a tight loop on the next lifecycle tick.
            nextHourlyCheck[currency] = now + HOURLY_RETRY_SECONDS

            val result = try {
                repository.refreshHistory(request)
            } catch (error: CancellationException) {
                nextHourlyCheck.remove(currency)
                throw error
            } catch (_: Exception) {
                continue
            }

            if (!result.isFromCache && result.isPersisted &&
                listOf(HistoryPeriod.ONE_DAY, HistoryPeriod.FIVE_DAYS)
                    .all { period ->
                        HistoryAnalytics.series(
                            snapshot = result.snapshot,
                            period = period,
                            now = clock(),
                            preferStoredWindow = true
                        ).bars.size >= 2
                    }
            ) {
                nextHourlyCheck[currency] =
                    result.snapshot.fetchedAt + HOURLY_CACHE_SECONDS
            }
        }
    }

    fun pauseDaily() {

        dailyJob?.cancel()

        dailyJob = null

        _uiState.update { state ->

            state.copy(
                daily = state.daily.mapValues { (_, data) ->
                    data.copy(isLoading = false)
                }
            )
        }
    }

    fun openCurrency(currency: String) {

        if (currency !in currencies && currency !in goldSymbols) {
            return
        }

        selectChart(
            currency = currency,
            period = HistoryPeriod.ONE_DAY
        )
    }

    fun selectPeriod(period: HistoryPeriod) {

        val currency =
            _uiState.value.chart?.currency
                ?: return

        selectChart(currency, period)
    }

    fun refreshChart() {

        val chart = _uiState.value.chart
            ?: return

        selectChart(
            currency = chart.currency,
            period = chart.period,
            force = true
        )
    }

    fun refreshChartIfNeeded() {

        val chart = _uiState.value.chart
            ?: return

        selectChart(
            currency = chart.currency,
            period = chart.period
        )
    }

    fun pauseChart() {

        chartJob?.cancel()

        chartJob = null

        _uiState.update { state ->

            state.copy(
                chart = state.chart?.let { chart ->

                    chart.copy(
                        history = chart.history.copy(
                            isLoading = false
                        )
                    )
                }
            )
        }
    }

    fun closeChart() {

        chartJob?.cancel()

        chartJob = null

        _uiState.update {
            it.copy(chart = null)
        }
    }

    private fun updateChart(
        request: HistoryRequest,
        data: HistoryDataState
    ) {

        _uiState.update { state ->

            val chart = state.chart

            if (chart?.request == request) {

                state.copy(
                    chart = chart.copy(
                        history = data,
                        evaluatedAt = clock()
                    )
                )

            } else {

                state
            }
        }
    }

    private fun selectChart(
        currency: String,
        period: HistoryPeriod,
        force: Boolean = false
    ) {

        val request = HistoryRequest(
            currency, period.interval
        )

        val previous = _uiState.value.chart

        val sameRequest =
            previous?.request == request

        val existing = if (sameRequest) {

            requireNotNull(previous).history

        } else if (request.interval == "1d") {

            dailyData(currency)

        } else {

            HistoryDataState()
        }

        _uiState.update { state ->

            state.copy(
                chart = ChartUiState(
                    currency = currency,
                    period = period,
                    history = existing,
                    evaluatedAt = clock()
                )
            )
        }

        if (
            sameRequest &&
            chartJob?.isActive == true &&
            !force
        ) {
            return
        }

        chartJob?.cancel()

        chartJob = null

        if (!force && isFresh(existing)) {

            updateChart(
                request,
                existing.copy(isLoading = false)
            )

            return
        }

        chartJob = viewModelScope.launch {

            val loading = existing.copy(
                isLoading = true,
                errorMessage = null
            )

            updateChart(request, loading)

            val cached = restoreCached(
                request,
                loading
            )

            updateChart(request, cached)

            val updated = refreshData(
                request,
                cached
            )

            updateChart(request, updated)

            if (
                request.interval == "1d" &&
                updated.snapshot != null
            ) {

                val current = dailyData(currency)

                if (!current.isLoading) {
                    updateDaily(currency, updated)
                }
            }
        }
    }

    class Factory(context: Context) :
        ViewModelProvider.Factory {

        private val applicationContext =
            context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {

            require(
                modelClass == HistoryViewModel::class.java
            )

            return HistoryViewModel(
                repository = CachedHistoryRepository(
                    cache = FileHistoryCache(
                        applicationContext
                    )
                )
            ) as T
        }
    }
}
