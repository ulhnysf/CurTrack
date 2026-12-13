package com.example.curtrack.ui.contingency

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.curtrack.model.CurrencyQuote
import com.example.curtrack.viewmodel.CurrencyUiState
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val turkish = Locale.forLanguageTag("tr-TR")

private fun currencyName(code: String): String =
    when (code) {
        "USD" -> "Amerikan doları"
        "TRY" -> "Türk lirası"
        "EUR" -> "Euro"
        "GBP" -> "İngiliz sterlini"
        "JPY" -> "Japon yeni"
        "CHF" -> "İsviçre frangı"
        "CAD" -> "Kanada doları"
        "AUD" -> "Avustralya doları"
        else -> code
    }

private fun formatPrice(value: Double?): String {

    if (value == null) return "—"

    if (
        kotlin.math.abs(value) >= 1e12 ||
        (value != 0.0 && kotlin.math.abs(value) < 1e-6)
    ) {
        return String.format(turkish, "%.6g", value)
    }

    return NumberFormat.getNumberInstance(turkish).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 6
    }.format(value)
}

private fun formatTime(seconds: Long?): String {

    if (seconds == null) return "—"

    return DateTimeFormatter
        .ofPattern("dd.MM.yyyy HH:mm:ss", turkish)
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochSecond(seconds))
}

@Composable
fun AppNavigation(
    state: CurrencyUiState,
    onRefresh: () -> Unit,
    onAmount: (String) -> Unit,
    onFrom: (String) -> Unit,
    onTo: (String) -> Unit,
    onSwap: () -> Unit,
    onConvert: () -> Unit
) {

    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route ?: "rates"

    Scaffold(
        bottomBar = {
            NavigationBar {

                NavigationBarItem(
                    selected = currentRoute == "rates",
                    onClick = {
                        navController.navigate("rates") {
                            popUpTo("rates") {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Text("₺") },
                    label = { Text("Döviz kurları") }
                )

                NavigationBarItem(
                    selected = currentRoute == "converter",
                    onClick = {
                        navController.navigate("converter") {
                            popUpTo("rates") {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Text("⇄") },
                    label = { Text("Çevirici") }
                )
            }
        }
    ) { padding ->

        NavHost(
            navController = navController,
            startDestination = "rates",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            composable("rates") {
                RatesScreen(state, onRefresh)
            }

            composable("converter") {
                ConverterScreen(
                    state,
                    onAmount,
                    onFrom,
                    onTo,
                    onSwap,
                    onConvert
                )
            }
        }
    }
}

@Composable
private fun DataStatus(state: CurrencyUiState) {

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {

        if (state.isLoading || state.isRefreshing) {

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                if (state.isLoading)
                    "Kur verileri yükleniyor..."
                else
                    "Kur verileri yenileniyor..."
            )
        }

        if (state.isFromCache) {
            Text(
                text = "Son kayıtlı kur verileri gösteriliyor.",
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        if (state.tryQuotes.values.any { it.isStale }) {
            Text(
                text = "Bazı fiyatlar güncel değil.",
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        state.errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (state.lastUpdated != null) {
            Text(
                text = "En eski kur zamanı: " +
                    formatTime(state.lastUpdated),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun RatesScreen(
    state: CurrencyUiState,
    onRefresh: () -> Unit
) {

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        item {

            Text(
                text = "CurTrack",
                style = MaterialTheme.typography.headlineLarge
            )

            Text(
                text = "Döviz kurları",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onRefresh,
                enabled = !state.isLoading && !state.isRefreshing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kurları yenile")
            }
        }

        item {
            DataStatus(state)
        }

        items(
            items = state.supportedCurrencies.filter {
                it != "TRY"
            },
            key = { it }
        ) { currency ->

            RateCard(
                currency = currency,
                quote = state.tryQuotes[currency]
            )
        }

        item {
            ProviderInfo()
        }
    }
}

@Composable
private fun RateCard(
    currency: String,
    quote: CurrencyQuote?
) {

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Text(
                text = "$currency / TRY",
                style = MaterialTheme.typography.titleMedium
            )

            Text(currencyName(currency))

            if (quote == null) {

                Text("Kur verisi henüz alınamadı.")

            } else {

                Text(
                    text = "${formatPrice(quote.mid)} ₺",
                    style = MaterialTheme.typography.headlineSmall
                )

                Text("Alış: ${formatPrice(quote.bid)}")
                Text("Satış: ${formatPrice(quote.ask)}")

                Text("Günlük yüksek: ${formatPrice(quote.high)}")
                Text("Günlük düşük: ${formatPrice(quote.low)}")

                val change =
                    if (
                        quote.marketState == "open" &&
                        !quote.isStale &&
                        quote.dayChangePercent != null
                    ) {
                        "%${formatPrice(quote.dayChangePercent)}"
                    } else {
                        "—"
                    }

                Text("Günlük değişim: $change")

                val market = when (quote.marketState) {
                    "open" -> "Açık"
                    "closed" -> "Kapalı"
                    else -> "Bilinmiyor"
                }

                Text("Piyasa: $market")

                if (quote.isStale) {
                    Text(
                        text = "Son geçerli fiyat",
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                if (quote.isDerived) {
                    Text("Çapraz kur ile hesaplandı.")
                }

                Text(
                    text = "Veri zamanı: " +
                        formatTime(quote.lastUpdated),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun CurrencySelector(
    label: String,
    selected: String,
    currencies: List<String>,
    onSelect: (String) -> Unit
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    Column {

        Text(label)

        Box {

            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("$selected - ${currencyName(selected)}")
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {

                currencies.forEach { code ->

                    DropdownMenuItem(
                        text = {
                            Text("$code - ${currencyName(code)}")
                        },
                        onClick = {
                            expanded = false
                            onSelect(code)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ConverterScreen(
    state: CurrencyUiState,
    onAmount: (String) -> Unit,
    onFrom: (String) -> Unit,
    onTo: (String) -> Unit,
    onSwap: () -> Unit,
    onConvert: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            text = "Döviz çevirici",
            style = MaterialTheme.typography.headlineLarge
        )

        DataStatus(state)

        OutlinedTextField(
            value = state.amount,
            onValueChange = onAmount,
            label = { Text("Miktar") },
            singleLine = true,
            isError = state.inputError != null,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal
            ),
            modifier = Modifier.fillMaxWidth()
        )

        state.inputError?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error
            )
        }

        CurrencySelector(
            label = "Kaynak para birimi",
            selected = state.fromCurrency,
            currencies = state.supportedCurrencies,
            onSelect = onFrom
        )

        OutlinedButton(
            onClick = onSwap,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("⇄ Para birimlerini değiştir")
        }

        CurrencySelector(
            label = "Hedef para birimi",
            selected = state.toCurrency,
            currencies = state.supportedCurrencies,
            onSelect = onTo
        )

        Button(
            onClick = onConvert,
            enabled = state.inputError == null &&
                (
                    state.rates.isNotEmpty() ||
                    state.fromCurrency == state.toCurrency
                ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Hesapla")
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text("Dönüşüm sonucu")

                Text(
                    text = state.conversionResult?.let {
                        "${formatPrice(it)} ${state.toCurrency}"
                    } ?: "—",
                    style = MaterialTheme.typography.headlineMedium
                )

                Text(
                    text = "Hesaplamada orta fiyat kullanılır.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        ProviderInfo()
    }
}

@Composable
private fun ProviderInfo() {

    val uriHandler = LocalUriHandler.current

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        TextButton(
            onClick = {
                uriHandler.openUri("https://biquote.io/")
            }
        ) {
            Text("Veri kaynağı: biquote")
        }

        Text(
            text = "Fiyatlar bilgilendirme amaçlıdır. " +
                "Güncellik piyasa koşullarına bağlıdır.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
