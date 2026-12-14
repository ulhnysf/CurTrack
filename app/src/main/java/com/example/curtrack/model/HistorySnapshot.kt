package com.example.curtrack.model

data class HistoryRequest(
    val currency: String,
    val interval: String
) {

    init {
        require(
            currency in setOf(
                "USD", "EUR", "GBP", "JPY",
                "CHF", "CAD", "AUD"
            ) || GoldInstrument.entries.any {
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
