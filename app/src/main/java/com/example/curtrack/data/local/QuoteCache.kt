package com.example.curtrack.data.local

import com.example.curtrack.data.model.BiquoteQuoteDto

interface QuoteCache {

    suspend fun read(): Map<String, BiquoteQuoteDto?>?

    suspend fun write(
        quotes: Map<String, BiquoteQuoteDto?>
    )
}
