package com.example.curtrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.curtrack.ui.contingency.AppNavigation
import com.example.curtrack.ui.theme.CurTrackTheme
import com.example.curtrack.viewmodel.CurrencyViewModel

class MainActivity : ComponentActivity() {

    private val currencyViewModel by lazy {
        ViewModelProvider(
            this,
            CurrencyViewModel.Factory
        )[CurrencyViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            CurTrackTheme {

                val state by currencyViewModel.uiState
                    .collectAsStateWithLifecycle()

                AppNavigation(
                    state = state,
                    onRefresh = currencyViewModel::loadRates,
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
        super.onStop()
    }
}
