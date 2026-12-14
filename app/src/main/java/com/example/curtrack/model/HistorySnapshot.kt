package com.example.curtrack.model

import com.example.curtrack.domain.QuoteNormalizer

data class HistoryRequest(
    val currency: String,
    val interval: String
) {

    init {
        require(
            currency in QuoteNormalizer.currencies ||
                GoldInstrument.entries.any {
                it.symbol == currency
            }
        )

        require(interval in setOf("1h", "1d"))
    }

    val limit: Int
        get() = if (interval == "1h") 200 else 45
}

data class HistorySnapshot(
    val request: HistoryRequest,
    val fetchedAt: Long,
    val bars: List<HistoricalBar>
)

data class HistoryLoadResult(
    val snapshot: HistorySnapshot,
    val isFromCache: Boolean,
    val isPersisted: Boolean
)
