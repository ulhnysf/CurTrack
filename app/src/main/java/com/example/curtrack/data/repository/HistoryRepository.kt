package com.example.curtrack.data.repository

import com.example.curtrack.data.remote.BiquoteHistoryApi
import com.example.curtrack.data.remote.RetrofitInstance
import com.example.curtrack.domain.HistoryNormalizer
import com.example.curtrack.model.HistoricalBar
import java.time.Instant

class HistoryRepository(
    private val api: BiquoteHistoryApi = RetrofitInstance.historyApi,
    private val clock: () -> Long = {
        Instant.now().epochSecond
    }
) {

    suspend fun loadHistory(
        currency: String,
        interval: String,
        limit: Int
    ): List<HistoricalBar> {

        require(
            currency in setOf(
                "USD", "EUR", "GBP", "JPY",
                "CHF", "CAD", "AUD"
            )
        ) {
            "Unsupported currency."
        }

        require(interval in setOf("1h", "1d")) {
            "Unsupported history interval."
        }

        require(limit in 1..200) {
            "Invalid history limit."
        }

        val inverse = currency == "JPY"

        val symbol = if (inverse) {
            "TRYJPY"
        } else {
            "${currency}TRY"
        }

        val response = api.history(
            symbol = symbol,
            interval = interval,
            limit = limit
        )

        val history = HistoryNormalizer.normalize(
            bars = response.bars,
            inverse = inverse,
            now = clock()
        )

        check(history.isNotEmpty()) {
            "Geçerli geçmiş kur verisi bulunamadı."
        }

        return history
    }
}
