package com.example.curtrack.data.repository

import com.example.curtrack.data.model.RateSnapshot
import com.example.curtrack.data.remote.BiquoteApi
import com.example.curtrack.data.remote.RetrofitInstance
import com.example.curtrack.domain.QuoteNormalizer
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

class CurrencyRepository(
    private val api: BiquoteApi = RetrofitInstance.api,
    private val clock: () -> Long = {
        Instant.now().epochSecond
    }
) {

    private val mutex = Mutex()

    private var lastSnapshot: RateSnapshot? = null

    private fun validateProgress(
        previous: RateSnapshot?,
        candidate: RateSnapshot
    ) {

        if (previous == null) {
            return
        }

        for ((code, oldQuote) in previous.tryQuotes) {

            val newQuote = candidate.tryQuotes[code]
                ?: error("Required currency missing: $code")

            check(
                newQuote.lastUpdated >= oldQuote.lastUpdated
            ) {
                "Older quote received for $code"
            }
        }
    }

    suspend fun refresh(): RateSnapshot {

        return mutex.withLock {

            val response = api.latest(
                QuoteNormalizer.symbols
            )

            val snapshot = QuoteNormalizer.normalize(
                response,
                clock()
            )

            validateProgress(
                previous = lastSnapshot,
                candidate = snapshot
            )

            currentCoroutineContext().ensureActive()

            lastSnapshot = snapshot

            snapshot
        }
    }

    suspend fun cached(): RateSnapshot? {

        return mutex.withLock {

            lastSnapshot?.let {
                QuoteNormalizer.age(it, clock())
            }
        }
    }
}
