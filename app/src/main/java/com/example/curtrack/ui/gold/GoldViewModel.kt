package com.example.curtrack.ui.gold

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.curtrack.data.repository.GoldRepository
import com.example.curtrack.data.repository.GoldRepositoryFactory
import com.example.curtrack.domain.GoldQuoteNormalizer
import com.example.curtrack.model.GoldSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant

class GoldViewModel(
    private val repository: GoldRepository,
    private val clock: () -> Long = {
        Instant.now().epochSecond
    },
    private val elapsedMs: () -> Long = {
        System.nanoTime() / 1_000_000L
    }
) : ViewModel() {

    companion object {

        const val REFRESH_INTERVAL_MS = 10_000L

        const val RETRY_INTERVAL_MS = 60_000L

        const val PREPARATION_INTERVAL_MS = 300_000L
    }

    private val _state = MutableStateFlow(
        GoldUiState()
    )

    val state: StateFlow<GoldUiState> =
        _state.asStateFlow()

    private val refreshRequests =
        Channel<Unit>(Channel.CONFLATED)

    private var refreshJob: Job? = null

    private var autoRefreshRequested = false

    private var lastRefreshFinishedMs: Long? = null

    private var lastRefreshNeedsPreparationRetry = false

    private fun aged(
        snapshot: GoldSnapshot?
    ): GoldSnapshot? {

        return snapshot?.copy(
            quotes = GoldQuoteNormalizer.age(
                snapshot.quotes,
                clock()
            )
        )
    }

    private fun messageFor(
        snapshot: GoldSnapshot
    ): String? {

        return when {

            snapshot.isFromCache &&
                snapshot.retained.containsAll(snapshot.quotes.keys) ->
                "Altın fiyatları güncellenemedi."

            snapshot.isFromCache ->
                "Bazı altın fiyatları güncellenemedi. " +
                    "Son geçerli fiyatlar gösteriliyor."

            !snapshot.isComplete ->
                "Bazı altın fiyatları alınamadı."

            else -> null
        }
    }

    /**
     * Prepare real quotes while the app is in the foreground,
     * even if the gold section has never been opened.
     * Share the refresh job with the interactive gold screen.
     */
    fun prepareCache() {

        if (refreshJob?.isActive == true) {
            return
        }

        val minimumInterval = if (lastRefreshNeedsPreparationRetry) {
            RETRY_INTERVAL_MS
        } else {
            PREPARATION_INTERVAL_MS
        }

        val previous = lastRefreshFinishedMs

        if (previous != null &&
            elapsedMs() - previous < minimumInterval
        ) {
            return
        }

        launchRefresh()
    }

    fun startAutoRefresh() {

        autoRefreshRequested = true

        launchRefresh()
    }

    private fun launchRefresh() {

        if (refreshJob?.isActive == true) {
            return
        }

        refreshRequests.tryReceive()

        refreshJob = viewModelScope.launch {

            while (isActive) {

                _state.value = _state.value.copy(
                    snapshot = aged(
                        _state.value.snapshot
                    ),
                    isLoading = true,
                    isRetryDelayed = false
                )

                val degraded = try {

                    if (_state.value.snapshot == null) {

                        val cached =
                            repository.cachedGold()

                        ensureActive()

                        if (cached != null) {

                            _state.value =
                                _state.value.copy(
                                    snapshot = cached
                                )
                        }
                    }

                    val result =
                        repository.refreshGold()

                    ensureActive()

                    val needsRetry =
                        result.isFromCache ||
                            !result.isComplete

                    _state.value = GoldUiState(
                        snapshot = result,
                        isLoading = false,
                        isRetryDelayed = needsRetry,
                        errorMessage = messageFor(
                            result
                        )
                    )

                    needsRetry

                } catch (
                    error: CancellationException
                ) {

                    throw error

                } catch (_: Exception) {

                    ensureActive()

                    val previous = aged(
                        _state.value.snapshot
                    )

                    val retained = previous?.copy(
                        quotes = previous.quotes.mapValues {
                            (_, quote) ->
                            quote.copy(isStale = true)
                        },
                        retained = previous.quotes.keys
                    )

                    _state.value = GoldUiState(
                        snapshot = retained,
                        isLoading = false,
                        isRetryDelayed = true,
                        errorMessage = if (
                            retained == null
                        ) {
                            "Altın fiyatları alınamadı."
                        } else {
                            "Altın fiyatları güncellenemedi."
                        }
                    )

                    true
                }

                lastRefreshFinishedMs = elapsedMs()

                lastRefreshNeedsPreparationRetry =
                    degraded || _state.value.snapshot?.isPersisted != true

                // A preparation call is a single request. If the
                // gold section was opened meanwhile, use the same
                // result and continue its normal refresh loop.
                if (!autoRefreshRequested) {
                    break
                }

                if (degraded) {

                    delay(RETRY_INTERVAL_MS)

                    refreshRequests.tryReceive()

                } else {

                    withTimeoutOrNull(
                        REFRESH_INTERVAL_MS
                    ) {
                        refreshRequests.receive()
                    }
                }
            }
        }
    }

    fun refresh() {

        if (refreshJob?.isActive != true) {

            startAutoRefresh()

            return
        }

        if (
            _state.value.isLoading ||
            _state.value.isRetryDelayed
        ) {
            return
        }

        refreshRequests.trySend(Unit)
    }

    fun stopAutoRefresh() {

        autoRefreshRequested = false

        refreshJob?.cancel()

        refreshJob = null

        refreshRequests.tryReceive()

        _state.value = _state.value.copy(
            snapshot = aged(
                _state.value.snapshot
            ),
            isLoading = false,
            isRetryDelayed = false
        )
    }

    class Factory(
        context: Context
    ) : ViewModelProvider.Factory {

        private val appContext =
            context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {

            require(
                modelClass == GoldViewModel::class.java
            ) {
                "Unsupported ViewModel class."
            }

            return GoldViewModel(
                repository = GoldRepositoryFactory.create(
                    appContext
                )
            ) as T
        }
    }
}
