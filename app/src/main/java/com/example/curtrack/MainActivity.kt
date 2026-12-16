package com.example.curtrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.curtrack.ui.contingency.AppNavigation
import com.example.curtrack.ui.history.HistoryViewModel
import com.example.curtrack.ui.gold.GoldViewModel
import com.example.curtrack.ui.theme.CurTrackTheme
import com.example.curtrack.viewmodel.CurrencyViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val currencyViewModel by lazy {
        ViewModelProvider(
            this,
            CurrencyViewModel.Factory
        )[CurrencyViewModel::class.java]
    }

    private val historyViewModel by lazy {
        ViewModelProvider(
            this,
            HistoryViewModel.Factory(applicationContext)
        )[HistoryViewModel::class.java]
    }

    private val goldViewModel by lazy {
        ViewModelProvider(
            this,
            GoldViewModel.Factory(applicationContext)
        )[GoldViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                while (isActive) {

                    goldViewModel.prepareCache()

                    historyViewModel.refreshDaily(
                        includeGold = true,
                        prepareHourly = true
                    )
                    historyViewModel.refreshChartIfNeeded()

                    delay(60_000L)
                }
            }
        }

        setContent {
            CurTrackTheme {

                val state by currencyViewModel.uiState
                    .collectAsStateWithLifecycle()

                val historyState by historyViewModel.uiState
                    .collectAsStateWithLifecycle()

                val goldState by goldViewModel.state
                    .collectAsStateWithLifecycle()

                AppNavigation(
                    state = state,
                    historyState = historyState,
                    goldState = goldState,
                    onStartGold =
                        goldViewModel::startAutoRefresh,
                    onStopGold =
                        goldViewModel::stopAutoRefresh,
                    onRefreshGold = {
                        goldViewModel.refresh()
                        historyViewModel.refreshDaily(
                            force = true,
                            includeGold = true
                        )
                    },
                    onOpenChart =
                        historyViewModel::openCurrency,
                    onCloseChart =
                        historyViewModel::closeChart,
                    onHistoryPeriod =
                        historyViewModel::selectPeriod,
                    onRefreshChart =
                        historyViewModel::refreshChart,
                    onRefresh = {
                        currencyViewModel.loadRates()
                        historyViewModel.refreshDaily(
                            force = true
                        )
                    },
                    onAmount = currencyViewModel::updateAmount,
                    onFrom = currencyViewModel::selectFromCurrency,
                    onTo = currencyViewModel::selectToCurrency,
                    onSwap = currencyViewModel::swapCurrencies,
                    onConvert = currencyViewModel::convert
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        currencyViewModel.startAutoRefresh()
    }

    override fun onStop() {
        currencyViewModel.stopAutoRefresh()
        goldViewModel.stopAutoRefresh()
        historyViewModel.pauseDaily()
        historyViewModel.pauseChart()
        super.onStop()
    }
}
