package com.example.curtrack.domain

import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.model.CurrencyQuote
import com.example.curtrack.model.GoldInstrument
import java.time.Instant

object GoldQuoteNormalizer {

    val symbols: List<String> =
        GoldInstrument.entries.map { it.symbol }

    fun normalize(
        raw: Map<String, BiquoteQuoteDto?>,
        now: Long = Instant.now().epochSecond
    ): Map<GoldInstrument, CurrencyQuote> {

        return GoldInstrument.entries.mapNotNull { instrument ->

            val dto = raw[instrument.symbol]

            if (
                dto?.source?.equals(
                    instrument.providerSource,
                    ignoreCase = true
                ) != true
            ) {
                return@mapNotNull null
            }

            QuoteNormalizer.validate(
                symbol = instrument.symbol,
                dto = dto,
                now = now,
                baseCurrency = "XAU",
                quoteCurrency = instrument.quoteCurrency
            )?.let { quote ->

                instrument to quote
            }

        }.toMap()
    }

    fun age(
        quotes: Map<GoldInstrument, CurrencyQuote>,
        now: Long = Instant.now().epochSecond
    ): Map<GoldInstrument, CurrencyQuote> {

        return quotes.mapValues { (_, quote) ->

            quote.copy(
                isStale = quote.isStale ||
                    now - quote.lastUpdated >
                    QuoteNormalizer.STALE_SECONDS
            )
        }
    }
}
