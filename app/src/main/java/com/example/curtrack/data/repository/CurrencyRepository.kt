package com.example.curtrack.data.repository

import com.example.curtrack.data.local.QuoteCache
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.model.RateSnapshot
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.remote.RetrofitInstance
import com.example.curtrack.domain.QuoteNormalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

class CurrencyRepository(
    private val api: BiquoteApi = RetrofitInstance.api,
    private val cache: QuoteCache? = null,
    private val clock: () -> Long = {
        Instant.now().epochSecond
    }
) {

    private val mutex = Mutex()

    private var lastSnapshot: RateSnapshot? = null

    private var cacheReadAttempted = false

    private suspend fun restoreIfNeeded() {

        if (cacheReadAttempted) {
            return
        }

        val restored = try {

            cache?.read()?.let { raw ->

                QuoteNormalizer.normalize(
                    raw,
                    clock()
                )
            }

        } catch (exception: CancellationException) {

            throw exception

        } catch (_: Exception) {

            // Missing, unreadable or invalid cache:
            // continue without restoring it.
            null
        }

        currentCoroutineContext().ensureActive()

        if (lastSnapshot == null) {
            lastSnapshot = restored
        }

        cacheReadAttempted = true
    }

    private fun validateProgress(
        previous: RateSnapshot?,
        candidate: RateSnapshot
    ) {

        if (previous == null) {
            return
        }

        for ((code, oldQuote) in previous.tryQuotes) {

            if (code !in QuoteNormalizer.requiredCurrencies) {
                continue
            }

            val newQuote = candidate.tryQuotes[code]
                ?: error("Required currency missing: $code")

            check(
                newQuote.lastUpdated >= oldQuote.lastUpdated
            ) {
                "Older quote received for $code"
            }
        }
    }

    private fun cachePayload(
        snapshot: RateSnapshot
    ): Map<String, BiquoteQuoteDto?> {

        return snapshot.quotes.mapValues {
            (_, quote) ->

            BiquoteQuoteDto(
                symbol = quote.symbol,
                mid = quote.mid,
                bid = quote.bid,
                ask = quote.ask,
                high = quote.high,
                low = quote.low,
                dayDiffPercent = quote.dayChangePercent,
                direction = quote.direction,
                timestamp = Instant.ofEpochSecond(
                    quote.lastUpdated
                ).toString(),
                marketState = quote.marketState,
                stale = quote.isStale,
                source = quote.source
            )
        }
    }

    suspend fun refresh(): RateSnapshot {

        return mutex.withLock {

            restoreIfNeeded()

            val response = api.latest(
                QuoteNormalizer.symbols
            )

            val now = clock()

            var snapshot = QuoteNormalizer.normalize(
                response,
                now
            )

            val previous = lastSnapshot

            if (previous != null) {

                val previousRaw = cachePayload(previous)

                val merged = response.toMutableMap()

                var retained = false

                // A response containing only regressed quotes is not
                // a successful refresh. Keep the existing error path.
                check(snapshot.tryQuotes.any { (code, quote) ->
                    val old = previous.tryQuotes[code]
                    old == null || quote.lastUpdated >= old.lastUpdated
                }) {
                    "No non-regressing currency quote received."
                }

                // Preserve individual required raw legs independently.
                // Re-normalization keeps the converter and displayed
                // prices consistent, including inverse and cross rates.
                for ((symbol, oldQuote) in previous.quotes) {

                    if (symbol in QuoteNormalizer.optionalSymbols.values) {
                        continue
                    }

                    val newQuote = snapshot.quotes[symbol]

                    if (newQuote == null ||
                        newQuote.lastUpdated < oldQuote.lastUpdated
                    ) {
                        val oldRaw = previousRaw.getValue(symbol)!!
                        merged[symbol] = oldRaw.copy(stale = true)
                        retained = true
                    }
                }

                for (
                    (code, symbol) in QuoteNormalizer.optionalSymbols
                ) {

                    val oldQuote =
                        previous.tryQuotes[code] ?: continue

                    val newQuote =
                        snapshot.tryQuotes[code]

                    if (
                        newQuote == null ||
                        newQuote.lastUpdated <
                            oldQuote.lastUpdated
                    ) {

                        val oldRaw =
                            previousRaw[symbol] ?: continue

                        merged[symbol] = oldRaw.copy(
                            stale = true
                        )

                        retained = true
                    }
                }

                if (retained) {

                    snapshot = QuoteNormalizer.normalize(
                        merged,
                        now
                    )
                }
            }

            validateProgress(
                previous = lastSnapshot,
                candidate = snapshot
            )

            currentCoroutineContext().ensureActive()

            try {

                cache?.write(
                    cachePayload(snapshot)
                )

            } catch (exception: CancellationException) {

                throw exception

            } catch (_: Exception) {

                // A storage failure must not discard
                // a valid network response.
            }

            currentCoroutineContext().ensureActive()

            lastSnapshot = snapshot

            snapshot
        }
    }

    suspend fun cached(): RateSnapshot? {

        return mutex.withLock {

            restoreIfNeeded()

            lastSnapshot?.let {
                QuoteNormalizer.age(it, clock())
            }
        }
    }
}
