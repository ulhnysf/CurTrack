package com.example.curtrack

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.curtrack.viewmodel.CurrencyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CurrencyViewModelFactoryTest {

    @Test
    fun factory_createsAndReusesViewModel() {

        runBlocking {

            withContext(Dispatchers.Main) {

                val application = InstrumentationRegistry
                    .getInstrumentation()
                    .targetContext
                    .applicationContext as Application

                val extras = MutableCreationExtras().apply {

                    this[
                        ViewModelProvider
                            .AndroidViewModelFactory
                            .APPLICATION_KEY
                    ] = application
                }

                val store = ViewModelStore()

                try {

                    val provider = ViewModelProvider.create(
                        store,
                        CurrencyViewModel.Factory,
                        extras
                    )

                    val first = provider[
                        CurrencyViewModel::class
                    ]

                    val second = provider[
                        CurrencyViewModel::class
                    ]

                    assertSame(first, second)

                    assertEquals(
                        11,
                        first.uiState.value
                            .supportedCurrencies.size
                    )

                    assertTrue(
                        first.uiState.value.rates.isEmpty()
                    )

                    assertFalse(
                        first.uiState.value.isLoading
                    )

                } finally {

                    store.clear()
                }
            }
        }
    }
}
