package com.example.curtrack

import com.example.curtrack.viewmodel.CurrencyUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyUiStateTest {

    @Test
    fun supportedCurrenciesIncludeAllElevenCurrenciesInOrder() {

        val expected = listOf(
            "USD",
            "TRY",
            "EUR",
            "GBP",
            "JPY",
            "CHF",
            "CAD",
            "AUD",
            "QAR",
            "SAR",
            "ZAR"
        )

        assertEquals(
            expected,
            CurrencyUiState().supportedCurrencies
        )
    }
}
