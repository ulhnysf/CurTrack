package com.example.curtrack.ui.contingency

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.curtrack.ui.history.HistoryDataState
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val locale = Locale.forLanguageTag("tr-TR")

private fun formatDailyPrice(value: Double?): String {

    if (value == null || !value.isFinite()) {
        return "Veri yok"
    }

    return NumberFormat
        .getNumberInstance(locale)
        .apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 6
        }
        .format(value)
}

private fun formatDailyDate(seconds: Long): String {

    return DateTimeFormatter
        .ofPattern("dd.MM.yyyy", locale)
        .withZone(ZoneOffset.UTC)
        .format(Instant.ofEpochSecond(seconds))
}

private fun signedPrice(value: Double): String {

    val prefix = if (value > 0.0) "+" else ""

    return prefix + formatDailyPrice(value)
}

internal fun formatChangePercent(value: Double): String {

    if (!value.isFinite()) return "—"

    val magnitude = kotlin.math.abs(value)

    val sign = when {
        value > 0.0 -> "+"
        value < 0.0 -> "-"
        else -> ""
    }

    val formatted = if (
        magnitude > 0.0 && magnitude < 0.000001
    ) {

        String.format(locale, "%.3g", magnitude)

    } else {

        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = if (
                magnitude > 0.0 && magnitude < 0.01
            ) {
                6
            } else {
                2
            }
        }.format(magnitude)
    }

    return "$sign%$formatted"
}

@Composable
internal fun DailyStatisticsPanel(
    data: HistoryDataState?,
    priceSuffix: String = "₺",
    isGold: Boolean = false
) {

    val statistics = data?.dailyStatistics

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        if (data?.isLoading == true) {

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (statistics == null) {

            Text(
                text = when {
                    data == null || data.isLoading ->
                        "Günlük fiyat verileri yükleniyor..."

                    else ->
                        "Günlük fiyat verileri alınamadı."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

        } else {

            val bar = statistics.latestBar

            Text(
                text = "Günlük kayıt: " +
                    formatDailyDate(bar.openTime) +
                    " (UTC)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {

                DailyMetric(
                    label = if (isGold) "Günün en yüksek fiyatı" else "Günün en yüksek kuru",
                    value = formatDailyPrice(bar.high) + " $priceSuffix",
                    modifier = Modifier.weight(1f)
                )

                DailyMetric(
                    label = if (isGold) "Günün en düşük fiyatı" else "Günün en düşük kuru",
                    value = formatDailyPrice(bar.low) + " $priceSuffix",
                    modifier = Modifier.weight(1f)
                )
            }

            val change = statistics.change

            val changeColor = when {
                change == null ->
                    MaterialTheme.colorScheme.onSurfaceVariant

                change.absolute > 0.0 ->
                    MaterialTheme.colorScheme.primary

                change.absolute < 0.0 ->
                    MaterialTheme.colorScheme.error

                else ->
                    MaterialTheme.colorScheme.onSurface
            }

            val changeText = change?.let {

                val percentage = it.percent?.let { value ->
                    " (${formatChangePercent(value)})"
                }.orEmpty()

                "${signedPrice(it.absolute)} $priceSuffix$percentage"

            } ?: "Veri yok"

            DailyMetric(
                label = "Günlük değişim",
                value = changeText,
                valueColor = changeColor
            )

            statistics.referenceTime?.let {

                Text(
                    text = "Referans kapanış: " +
                        formatDailyDate(it) +
                        " (UTC)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (data.isFromCache) {

                Text(
                    text = "Son kayıtlı günlük veriler gösteriliyor.",
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (!data.isPersisted) {

                Text(
                    text = "Günlük veri cihazda saklanamadı.",
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun DailyMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {

        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
