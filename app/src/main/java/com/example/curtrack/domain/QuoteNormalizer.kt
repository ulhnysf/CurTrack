package com.example.curtrack.domain

import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.model.RateSnapshot
import com.example.curtrack.model.CurrencyQuote
import java.time.Instant

object QuoteNormalizer {

    internal val optionalSymbols = linkedMapOf(
        "QAR" to "QARTRY_HKN",
        "SAR" to "SARTRY_HKN",
        "ZAR" to "TRYZAR"
    )

    val symbols = listOf(
        "USDTRY",
        "EURUSD",
        "GBPUSD",
        "USDJPY",
        "USDCHF",
        "USDCAD",
        "AUDUSD",
        "EURTRY",
        "GBPTRY",
        "CHFTRY",
        "CADTRY",
        "AUDTRY",
        "TRYJPY"
    ) + optionalSymbols.values

    internal val requiredCurrencies = listOf(
        "USD",
        "EUR",
        "GBP",
        "JPY",
        "CHF",
        "CAD",
        "AUD"
    )

    val currencies =
        requiredCurrencies + optionalSymbols.keys

    const val STALE_SECONDS = 120L

    private fun price(value: Double?): Double? {
        return value?.takeIf {
            it.isFinite() && it > 0.0
        }
    }

    internal fun validate(
        symbol: String,
        dto: BiquoteQuoteDto?,
        now: Long,
        baseCurrency: String = symbol.take(3),
        quoteCurrency: String = symbol.takeLast(3)
    ): CurrencyQuote? {

        if (dto == null || dto.symbol != symbol) {
            return null
        }

        val mid = price(dto.mid) ?: return null

        val time = runCatching {
            Instant.parse(
                dto.timestamp ?: error("Missing timestamp")
            ).epochSecond
        }.getOrNull() ?: return null

        if (time <= 0 || time > now + 5) {
            return null
        }

        val bid = price(dto.bid)
        val ask = price(dto.ask)

        val spreadValid =
            bid != null &&
            ask != null &&
            bid <= mid &&
            mid <= ask

        val high = price(dto.high)
        val low = price(dto.low)

        val invalidRange =
            high != null &&
            low != null &&
            high < low

        val market = dto.marketState
            ?.lowercase()
            ?.takeIf {
                it == "open" || it == "closed"
            } ?: "unknown"

        return CurrencyQuote(
            symbol = symbol,
            baseCurrency = baseCurrency,
            quoteCurrency = quoteCurrency,
            mid = mid,
            lastUpdated = time,
            bid = if (spreadValid) bid else null,
            ask = if (spreadValid) ask else null,
            high = if (invalidRange) null else high,
            low = if (invalidRange) null else low,
            dayChangePercent = dto.dayDiffPercent
                ?.takeIf { it.isFinite() },
            direction = dto.direction
                ?.uppercase()
                ?.takeIf {
                    it in listOf("UP", "DOWN", "FLAT")
                },
            marketState = market,
            isStale = dto.stale != false ||
                now - time > STALE_SECONDS,
            source = dto.source,
            isDerived = false
        )
    }

    private fun invertTryQuote(
        quote: CurrencyQuote
    ): CurrencyQuote? {

        if (
            quote.baseCurrency != "TRY" ||
            quote.quoteCurrency !in setOf("JPY", "ZAR")
        ) {
            return null
        }

        val mid = price(1.0 / quote.mid)
            ?: return null

        val bid = quote.ask?.let {
            price(1.0 / it)
        }

        val ask = quote.bid?.let {
            price(1.0 / it)
        }

        val spreadValid =
            bid != null &&
            ask != null &&
            bid <= mid &&
            mid <= ask

        val change = quote.dayChangePercent
            ?.takeIf { it > -100.0 }
            ?.let {
                -100.0 * it / (100.0 + it)
            }
            ?.takeIf { it.isFinite() }

        return CurrencyQuote(
            symbol = "${quote.quoteCurrency}TRY",
            baseCurrency = quote.quoteCurrency,
            quoteCurrency = "TRY",
            mid = mid,
            lastUpdated = quote.lastUpdated,
            bid = if (spreadValid) bid else null,
            ask = if (spreadValid) ask else null,
            high = quote.low?.let {
                price(1.0 / it)
            },
            low = quote.high?.let {
                price(1.0 / it)
            },
            dayChangePercent = change,
            direction = when (quote.direction) {
                "UP" -> "DOWN"
                "DOWN" -> "UP"
                "FLAT" -> "FLAT"
                else -> null
            },
            marketState = quote.marketState,
            isStale = quote.isStale,
            source = quote.source,
            isDerived = true
        )
    }

    private fun derive(
        code: String,
        leg: CurrencyQuote,
        usdTry: CurrencyQuote
    ): CurrencyQuote? {

        val inverse = leg.baseCurrency == "USD"

        val mid = price(
            if (inverse) {
                usdTry.mid / leg.mid
            } else {
                usdTry.mid * leg.mid
            }
        ) ?: return null

        val bid = usdTry.bid?.let { usdBid ->
            (if (inverse) leg.ask else leg.bid)?.let { legPrice ->
                price(
                    if (inverse) {
                        usdBid / legPrice
                    } else {
                        usdBid * legPrice
                    }
                )
            }
        }

        val ask = usdTry.ask?.let { usdAsk ->
            (if (inverse) leg.bid else leg.ask)?.let { legPrice ->
                price(
                    if (inverse) {
                        usdAsk / legPrice
                    } else {
                        usdAsk * legPrice
                    }
                )
            }
        }

        val spreadValid =
            bid != null &&
            ask != null &&
            bid <= mid &&
            mid <= ask

        val market = when {
            usdTry.marketState == "closed" ||
                leg.marketState == "closed" -> "closed"

            usdTry.marketState == "open" &&
                leg.marketState == "open" -> "open"

            else -> "unknown"
        }

        return CurrencyQuote(
            symbol = "${code}TRY",
            baseCurrency = code,
            quoteCurrency = "TRY",
            mid = mid,
            lastUpdated = minOf(
                leg.lastUpdated,
                usdTry.lastUpdated
            ),
            bid = if (spreadValid) bid else null,
            ask = if (spreadValid) ask else null,
            marketState = market,
            isStale = leg.isStale || usdTry.isStale,
            isDerived = true
        )
    }

    fun normalize(
        raw: Map<String, BiquoteQuoteDto?>,
        now: Long = Instant.now().epochSecond
    ): RateSnapshot {

        val quotes = symbols.mapNotNull { symbol ->

            val dto = raw[symbol]

            if (
                symbol.endsWith("_HKN") &&
                !dto?.source.equals(
                    "hakandoviz",
                    ignoreCase = true
                )
            ) {
                return@mapNotNull null
            }

            val pair = symbol.substringBefore('_')

            validate(
                symbol = symbol,
                dto = dto,
                now = now,
                baseCurrency = pair.take(3),
                quoteCurrency = pair.takeLast(3)
            )?.let {
                symbol to it
            }
        }.toMap()

        val usd = quotes["USDTRY"]
            ?: error("USD/TRY verisi eksik veya gecersiz.")

        val selected = linkedMapOf(
            "USD" to usd
        )

        for (code in requiredCurrencies.filter { it != "USD" }) {

            val direct = quotes["${code}TRY"]
                ?: if (code == "JPY") {
                    quotes["TRYJPY"]?.let {
                        invertTryQuote(it)
                    }
                } else {
                    null
                }

            val leg = quotes["${code}USD"]
                ?: quotes["USD$code"]

            val derived = leg?.let {
                derive(code, it, usd)
            }

            val chosen = when {

                direct != null &&
                    !direct.isStale -> direct

                derived != null &&
                    !derived.isStale -> derived

                else -> direct ?: derived

            } ?: error(
                "$code kuru eksik veya gecersiz."
            )

            selected[code] = chosen
        }

        for ((code, symbol) in optionalSymbols) {

            val rawQuote = quotes[symbol] ?: continue

            val normalized = if (code == "ZAR") {
                invertTryQuote(rawQuote)
            } else {
                rawQuote
            } ?: continue

            if (
                normalized.baseCurrency != code ||
                normalized.quoteCurrency != "TRY"
            ) {
                continue
            }

            if (price(usd.mid / normalized.mid) == null) {
                continue
            }

            selected[code] = normalized
        }

        val tryRates = selected.mapValues {
            it.value.mid
        }

        val rates = tryRates.mapValues { (_, mid) ->
            price(usd.mid / mid)
                ?: error("Gecersiz normalize kur.")
        } + ("TRY" to usd.mid)

        return RateSnapshot(
            quotes = quotes,
            tryQuotes = selected.toMap(),
            tryRates = tryRates,
            rates = rates,
            lastUpdated = selected.values.minOf {
                it.lastUpdated
            }
        )
    }

    fun age(
        snapshot: RateSnapshot,
        now: Long = Instant.now().epochSecond
    ): RateSnapshot {

        fun mark(quote: CurrencyQuote): CurrencyQuote {
            return quote.copy(
                isStale = quote.isStale ||
                    now - quote.lastUpdated > STALE_SECONDS
            )
        }

        return snapshot.copy(
            quotes = snapshot.quotes.mapValues {
                mark(it.value)
            },
            tryQuotes = snapshot.tryQuotes.mapValues {
                mark(it.value)
            }
        )
    }
}
