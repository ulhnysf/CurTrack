package com.example.curtrack.model

data class GoldSnapshot(
    val quotes: Map<GoldInstrument, CurrencyQuote>,
    val retained: Set<GoldInstrument> = emptySet(),
    val isPersisted: Boolean = false
) {

    val missing: Set<GoldInstrument>
        get() = GoldInstrument.entries.toSet() - quotes.keys

    val isComplete: Boolean
        get() = missing.isEmpty()

    val isFromCache: Boolean
        get() = retained.isNotEmpty()
}
