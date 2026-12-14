package com.example.curtrack.data.repository

import com.example.curtrack.data.local.QuoteCache
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.remote.RetrofitInstance
import com.example.curtrack.domain.GoldQuoteNormalizer
import com.example.curtrack.model.GoldInstrument
import com.example.curtrack.model.GoldSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import kotlin.coroutines.coroutineContext

class GoldRepository(
    private val api: BiquoteApi = RetrofitInstance.api,
    private val cache: QuoteCache,
    private val clock: () -> Long = {
        Instant.now().epochSecond
    }
) {

    private val mutex = Mutex()

    private var records:
        Map<String, BiquoteQuoteDto?> = emptyMap()

    private var cacheReadAttempted = false

    private var persisted = false

    private suspend fun restoreCache() {

        if (cacheReadAttempted) return

        val saved = try {

            cache.read()

        } catch (error: CancellationException) {

            throw error

        } catch (_: Exception) {

            null
        }

        coroutineContext.ensureActive()

        if (saved != null) {

            val valid = GoldQuoteNormalizer.normalize(
                raw = saved,
                now = clock()
            )

            records = saved.filterKeys { symbol ->
                valid.keys.any {
                    it.symbol == symbol
                }
            }

            persisted = records.isNotEmpty()
        }

        cacheReadAttempted = true
    }

    private fun snapshot(
        retained: Set<GoldInstrument>
    ): GoldSnapshot? {

        val valid = GoldQuoteNormalizer.normalize(
            raw = records,
            now = clock()
        )

        if (valid.isEmpty()) {
            return null
        }

        val retainedProducts = retained.intersect(
            valid.keys
        )

        val quotes = valid.mapValues { (instrument, quote) ->

            if (instrument in retainedProducts) {

                quote.copy(isStale = true)

            } else {

                quote
            }
        }

        return GoldSnapshot(
            quotes = quotes,
            retained = retainedProducts,
            isPersisted = persisted
        )
    }

    suspend fun cachedGold(): GoldSnapshot? =
        mutex.withLock {

            restoreCache()

            snapshot(
                GoldInstrument.entries.toSet()
            )
        }

    suspend fun refreshGold(): GoldSnapshot =
        mutex.withLock {

            restoreCache()

            val incoming = try {

                api.latest(
                    GoldQuoteNormalizer.symbols
                )

            } catch (error: CancellationException) {

                throw error

            } catch (error: Exception) {

                coroutineContext.ensureActive()

                return@withLock snapshot(
                    GoldInstrument.entries.toSet()
                ) ?: throw error
            }

            coroutineContext.ensureActive()

            val now = clock()

            val previous = GoldQuoteNormalizer.normalize(
                records,
                now
            )

            val valid = GoldQuoteNormalizer.normalize(
                incoming,
                now
            )

            val merged =
                mutableMapOf<String, BiquoteQuoteDto?>()

            val retained =
                mutableSetOf<GoldInstrument>()

            val accepted =
                mutableSetOf<GoldInstrument>()

            for (instrument in GoldInstrument.entries) {

                val symbol = instrument.symbol

                val oldQuote = previous[instrument]

                val newQuote = valid[instrument]

                val oldDto = records[symbol]

                val newDto = incoming[symbol]

                // Compare full timestamps, including sub-seconds.
                val timestampRegressed =
                    oldQuote != null &&
                    newQuote != null &&
                    Instant.parse(
                        requireNotNull(newDto?.timestamp)
                    ).isBefore(
                        Instant.parse(
                            requireNotNull(oldDto?.timestamp)
                        )
                    )

                if (
                    newQuote != null &&
                    !timestampRegressed
                ) {

                    merged[symbol] = newDto

                    accepted.add(instrument)

                } else if (oldQuote != null) {

                    merged[symbol] = oldDto

                    retained.add(instrument)
                }
            }

            check(merged.isNotEmpty()) {
                "Geçerli altın fiyatı bulunamadı."
            }

            coroutineContext.ensureActive()

            if (accepted.isNotEmpty()) {

                records = merged.toMap()

                persisted = false

                persisted = try {

                    cache.write(records)

                    true

                } catch (error: CancellationException) {

                    throw error

                } catch (_: Exception) {

                    false
                }
            }

            coroutineContext.ensureActive()

            requireNotNull(
                snapshot(retained)
            ) {
                "Geçerli altın fiyatı bulunamadı."
            }
        }
}
