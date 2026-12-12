package com.example.curtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.curtrack.data.local.FileQuoteCache
import androidx.lifecycle.viewModelScope
import com.example.curtrack.data.model.RateSnapshot
import com.example.curtrack.data.repository.CurrencyRepository
import com.example.curtrack.domain.CurrencyConverter
import com.example.curtrack.domain.QuoteNormalizer
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class CurrencyViewModel(
    private val repository: CurrencyRepository,
    private val monotonicMillis: () -> Long = {
        System.nanoTime() / 1_000_000L
    },
    private val epochSeconds: () -> Long = {
        Instant.now().epochSecond
    }
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CurrencyUiState()
    )

    val uiState: StateFlow<CurrencyUiState> =
        _uiState.asStateFlow()

    private var refreshJob: Job? = null

    private var autoRefreshJob: Job? = null

    private var failureCount = 0

    private var nextAutoAt: Long? = null

    private var retryNotBefore: Long? = null

    companion object {

        const val REFRESH_INTERVAL_MS = 10_000L

        const val MAX_BACKOFF_MS = 60_000L

        val Factory: ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(
                    modelClass: Class<T>,
                    extras: CreationExtras
                ): T {

                    require(
                        modelClass == CurrencyViewModel::class.java
                    )

                    val application = requireNotNull(
                        extras[
                            ViewModelProvider
                                .AndroidViewModelFactory
                                .APPLICATION_KEY
                        ]
                    )

                    return CurrencyViewModel(
                        CurrencyRepository(
                            cache = FileQuoteCache(application)
                        )
                    ) as T
                }
            }
    }

    // Public operations are called on the main thread.

    fun loadRates() {
        requestRefresh()
    }

    private fun requestRefresh(): Job? {

        refreshJob?.let { current ->
            if (!current.isCompleted) {
                return current
            }
        }

        val now = monotonicMillis()

        if (retryNotBefore?.let { now < it } == true) {
            return null
        }

        val job = viewModelScope.launch(
            start = CoroutineStart.LAZY
        ) {

            _uiState.update { state ->

                state.copy(
                    isLoading = state.rates.isEmpty(),
                    isRefreshing = state.rates.isNotEmpty(),
                    errorMessage = null
                )
            }

            try {

                if (_uiState.value.rates.isEmpty()) {

                    val restored = repository.cached()

                    if (restored != null) {

                        applySnapshot(
                            snapshot = restored,
                            fromCache = true,
                            error = null
                        )

                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = true
                            )
                        }
                    }
                }

                val snapshot = repository.refresh()

                applySnapshot(
                    snapshot = snapshot,
                    fromCache = false,
                    error = null
                )

                failureCount = 0
                retryNotBefore = null

                nextAutoAt =
                    monotonicMillis() + REFRESH_INTERVAL_MS

            } catch (exception: CancellationException) {

                throw exception

            } catch (exception: Exception) {

                scheduleRetry(exception)

                val cached = repository.cached()

                val message = errorMessage(exception)

                if (cached != null) {

                    applySnapshot(
                        snapshot = cached,
                        fromCache = true,
                        error = message
                    )

                } else {

                    _uiState.update {
                        it.copy(
                            isFromCache = false,
                            errorMessage = message
                        )
                    }
                }

            } finally {

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false
                    )
                }
            }
        }

        refreshJob = job

        job.start()

        return job
    }

    private fun applySnapshot(
        snapshot: RateSnapshot,
        fromCache: Boolean,
        error: String?
    ) {

        _uiState.update { previous ->

            var updated = previous.copy(
                quotes = snapshot.quotes,
                tryQuotes = snapshot.tryQuotes,
                rates = snapshot.rates,
                tryRates = snapshot.tryRates,
                lastUpdated = snapshot.lastUpdated,
                isFromCache = fromCache,
                errorMessage = error
            )

            if (previous.conversionResult != null) {

                updated = calculate(updated)
            }

            updated
        }
    }

    private fun retryAfterMillis(
        exception: Exception
    ): Long? {

        if (exception !is HttpException) {
            return null
        }

        val header = exception.response()
            ?.headers()
            ?.get("Retry-After")
            ?.trim()
            ?: return null

        val seconds = header.toLongOrNull()
            ?: runCatching {

                ZonedDateTime.parse(
                    header,
                    DateTimeFormatter.RFC_1123_DATE_TIME
                ).toEpochSecond() - epochSeconds()

            }.getOrNull()
            ?: return null

        return seconds.coerceIn(
            0L,
            Long.MAX_VALUE / 2000L
        ) * 1000L
    }

    private fun scheduleRetry(
        exception: Exception
    ) {

        failureCount = minOf(
            failureCount + 1,
            4
        )

        val backoff = minOf(
            REFRESH_INTERVAL_MS *
                (1L shl (failureCount - 1)),
            MAX_BACKOFF_MS
        )

        val rateLimitWait =
            if (exception is HttpException &&
                exception.code() == 429
            ) {
                60_000L
            } else {
                0L
            }

        val wait = maxOf(
            backoff,
            rateLimitWait,
            retryAfterMillis(exception) ?: 0L
        )

        val deadline = monotonicMillis() + wait

        retryNotBefore = deadline

        nextAutoAt = deadline
    }

    private fun errorMessage(
        exception: Exception
    ): String {

        return when (exception) {

            is HttpException -> when (
                exception.code()
            ) {

                429 -> "İstek sınırına ulaşıldı. " +
                    "Bir süre sonra yeniden denenecek."

                in 500..599 ->
                    "Veri sunucusuna şu anda ulaşılamıyor."

                else ->
                    "API isteği başarısız oldu."
            }

            is JsonParseException ->
                "Sunucudan geçersiz veri alındı."

            is IOException ->
                "Bağlantı hatası. İnternetinizi kontrol edin."

            is IllegalStateException ->
                "Kur verileri eksik veya geçersiz."

            else ->
                "Beklenmeyen bir hata oluştu."
        }
    }

    private fun validateAmount(amount: String): String? {

        return try {

            CurrencyConverter.parseAmount(amount)

            null

        } catch (_: IllegalArgumentException) {

            "Geçerli bir miktar giriniz. " +
                "Ondalık virgül veya nokta kullanabilirsiniz."
        }
    }

    fun updateAmount(amount: String) {

        _uiState.update {
            it.copy(
                amount = amount,
                conversionResult = null,
                inputError = validateAmount(amount)
            )
        }
    }


    fun selectFromCurrency(code: String) {

        _uiState.update { state ->

            if (code !in state.supportedCurrencies) {

                state.copy(
                    conversionResult = null,
                    inputError = "Desteklenmeyen para birimi."
                )

            } else {

                state.copy(
                    fromCurrency = code,
                    conversionResult = null,
                    inputError = validateAmount(state.amount)
                )
            }
        }
    }

    fun selectToCurrency(code: String) {

        _uiState.update { state ->

            if (code !in state.supportedCurrencies) {

                state.copy(
                    conversionResult = null,
                    inputError = "Desteklenmeyen para birimi."
                )

            } else {

                state.copy(
                    toCurrency = code,
                    conversionResult = null,
                    inputError = validateAmount(state.amount)
                )
            }
        }
    }

    fun swapCurrencies() {

        _uiState.update { state ->

            state.copy(
                fromCurrency = state.toCurrency,
                toCurrency = state.fromCurrency,
                conversionResult = null,
                inputError = validateAmount(state.amount)
            )
        }
    }

    private fun calculate(
        state: CurrencyUiState
    ): CurrencyUiState {

        return try {

            val result = CurrencyConverter.convert(
                amount = state.amount,
                fromCurrency = state.fromCurrency,
                toCurrency = state.toCurrency,
                rates = state.rates
            )

            state.copy(
                conversionResult = result,
                inputError = null
            )

        } catch (_: IllegalArgumentException) {

            state.copy(
                conversionResult = null,
                inputError = "Geçerli bir miktar ve " +
                    "para birimi seçiniz."
            )

        } catch (_: IllegalStateException) {

            state.copy(
                conversionResult = null,
                errorMessage = state.errorMessage
                    ?: "Dönüşüm için gerekli kur verisi bulunamadı."
            )
        }
    }

    fun convert() {

        _uiState.update { state ->
            calculate(state)
        }
    }

    private fun updateCachedAge() {

        val now = epochSeconds()

        _uiState.update { state ->

            if (state.rates.isEmpty()) {

                state

            } else {

                val snapshot = RateSnapshot(
                    quotes = state.quotes,
                    tryQuotes = state.tryQuotes,
                    tryRates = state.tryRates,
                    rates = state.rates,
                    lastUpdated = state.lastUpdated
                        ?: return@update state
                )

                val aged = QuoteNormalizer.age(
                    snapshot,
                    now
                )

                state.copy(
                    quotes = aged.quotes,
                    tryQuotes = aged.tryQuotes
                )
            }
        }
    }


    fun startAutoRefresh() {

        if (autoRefreshJob?.isActive == true) {
            return
        }

        autoRefreshJob = viewModelScope.launch {

            while (isActive) {

                val pending = refreshJob

                if (pending != null &&
                    !pending.isCompleted
                ) {

                    pending.join()
                    continue
                }

                val now = monotonicMillis()

                val wait = maxOf(
                    nextAutoAt ?: now,
                    retryNotBefore ?: now
                ) - now

                if (wait > 0L) {

                    updateCachedAge()

                    delay(minOf(wait, 1000L).milliseconds)

                    continue
                }

                val request = requestRefresh()

                if (request != null) {

                    request.join()

                } else {

                    delay(1000L.milliseconds)
                }
            }
        }
    }

    fun stopAutoRefresh() {

        autoRefreshJob?.cancel()

        autoRefreshJob = null

        refreshJob?.cancel()
    }
}
