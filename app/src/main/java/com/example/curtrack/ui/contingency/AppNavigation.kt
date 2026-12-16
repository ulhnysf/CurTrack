package com.example.curtrack.ui.contingency

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import java.text.Normalizer
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.curtrack.model.CurrencyQuote
import com.example.curtrack.model.GoldInstrument
import com.example.curtrack.ui.gold.GoldScreen
import com.example.curtrack.ui.gold.GoldUiState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.awaitCancellation
import com.example.curtrack.domain.HistoryPeriod
import com.example.curtrack.ui.history.HistoryDataState
import com.example.curtrack.ui.history.HistoryUiState
import com.example.curtrack.viewmodel.CurrencyUiState
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val turkish = Locale.forLanguageTag("tr-TR")
private val Navy = Color(0xFF10243B)
private val Teal = Color(0xFF0F766E)

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFF475569),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFF92400E),
    background = Color(0xFFF1F5F9),
    onBackground = Navy,
    surface = Color.White,
    onSurface = Navy,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFCBD5E1)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF134E4A),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFCBD5E1),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF475569)
)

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
        "QAR" -> "Katar riyali"
        "SAR" -> "Suudi Arabistan riyali"
        "ZAR" -> "Güney Afrika randı"
        else -> code
    }

private fun currencyFlag(code: String): String =
    when (code) {
        "USD" -> "🇺🇸"
        "TRY" -> "🇹🇷"
        "EUR" -> "🇪🇺"
        "GBP" -> "🇬🇧"
        "JPY" -> "🇯🇵"
        "CHF" -> "🇨🇭"
        "CAD" -> "🇨🇦"
        "AUD" -> "🇦🇺"
        "QAR" -> "🇶🇦"
        "SAR" -> "🇸🇦"
        "ZAR" -> "🇿🇦"
        else -> ""
    }

private fun formatPrice(value: Double?): String {
    if (value == null || !value.isFinite()) return "—"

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
    historyState: HistoryUiState,
    goldState: GoldUiState,
    onStartGold: () -> Unit,
    onStopGold: () -> Unit,
    onRefreshGold: () -> Unit,
    onOpenChart: (String) -> Unit,
    onCloseChart: () -> Unit,
    onHistoryPeriod: (HistoryPeriod) -> Unit,
    onRefreshChart: () -> Unit,
    onRefresh: () -> Unit,
    onAmount: (String) -> Unit,
    onFrom: (String) -> Unit,
    onTo: (String) -> Unit,
    onSwap: () -> Unit,
    onConvert: () -> Unit
) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) {
            DarkColors
        } else {
            LightColors
        }
    ) {
        val navController = rememberNavController()
        val entry by navController.currentBackStackEntryAsState()
        val route = entry?.destination?.route ?: "rates"

        val isHistoryScreen =
            route == "history/{currency}"

        val currentGold = if (isHistoryScreen) {

            GoldInstrument.entries.firstOrNull {
                it.symbol ==
                    entry?.arguments?.getString("currency")
            }

        } else {
            null
        }

        val isGoldSection =
            route == "gold" || currentGold != null

        val lifecycleOwner = LocalLifecycleOwner.current

        val startGold by rememberUpdatedState(onStartGold)
        val stopGold by rememberUpdatedState(onStopGold)

        LaunchedEffect(isGoldSection, lifecycleOwner) {

            if (isGoldSection) {

                lifecycleOwner.lifecycle.repeatOnLifecycle(
                    Lifecycle.State.STARTED
                ) {

                    startGold()

                    try {
                        awaitCancellation()
                    } finally {
                        stopGold()
                    }
                }
            }
        }

        LaunchedEffect(route) {
            if (!isHistoryScreen) {
                onCloseChart()
            }
        }

        val keyboardVisible =
            WindowInsets.ime.getBottom(LocalDensity.current) > 0

        var showInfo by rememberSaveable {
            mutableStateOf(false)
        }

        Scaffold(
            modifier = Modifier.imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AppHeader(
                    route = if (currentGold != null) {
                        "gold-history"
                    } else {
                        route
                    },
                    refreshing = when {
                        isHistoryScreen ->
                            historyState.chart?.history?.isLoading
                                ?: true

                        isGoldSection ->
                            goldState.isLoading ||
                                goldState.isRetryDelayed

                        else ->
                            state.isLoading || state.isRefreshing
                    },
                    onRefresh = when {
                        isHistoryScreen -> onRefreshChart
                        isGoldSection -> onRefreshGold
                        else -> onRefresh
                    },
                    onInfo = { showInfo = true }
                )
            },
            bottomBar = {
                if (!keyboardVisible && !isHistoryScreen) {
                    NavigationBar(
                        containerColor =
                            MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            selected = route == "rates",
                            onClick = {
                                navController.navigate("rates") {
                                    popUpTo("rates") {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                NavigationGlyph(
                                    chart = true,
                                    selected = route == "rates"
                                )
                            },
                            label = { Text("Kurlar") }
                        )

                        NavigationBarItem(
                            selected = route == "gold",
                            onClick = {
                                navController.navigate("gold") {
                                    popUpTo("rates") {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Text(
                                    text = "Au",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            },
                            label = { Text("Altın") }
                        )

                        NavigationBarItem(
                            selected = route == "converter",
                            onClick = {
                                navController.navigate("converter") {
                                    popUpTo("rates") {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                NavigationGlyph(
                                    chart = false,
                                    selected = route == "converter"
                                )
                            },
                            label = { Text("Çevirici") }
                        )
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = "rates",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
            ) {
                composable("rates") {
                    RatesScreen(
                        state = state,
                        daily = historyState.daily,
                        onOpenHistory = { code ->
                            navController.navigate(
                                "history/$code"
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable("gold") {

                    GoldScreen(
                        state = goldState,
                        daily = historyState.daily,
                        onOpenHistory = { symbol ->

                            navController.navigate(
                                "history/$symbol"
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable("history/{currency}") { backStackEntry ->

                    val code = backStackEntry.arguments
                        ?.getString("currency")
                        .orEmpty()

                    val gold = GoldInstrument.entries.firstOrNull {
                        it.symbol == code
                    }

                    val validInstrument =
                        gold != null ||
                            (
                                code in state.supportedCurrencies &&
                                code != "TRY"
                            )

                    LaunchedEffect(code, validInstrument) {

                        if (
                            validInstrument &&
                            historyState.chart?.currency != code
                        ) {
                            onOpenChart(code)
                        }
                    }

                    if (validInstrument) {

                        CurrencyHistoryScreen(
                            currency = code,
                            title = gold?.title ?: currencyName(code),
                            quote = if (gold != null) {
                                goldState.quotes[gold]
                            } else {
                                state.tryQuotes[code]
                            },
                            gold = gold,
                            chart = historyState.chart
                                ?.takeIf {
                                    it.currency == code
                                },
                            daily = historyState.daily[code],
                            onBack = {
                                onCloseChart()
                                navController.popBackStack()
                            },
                            onPeriod = onHistoryPeriod,
                            onRetry = onRefreshChart
                        )

                    } else {

                        TextButton(
                            onClick = {
                                navController.popBackStack()
                            }
                        ) {
                            Text("Geçersiz ürün. Geri dön.")
                        }
                    }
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

        if (showInfo) {
            InformationDialog(
                onDismiss = { showInfo = false }
            )
        }
    }
}

@Composable
private fun AppHeader(
    route: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onInfo: () -> Unit
) {
    Surface(
        color = Navy,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CurTrack",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                TextButton(
                    onClick = onRefresh,
                    enabled = !refreshing,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color.White,
                        disabledContentColor = Color(0xFF94A3B8)
                    )
                ) {
                    Text("↻ Yenile")
                }

                TextButton(
                    onClick = onInfo,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color.White
                    )
                ) {
                    Text("ⓘ Bilgi")
                }
            }

            Text(
                text = when (route) {
                    "rates" -> "Döviz piyasası"
                    "gold" -> "Altın piyasası"
                    "gold-history" -> "Altın ayrıntıları"
                    "history/{currency}" -> "Döviz ayrıntıları"
                    else -> "Döviz çevirici"
                },
                color = Color(0xFFCBD5E1),
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun NavigationGlyph(
    chart: Boolean,
    selected: Boolean
) {
    val color = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Canvas(Modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()

        fun line(
            x1: Float,
            y1: Float,
            x2: Float,
            y2: Float
        ) {
            drawLine(
                color = color,
                start = Offset(w * x1, h * y1),
                end = Offset(w * x2, h * y2),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        if (chart) {
            line(.15f, .15f, .15f, .85f)
            line(.15f, .85f, .88f, .85f)
            line(.25f, .65f, .43f, .43f)
            line(.43f, .43f, .59f, .56f)
            line(.59f, .56f, .87f, .23f)
        } else {
            line(.15f, .33f, .85f, .33f)
            line(.65f, .13f, .85f, .33f)
            line(.65f, .53f, .85f, .33f)
            line(.85f, .67f, .15f, .67f)
            line(.35f, .47f, .15f, .67f)
            line(.35f, .87f, .15f, .67f)
        }
    }
}

@Composable
private fun InformationDialog(
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var linkError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = "Veri kaynağı ve fiyat bilgisi",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            ProvideTextStyle(
                MaterialTheme.typography.bodyLarge
            ) {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement =
                        Arrangement.spacedBy(14.dp)
                ) {

                    Text(
                        text = "Veri sağlayıcısı: biquote",
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        "Fiyatlar gösterge niteliğindedir. " +
                            "Bankaların ve döviz bürolarının " +
                            "işlem fiyatları farklı olabilir."
                    )

                    Text(
                        "Verilerin güncelliği piyasa " +
                            "koşullarına ve sağlayıcıya bağlıdır."
                    )

                    Text(
                        "Bağlantı olmadığında son kayıtlı " +
                            "veriler kullanılır. İlk veri kaydı " +
                            "için internet bağlantısı gerekir."
                    )

                    Text(
                        "Saatlik kayıtlar cihazın yerel " +
                            "saatine göre, günlük kayıtlar " +
                            "ise UTC tarihine göre gösterilir."
                    )

                    Text(
                        "Gram altın: Hakan Döviz'in has altın gram " +
                            "fiyatıdır. Fiziki gram altının işlem " +
                            "fiyatından farklı olabilir."
                    )

                    Text(
                        "Ons altın: ScoreCM üzerinden USD/troy ons " +
                            "cinsinden gösterilir."
                    )

                    Text(
                        "Çeyrek altın: Hakan Döviz'in yeni tarihli " +
                            "çeyrek altın kotasyonudur."
                    )

                    if (linkError) {
                        Text(
                            text = "Bağlantı açılamadı.",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    try {
                        uriHandler.openUri("https://biquote.io/")
                    } catch (_: IllegalArgumentException) {
                        linkError = true
                    }
                }
            ) {
                Text("Kaynağı aç")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}


@Composable
private fun MarketStatus(state: CurrencyUiState) {
    val quotes = state.tryQuotes.values

    val market = when {
        quotes.isEmpty() ->
            "Kur verileri bekleniyor"

        quotes.all { it.marketState == "closed" } ->
            "Piyasa kapalı"

        quotes.all { it.marketState == "open" } ->
            "Piyasa açık"

        else ->
            "Piyasa durumu: Karma veya bilinmiyor"
    }

    val stale = quotes.any { it.isStale }

    OutlinedCard(
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = if (
                    quotes.isNotEmpty() &&
                    (state.isFromCache || stale)
                ) {
                    "Son bildirilen durum: $market"
                } else {
                    market
                },
                fontWeight = FontWeight.SemiBold
            )

            if (state.isLoading || state.isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (state.isLoading)
                        "Kurlar yükleniyor..."
                    else
                        "Kurlar yenileniyor...",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (state.isFromCache) {
                Text(
                    text = "Son kayıtlı veriler kullanılıyor.",
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if (quotes.isNotEmpty() && quotes.all { it.isStale }) {
                Text(
                    text = "Son geçerli kurlar gösteriliyor.",
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodySmall
                )
            }



            state.errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun normalizeSearch(value: String): String {
    return Normalizer.normalize(
        value.lowercase(Locale.ROOT).replace('ı', 'i'),
        Normalizer.Form.NFD
    ).replace(Regex("\\p{M}+"), "").trim()
}

@Composable
fun RatesScreen(
    state: CurrencyUiState,
    daily: Map<String, HistoryDataState>,
    onOpenHistory: (String) -> Unit
) {

    val context = LocalContext.current.applicationContext
    val focusManager = LocalFocusManager.current

    val preferences = remember(context) {
        context.getSharedPreferences(
            "curtrack_watchlist",
            Context.MODE_PRIVATE
        )
    }

    var favorites by remember(preferences) {
        mutableStateOf(
            preferences.getStringSet(
                "favorite_currency_codes",
                emptySet()
            )?.toSet().orEmpty()
        )
    }

    var searchQuery by rememberSaveable {
        mutableStateOf("")
    }

    var favoritesOnly by rememberSaveable {
        mutableStateOf(false)
    }

    val normalizedQuery = normalizeSearch(searchQuery)

    val visibleCurrencies = state.supportedCurrencies
        .filter { it != "TRY" }
        .filter { code ->
            !favoritesOnly || code in favorites
        }
        .filter { code ->
            normalizeSearch(
                "$code ${currencyName(code)}"
            ).contains(normalizedQuery)
        }
        .sortedByDescending { code ->
            code in favorites
        }

    fun toggleFavorite(code: String) {

        val updated = if (code in favorites) {
            favorites - code
        } else {
            favorites + code
        }

        preferences.edit()
            .putStringSet(
                "favorite_currency_codes",
                updated.toSet()
            )
            .apply()

        favorites = updated
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        item {
            MarketStatus(state)
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Döviz ara") },
                    placeholder = {
                        Text("USD, dolar, euro...")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                        }
                    ),
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                }
                            ) {
                                Text("Temizle")
                            }
                        }
                    }
                )

                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = !favoritesOnly,
                        onClick = {
                            favoritesOnly = false
                            focusManager.clearFocus()
                        },
                        label = { Text("Tümü") }
                    )

                    FilterChip(
                        selected = favoritesOnly,
                        onClick = {
                            favoritesOnly = true
                            focusManager.clearFocus()
                        },
                        label = { Text("Favoriler") }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (favoritesOnly)
                        "Favori dövizler"
                    else
                        "TRY karşılıkları",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${visibleCurrencies.size} döviz",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (visibleCurrencies.isEmpty()) {
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (
                                favoritesOnly &&
                                favorites.isEmpty()
                            ) {
                                "Henüz favori döviz yok."
                            } else {
                                "Eşleşen döviz bulunamadı."
                            },
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = if (
                                favoritesOnly &&
                                favorites.isEmpty()
                            ) {
                                "Döviz kartlarındaki yıldız " +
                                    "simgesine dokunarak " +
                                    "favori ekleyebilirsin."
                            } else {
                                "Farklı bir para birimi ara."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        items(
            items = visibleCurrencies,
            key = { it }
        ) { code ->

            RateCard(
                code = code,
                quote = state.tryQuotes[code],
                daily = daily[code],
                onOpenHistory = {
                    focusManager.clearFocus()
                    onOpenHistory(code)
                },
                isFavorite = code in favorites,
                onToggleFavorite = {
                    toggleFavorite(code)
                }
            )
        }

        item {
            Text(
                text = "Veri kaynağı: biquote",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RateCard(
    code: String,
    quote: CurrencyQuote?,
    daily: HistoryDataState?,
    onOpenHistory: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit
) {
    var expanded by rememberSaveable {
        mutableStateOf(false)
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currencyFlag(code),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }

                Column(Modifier.weight(1f)) {
                    Text(
                        text = "$code / TRY",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = currencyName(code),
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.semantics {
                        contentDescription = if (isFavorite) {
                            "$code favorilerden çıkar"
                        } else {
                            "$code favorilere ekle"
                        }
                    }
                ) {
                    Text(
                        text = if (isFavorite) "★" else "☆",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isFavorite) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
            }

            if (quote == null) {
                Text("Kur verisi henüz alınamadı.")
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gösterge kuru",
                        style = MaterialTheme.typography.labelSmall,
                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )


                }

                Text(
                    text = "${formatPrice(quote.mid)} ₺",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Metric(
                        "Alış",
                        formatPrice(quote.bid),
                        Modifier.weight(1f)
                    )

                    Metric(
                        "Satış",
                        formatPrice(quote.ask),
                        Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Son geçerli fiyat",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            text = formatTime(quote.lastUpdated),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TextButton(
                        onClick = { expanded = !expanded }
                    ) {
                        Text(
                            if (expanded)
                                "Gizle ↑"
                            else
                                "Ayrıntılar ↓"
                        )
                    }
                }

                if (expanded) {
                    HorizontalDivider()

                    DailyStatisticsPanel(data = daily)


                }
            }

            OutlinedButton(
                onClick = onOpenHistory,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Grafiği incele ›")
            }
        }
    }
}

@Composable
private fun Metric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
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

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium
        )

        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = currencyFlag(selected),
                        style = MaterialTheme.typography.titleLarge
                    )

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = selected,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = currencyName(selected),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Text("⌄")
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                currencies.forEach { code ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                "${currencyFlag(code)} $code - " +
                                    currencyName(code)
                            )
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
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MarketStatus(state)

        OutlinedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Para birimi dönüştür",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = state.amount,
                    onValueChange = onAmount,
                    label = { Text("Miktar") },
                    singleLine = true,
                    isError = state.inputError != null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    supportingText = {
                        state.inputError?.let {
                            Text(it)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                CurrencySelector(
                    label = "Kaynak para birimi",
                    selected = state.fromCurrency,
                    currencies = state.supportedCurrencies,
                    onSelect = onFrom
                )

                FilledTonalButton(
                    onClick = {
                        focusManager.clearFocus()
                        onSwap()
                    },
                    modifier = Modifier.align(
                        Alignment.CenterHorizontally
                    )
                ) {
                    Text("⇅ Yer değiştir")
                }

                CurrencySelector(
                    label = "Hedef para birimi",
                    selected = state.toCurrency,
                    currencies = state.supportedCurrencies,
                    onSelect = onTo
                )

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onConvert()
                    },
                    enabled = state.inputError == null &&
                        (
                            state.rates.isNotEmpty() ||
                                state.fromCurrency ==
                                state.toCurrency
                        ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Text(
                        text = "Hesapla",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Navy,
                contentColor = Color.White
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Dönüşüm sonucu",
                    color = Color(0xFFCBD5E1)
                )

                Text(
                    text = state.conversionResult?.let {
                        "${formatPrice(it)} ${state.toCurrency}"
                    } ?: "—",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                val usesStaleRate =
                    state.conversionResult != null &&
                    state.fromCurrency != state.toCurrency &&
                    (
                        state.isFromCache ||
                        listOf(
                            state.fromCurrency,
                            state.toCurrency
                        ).any { code ->
                            code != "TRY" &&
                                state.tryQuotes[code]?.isStale == true
                        }
                    )

                Text(
                    text = if (usesStaleRate) {
                        "Son geçerli gösterge kuru üzerinden hesaplanır."
                    } else {
                        "Gösterge kuru üzerinden hesaplanır."
                    },
                    color = if (usesStaleRate) {
                        Color(0xFFFCD34D)
                    } else {
                        Color(0xFF5EEAD4)
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
