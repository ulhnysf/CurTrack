package com.example.curtrack.ui.history

import com.example.curtrack.domain.DailyRateStatistics
import com.example.curtrack.domain.HistoryAnalytics
import com.example.curtrack.domain.HistoryPeriod
import com.example.curtrack.domain.HistorySeries
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.HistorySnapshot

data class HistoryDataState(
    val snapshot: HistorySnapshot? = null,
    val isLoading: Boolean = false,
    val isFromCache: Boolean = false,
    val isPersisted: Boolean = false,
    val errorMessage: String? = null
) {

    val dailyStatistics: DailyRateStatistics?
        get() = snapshot
            ?.takeIf { it.request.interval == "1d" }
            ?.let { HistoryAnalytics.dailyStatistics(it) }
}

data class ChartUiState(
    val currency: String,
    val period: HistoryPeriod = HistoryPeriod.ONE_DAY,
    val history: HistoryDataState = HistoryDataState(),
    val evaluatedAt: Long = 0L
) {

    val request: HistoryRequest
        get() = HistoryRequest(currency, period.interval)

    val series: HistorySeries?
        get() = history.snapshot
            ?.takeIf {
                it.request == request &&
                    evaluatedAt > 0L
            }
            ?.let {
                HistoryAnalytics.series(
                    snapshot = it,
                    period = period,
                    now = evaluatedAt,
                    preferStoredWindow = history.isFromCache
                )
            }
}

data class HistoryUiState(
    val daily: Map<String, HistoryDataState> = emptyMap(),
    val chart: ChartUiState? = null
)
