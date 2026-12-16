package com.example.curtrack.viewmodel

import com.example.curtrack.domain.QuoteNormalizer
import com.example.curtrack.model.CurrencyQuote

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
    val inputError: String? = null,
    val quotes: Map<String, CurrencyQuote> = emptyMap(),
    val tryQuotes: Map<String, CurrencyQuote> = emptyMap(),
    val isRefreshing: Boolean = false,
    val isFromCache: Boolean = false,
    val supportedCurrencies: List<String> =
        listOf("USD", "TRY") +
            QuoteNormalizer.currencies.filterNot {
                it == "USD"
            }
)
