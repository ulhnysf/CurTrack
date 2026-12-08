package com.example.curtrack.model

data class CurrencyQuote(
    val symbol: String,
    val baseCurrency: String,
    val quoteCurrency: String,
    val mid: Double,
    val lastUpdated: Long,
    val bid: Double? = null,
    val ask: Double? = null,
    val high: Double? = null,
    val low: Double? = null,
    val dayChangePercent: Double? = null,
    val direction: String? = null,
    val marketState: String = "unknown",
    val isStale: Boolean = false,
    val source: String? = null,
    val isDerived: Boolean = false
)
