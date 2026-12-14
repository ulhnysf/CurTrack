package com.example.curtrack.data.repository

import com.example.curtrack.data.remote.BiquoteHistoryApi
import com.example.curtrack.data.remote.RetrofitInstance
import com.example.curtrack.domain.HistoryNormalizer
import com.example.curtrack.domain.QuoteNormalizer
import com.example.curtrack.model.HistoricalBar
import com.example.curtrack.model.GoldInstrument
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

        val gold = GoldInstrument.entries.firstOrNull {
            it.symbol == currency
        }

        require(
            currency in QuoteNormalizer.currencies ||
                gold != null
        ) {
            "Unsupported instrument."
        }

        require(interval in setOf("1h", "1d")) {
            "Unsupported history interval."
        }

        require(limit in 1..200) {
            "Invalid history limit."
        }

        val inverse = currency in setOf("JPY", "ZAR")

        val symbol = when {
            gold != null -> gold.symbol

            currency in QuoteNormalizer.optionalSymbols ->
                QuoteNormalizer.optionalSymbols.getValue(currency)

            currency == "JPY" -> "TRYJPY"

            else -> "${currency}TRY"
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
