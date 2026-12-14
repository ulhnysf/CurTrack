package com.example.curtrack.ui.gold

import com.example.curtrack.model.CurrencyQuote
import com.example.curtrack.model.GoldInstrument
import com.example.curtrack.model.GoldSnapshot

data class GoldUiState(
    val snapshot: GoldSnapshot? = null,
    val isLoading: Boolean = false,
    val isRetryDelayed: Boolean = false,
    val errorMessage: String? = null
) {

    val quotes: Map<GoldInstrument, CurrencyQuote>
        get() = snapshot?.quotes ?: emptyMap()

    val isFromCache: Boolean
        get() = snapshot?.isFromCache == true

    val lastUpdated: Long?
        get() = quotes.values.minOfOrNull {
            it.lastUpdated
        }
}
