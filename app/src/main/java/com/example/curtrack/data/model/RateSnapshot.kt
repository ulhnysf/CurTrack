package com.example.curtrack.data.model

import com.example.curtrack.model.CurrencyQuote

data class RateSnapshot(
    val quotes: Map<String, CurrencyQuote>,
    val tryQuotes: Map<String, CurrencyQuote>,
    val tryRates: Map<String, Double>,
    val rates: Map<String, Double>,
    val lastUpdated: Long
)
