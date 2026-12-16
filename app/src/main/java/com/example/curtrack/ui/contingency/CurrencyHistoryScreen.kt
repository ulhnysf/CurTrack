package com.example.curtrack.ui.contingency

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.curtrack.domain.HistoryPeriod
import com.example.curtrack.domain.HistorySeries
import com.example.curtrack.model.CurrencyQuote
import com.example.curtrack.model.GoldInstrument
import com.example.curtrack.model.HistoricalBar
import com.example.curtrack.ui.history.ChartUiState
import com.example.curtrack.ui.history.HistoryDataState
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val chartLocale =
    Locale.forLanguageTag("tr-TR")

private fun chartPrice(value: Double?): String {

    if (value == null || !value.isFinite()) {
        return "—"
    }

    if (
        abs(value) >= 1e12 ||
        (value != 0.0 && abs(value) < 1e-6)
    ) {
        return String.format(chartLocale, "%.6g", value)
    }

    return NumberFormat
        .getNumberInstance(chartLocale)
        .apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 6
        }
        .format(value)
}

private fun chartDate(
    seconds: Long,
    pattern: String = "dd.MM.yyyy HH:mm",
    zone: ZoneId = ZoneId.systemDefault()
): String {

    return DateTimeFormatter
        .ofPattern(pattern, chartLocale)
        .withZone(zone)
        .format(Instant.ofEpochSecond(seconds))
}

private fun chartBarDate(
    seconds: Long,
    interval: String,
    short: Boolean = false
): String {

    return if (interval == "1d") {

        chartDate(
            seconds = seconds,
            pattern = "dd.MM.yyyy",
            zone = ZoneOffset.UTC
        )

    } else {

        chartDate(
            seconds = seconds,
            pattern = if (short) {
                "dd.MM HH:mm"
            } else {
                "dd.MM.yyyy HH:mm"
            }
        )
    }
}

private fun chartZoneLabel(interval: String): String {

    return if (interval == "1d") {
        " (UTC)"
    } else {
        " (yerel saat)"
    }
}

private fun signedChartPrice(value: Double): String {

    return (
        if (value > 0.0) "+" else ""
    ) + chartPrice(value)
}

@Composable
internal fun CurrencyHistoryScreen(
    currency: String,
    title: String,
    quote: CurrencyQuote?,
    chart: ChartUiState?,
    daily: HistoryDataState?,
    onBack: () -> Unit,
    onPeriod: (HistoryPeriod) -> Unit,
    onRetry: () -> Unit,
    gold: GoldInstrument? = null
) {

    val priceSuffix = gold?.priceSuffix ?: "₺"

    var showArea by rememberSaveable(currency) {
        mutableStateOf(true)
    }

    val period =
        chart?.period ?: HistoryPeriod.ONE_DAY

    val history = chart?.history

    val series = chart?.series

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement =
            Arrangement.spacedBy(14.dp)
    ) {

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor =
                    MaterialTheme.colorScheme.surface
            )
        ) {

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement =
                    Arrangement.spacedBy(5.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            text = gold?.title ?: "$currency / TRY",
                            style =
                                MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        if (gold == null) {

                            Text(
                                text = title,
                                style =
                                    MaterialTheme.typography.bodyMedium,
                                color =
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    TextButton(onClick = onBack) {
                        Text(if (gold != null) "‹ Altın" else "‹ Kurlar")
                    }
                }

                Text(
                    text = if (gold != null) {
                        "Gösterge fiyatı (${gold.quoteCurrency} / ${gold.unit})"
                    } else {
                        "Gösterge kuru"
                    },
                    style =
                        MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = quote?.let {
                        "${chartPrice(it.mid)} $priceSuffix"
                    } ?: "—",
                    style =
                        MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                quote?.let {

                    Text(
                        text = chartDate(
                            it.lastUpdated,
                            "dd.MM.yyyy HH:mm:ss"
                        ) + " (yerel saat)",
                        style =
                            MaterialTheme.typography.bodyMedium,
                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val market = when (it.marketState) {
                        "open" -> "Piyasa açık"
                        "closed" -> "Piyasa kapalı"
                        else -> "Piyasa durumu bilinmiyor"
                    }

                    Text(
                        text = if (it.isStale) {
                            "Son bildirilen durum: $market · " +
                                if (gold != null) {
                                    "Son geçerli fiyat"
                                } else {
                                    "Son geçerli kur"
                                }
                        } else {
                            market
                        },
                        style =
                            MaterialTheme.typography.bodyMedium,
                        color = if (
                            it.marketState == "open" &&
                            !it.isStale
                        ) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        }
                    )
                }
            }
        }


        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor =
                    MaterialTheme.colorScheme.surface
            )
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = "Fiyat grafiği",
                    style =
                        MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    HistoryPeriod.entries.forEach { item ->

                        FilterChip(
                            selected = period == item,
                            onClick = {
                                onPeriod(item)
                            },
                            enabled = chart != null,
                            label = {
                                Text(item.label)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    FilterChip(
                        selected = !showArea,
                        onClick = { showArea = false },
                        label = { Text("Çizgi") }
                    )

                    FilterChip(
                        selected = showArea,
                        onClick = { showArea = true },
                        label = { Text("Alan") }
                    )
                }

                if (
                    history == null ||
                    history.isLoading
                ) {

                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (
                    series != null &&
                    series.bars.isNotEmpty()
                ) {

                    val change = series.change

                    val changeColor = when {
                        change == null ->
                            MaterialTheme.colorScheme.onSurface

                        change.absolute > 0.0 ->
                            MaterialTheme.colorScheme.primary

                        change.absolute < 0.0 ->
                            MaterialTheme.colorScheme.error

                        else ->
                            MaterialTheme.colorScheme.onSurface
                    }

                    Text(
                        text = "Dönem değişimi",
                        style =
                            MaterialTheme.typography.labelMedium
                    )

                    Text(
                        text = change?.let {

                            val percentage = it.percent?.let { p ->
                                " (${formatChangePercent(p)})"
                            }.orEmpty()

                            "${signedChartPrice(it.absolute)} $priceSuffix" +
                                percentage

                        } ?: "Veri yok",
                        color = changeColor,
                        style =
                            MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )



                    if (series.usesLastAvailableWindow) {

                        val windowLabel = when (period) {
                            HistoryPeriod.ONE_DAY -> "24 saatlik"
                            HistoryPeriod.FIVE_DAYS -> "5 günlük"
                            HistoryPeriod.ONE_MONTH -> "30 günlük"
                        }

                        Text(
                            text = "Son kullanılabilir $windowLabel " +
                                "kayıt aralığı gösteriliyor.",
                            color =
                                MaterialTheme.colorScheme.tertiary,
                            style =
                                MaterialTheme.typography.bodyMedium
                        )
                    }

                    InteractiveHistoryChart(
                        series = series,
                        showArea = showArea,
                        priceSuffix = priceSuffix
                    )

                    Text(
                        text = "Kayıt aralığı: " +
                            chartBarDate(
                                series.bars.first().openTime,
                                period.interval
                            ) +
                            " – " +
                            chartBarDate(
                                series.bars.last().openTime,
                                period.interval
                            ) +
                            chartZoneLabel(period.interval),
                        style =
                            MaterialTheme.typography.bodyMedium
                    )

                    Text(
                        text = if (period.interval == "1h") {
                            "Saatlik fiyat kayıtları (yerel saat)"
                        } else {
                            "Günlük fiyat kayıtları (UTC)"
                        },
                        style =
                            MaterialTheme.typography.bodyMedium
                    )

                } else if (
                    history != null &&
                    !history.isLoading
                ) {

                    Text(
                        text = if (history.snapshot == null) {
                            "Geçmiş fiyat verisi alınamadı."
                        } else {
                            "Seçilen dönemde kayıt bulunmuyor."
                        },
                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(onClick = onRetry) {
                        Text("Tekrar dene")
                    }
                }

                history?.let { data ->

                    if (data.isFromCache) {

                        Text(
                            text = if (data.errorMessage != null) {
                                "Geçmiş veriler güncellenemedi. " +
                                    "Son geçerli veriler gösteriliyor."
                            } else {
                                "Son kayıtlı geçmiş veriler gösteriliyor."
                            },
                            color =
                                MaterialTheme.colorScheme.tertiary,
                            style =
                                MaterialTheme.typography.bodyMedium
                        )
                    }

                    data.errorMessage?.takeUnless { data.isFromCache }?.let {

                        Text(
                            text = it,
                            color =
                                MaterialTheme.colorScheme.error,
                            style =
                                MaterialTheme.typography.bodyMedium
                        )
                    }

                    data.snapshot?.let { snapshot ->

                        Text(
                            text = "Verinin alınma zamanı: " +
                                chartDate(snapshot.fetchedAt) +
                                " (yerel saat)",
                            style =
                                MaterialTheme.typography.bodyMedium
                        )

                        if (!data.isPersisted) {

                            Text(
                                text =
                                    "Geçmiş veri cihazda " +
                                    "saklanamadı.",
                                color =
                                    MaterialTheme.colorScheme.tertiary,
                                style =
                                    MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor =
                    MaterialTheme.colorScheme.surface
            )
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = "Günlük fiyat istatistikleri",
                    style =
                        MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                DailyStatisticsPanel(
                    data = daily,
                    priceSuffix = priceSuffix,
                    isGold = gold != null
                )
            }
        }

        Text(
            text = if (gold != null) {
                "Veri kaynağı: biquote / ${gold.providerName}"
            } else {
                "Veri kaynağı: biquote"
            },
            style =
                MaterialTheme.typography.bodyMedium
        )

        Text(
            text =
                "Fiyatlar gösterge niteliğindedir. " +
                "Saatlik kayıtlar yerel saatle, " +
                "günlük kayıtlar UTC tarihiyle gösterilir.",
            style =
                MaterialTheme.typography.bodyMedium,
            color =
                MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun timeFraction(
    bars: List<HistoricalBar>,
    time: Long
): Float {

    val first = bars.first().openTime
    val last = bars.last().openTime

    if (first == last) {
        return 0.5f
    }

    return (
        (time - first).toDouble() /
            (last - first).toDouble()
    ).toFloat().coerceIn(0f, 1f)
}

private fun nearestBarIndex(
    bars: List<HistoricalBar>,
    x: Float,
    width: Float,
    inset: Float
): Int {

    val fraction = (
        (x - inset) /
            (width - 2f * inset).coerceAtLeast(1f)
    ).coerceIn(0f, 1f)

    return bars.indices.minByOrNull { index ->

        abs(
            timeFraction(
                bars,
                bars[index].openTime
            ) - fraction
        )

    } ?: 0
}

@Composable
private fun InteractiveHistoryChart(
    series: HistorySeries,
    showArea: Boolean,
    priceSuffix: String
) {

    val bars = series.bars

    if (bars.isEmpty()) return

    var selectedIndex by remember(
        bars,
        series.period
    ) {
        mutableIntStateOf(bars.lastIndex)
    }

    val selected = bars[selectedIndex]

    val minimum = bars.minOf { it.close }
    val maximum = bars.maxOf { it.close }

    val midpoint = minimum +
        (maximum - minimum) / 2.0

    val range = maximum - minimum

    val lineColor =
        MaterialTheme.colorScheme.primary

    val gridColor =
        MaterialTheme.colorScheme.outlineVariant

    val selectionColor =
        MaterialTheme.colorScheme.onSurfaceVariant

    val stepSeconds = if (
        series.period.interval == "1h"
    ) {
        3600L
    } else {
        86_400L
    }

    val segments = remember(bars, stepSeconds) {

        val result =
            mutableListOf<MutableList<HistoricalBar>>()

        bars.forEachIndexed { index, bar ->

            if (
                index == 0 ||
                bar.openTime -
                    bars[index - 1].openTime >
                    stepSeconds + stepSeconds / 2
            ) {

                result.add(mutableListOf())
            }

            result.last().add(bar)
        }

        result
    }

    Column(
        verticalArrangement =
            Arrangement.spacedBy(10.dp)
    ) {

        Surface(
            shape = RoundedCornerShape(12.dp),
            color =
                MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement =
                    Arrangement.spacedBy(4.dp)
            ) {

                Text(
                    text = chartBarDate(
                        selected.openTime,
                        series.period.interval
                    ) + chartZoneLabel(series.period.interval),
                    style =
                        MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "${chartPrice(selected.close)} $priceSuffix",
                    style =
                        MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                if (selected.isOpen == false) {

                    Text(
                        text = "Kapanış fiyatı",
                        style =
                            MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(208.dp)
                    .semantics {
                        contentDescription =
                            "Geçmiş fiyat grafiği. " +
                            "Seçili fiyat " +
                            chartPrice(selected.close) +
                            " " + priceSuffix
                    }
                    .pointerInput(bars, series.period) {

                        detectTapGestures { offset ->

                            selectedIndex =
                                nearestBarIndex(
                                    bars = bars,
                                    x = offset.x,
                                    width = size.width.toFloat(),
                                    inset = 8.dp.toPx()
                                )
                        }
                    }
                    .pointerInput(bars, series.period) {

                        detectHorizontalDragGestures {
                            change, _ ->

                            selectedIndex =
                                nearestBarIndex(
                                    bars = bars,
                                    x = change.position.x,
                                    width = size.width.toFloat(),
                                    inset = 8.dp.toPx()
                                )

                            change.consume()
                        }
                    }
            ) {

                val inset = 8.dp.toPx()

                val plotWidth =
                    (size.width - 2f * inset)
                        .coerceAtLeast(1f)

                val plotHeight =
                    (size.height - 2f * inset)
                        .coerceAtLeast(1f)

                val bottom = inset + plotHeight

                fun point(bar: HistoricalBar): Offset {

                    val x = inset + plotWidth *
                        timeFraction(bars, bar.openTime)

                    val fraction = if (range > 0.0) {
                        (
                            (bar.close - minimum) / range
                        ).toFloat().coerceIn(0f, 1f)
                    } else {
                        0.5f
                    }

                    val y =
                        inset + plotHeight * (1f - fraction)

                    return Offset(x, y)
                }

                for (index in 0..4) {

                    val y =
                        inset + plotHeight * index / 4f

                    drawLine(
                        color = gridColor,
                        start = Offset(inset, y),
                        end = Offset(
                            inset + plotWidth,
                            y
                        ),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                segments.forEach { segment ->

                    val points = segment.map {
                        point(it)
                    }

                    if (points.size == 1) {

                        drawCircle(
                            color = lineColor,
                            radius = 2.5.dp.toPx(),
                            center = points.first()
                        )

                    } else {

                        val line = Path().apply {

                            moveTo(
                                points.first().x,
                                points.first().y
                            )

                            points.drop(1).forEach {

                                lineTo(it.x, it.y)
                            }
                        }

                        if (showArea) {

                            val area = Path().apply {

                                moveTo(
                                    points.first().x,
                                    bottom
                                )

                                points.forEach {

                                    lineTo(it.x, it.y)
                                }

                                lineTo(
                                    points.last().x,
                                    bottom
                                )

                                close()
                            }

                            drawPath(
                                path = area,
                                color = lineColor.copy(
                                    alpha = 0.14f
                                )
                            )
                        }

                        drawPath(
                            path = line,
                            color = lineColor,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                val selectedPoint = point(selected)

                drawLine(
                    color = selectionColor.copy(
                        alpha = 0.65f
                    ),
                    start = Offset(
                        selectedPoint.x,
                        inset
                    ),
                    end = Offset(
                        selectedPoint.x,
                        bottom
                    ),
                    strokeWidth = 1.dp.toPx()
                )

                drawCircle(
                    color = lineColor,
                    radius = 5.dp.toPx(),
                    center = selectedPoint
                )
            }

            Column(
                modifier = Modifier.height(208.dp),
                verticalArrangement =
                    Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {

                listOf(
                    maximum,
                    midpoint,
                    minimum
                ).forEach { value ->

                    Text(
                        text = chartPrice(value),
                        style =
                            MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement =
                Arrangement.SpaceBetween
        ) {

            Text(
                text = chartBarDate(
                    bars.first().openTime,
                    series.period.interval,
                    short = true
                ),
                modifier = Modifier.weight(1f),
                style =
                    MaterialTheme.typography.bodyMedium
            )

            Text(
                text = chartBarDate(
                    bars.last().openTime,
                    series.period.interval,
                    short = true
                ),
                modifier = Modifier.weight(1f),
                textAlign =
                    androidx.compose.ui.text.style.TextAlign.End,
                style =
                    MaterialTheme.typography.bodyMedium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement =
                Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            TextButton(
                enabled = selectedIndex > 0,
                onClick = { selectedIndex-- }
            ) {

                Text("‹ Önceki")
            }

            Text(
                text = "${selectedIndex + 1}/${bars.size}",
                style =
                    MaterialTheme.typography.labelMedium
            )

            TextButton(
                enabled = selectedIndex < bars.lastIndex,
                onClick = { selectedIndex++ }
            ) {

                Text("Sonraki ›")
            }
        }

        Text(
            text = if (bars.size == 1) {
                "Bu dönem için yalnızca bir kayıt bulunuyor."
            } else {
                "Fiyatı incelemek için grafiğe dokun " +
                    "veya parmağını yatay hareket ettir."
            },
            style =
                MaterialTheme.typography.bodyMedium,
            color =
                MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
