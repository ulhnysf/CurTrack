
package com.example.curtrack.viewmodel

data class CurrencyUiState(
    val isLoading: Boolean = false,
    val rates: Map<String, Double> = emptyMap(),
    val tryRates: Map<String, Double> = emptyMap(),
    val amount: String = "1",
    val fromCurrency: String = "USD",
    val toCurrency: String = "TRY",
    val conversionResult: Double? = null,
    val lastUpdated: Long? = null,
    val errorMessage: String? = null,
    val inputError: String? = null
)
