package com.example.curtrack.ui.gold

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.curtrack.model.CurrencyQuote
import com.example.curtrack.model.GoldInstrument
import com.example.curtrack.ui.contingency.DailyStatisticsPanel
import com.example.curtrack.ui.history.HistoryDataState
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val goldLocale =
    Locale.forLanguageTag("tr-TR")

private fun goldPrice(
    value: Double?,
    instrument: GoldInstrument
): String {

    if (
        value == null ||
        !value.isFinite() ||
        value <= 0.0
    ) {
        return "—"
    }

    val formatter =
        NumberFormat.getNumberInstance(goldLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 4
        }

    return formatter.format(value) +
        " " + instrument.priceSuffix
}

private fun goldTime(
    epochSeconds: Long
): String {

    return DateTimeFormatter.ofPattern(
        "dd.MM.yyyy HH:mm:ss",
        goldLocale
    ).withZone(
        ZoneId.systemDefault()
    ).format(
        Instant.ofEpochSecond(epochSeconds)
    )
}

@Composable
internal fun GoldScreen(
    state: GoldUiState,
    daily: Map<String, HistoryDataState>,
    onOpenHistory: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 14.dp,
            vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        item {

            GoldMarketStatus(state)
        }

        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = "Altın fiyatları",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "3 altın türü",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(
            items = GoldInstrument.entries,
            key = { it.symbol }
        ) { instrument ->

            GoldRateCard(
                instrument = instrument,
                quote = state.quotes[instrument],
                daily = daily[instrument.symbol],
                onOpenHistory = {
                    onOpenHistory(instrument.symbol)
                }
            )
        }

        item {

            Text(
                text = "Veri sağlayıcısı: biquote",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GoldMarketStatus(
    state: GoldUiState
) {

    val quotes = state.quotes.values

    val market = when {

        quotes.isEmpty() ->
            "Altın verileri bekleniyor"

        quotes.all { it.marketState == "closed" } ->
            "Piyasa kapalı"

        quotes.all { it.marketState == "open" } ->
            "Piyasa açık"

        else ->
            "Piyasa durumu: Karma veya bilinmiyor"
    }

    val stale = quotes.any { it.isStale }
    val allStale = quotes.isNotEmpty() && quotes.all { it.isStale }
    val allRetained = state.snapshot?.let { snapshot ->
        snapshot.quotes.isNotEmpty() &&
            snapshot.retained.containsAll(snapshot.quotes.keys)
    } == true
    val status = if (
        quotes.isNotEmpty() &&
        (state.isFromCache || stale || state.snapshot?.isComplete != true)
    ) {
        "Son bildirilen durum: $market"
    } else {
        market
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
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {

            Text(
                text = status,
                fontWeight = FontWeight.SemiBold
            )

            if (state.isLoading) {

                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (quotes.isEmpty())
                        "Altın fiyatları yükleniyor..."
                    else
                        "Altın fiyatları yenileniyor...",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (allRetained) {
                Text(
                    text = "Son kayıtlı veriler kullanılıyor.",
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if (allStale) {
                Text(
                    text = "Son geçerli fiyatlar gösteriliyor.",
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            state.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (
                state.snapshot != null &&
                !state.snapshot.isPersisted
            ) {

                Text(
                    text = "Fiyatlar cihaza kaydedilemedi.",
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun GoldRateCard(
    instrument: GoldInstrument,
    quote: CurrencyQuote?,
    daily: HistoryDataState?,
    onOpenHistory: () -> Unit
) {

    var expanded by rememberSaveable(
        instrument.symbol
    ) {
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFDE68A),
                    contentColor = Color(0xFF78350F)
                ) {

                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = "Au",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = instrument.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (quote == null) {

                Text(
                    text = "Fiyat verisi henüz alınamadı.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

            } else {

                Text(
                    text = "Gösterge fiyatı",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = goldPrice(
                        quote.mid,
                        instrument
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${instrument.quoteCurrency} / ${instrument.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    GoldMetric(
                        label = "Alış",
                        value = goldPrice(
                            quote.bid,
                            instrument
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    GoldMetric(
                        label = "Satış",
                        value = goldPrice(
                            quote.ask,
                            instrument
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {

                    if (quote != null) {

                        Text(
                            text = "Son geçerli fiyat",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            text = goldTime(
                                quote.lastUpdated
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "Kaynak: ${instrument.providerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = {
                        expanded = !expanded
                    }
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

                DailyStatisticsPanel(
                    data = daily,
                    priceSuffix = instrument.priceSuffix,
                    isGold = true
                )
            }

            OutlinedButton(
                onClick = onOpenHistory,
                modifier = Modifier.fillMaxWidth()
            ) {

                Text("Grafiği incele ›")
            }
        }
    }
}

@Composable
private fun GoldMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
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
