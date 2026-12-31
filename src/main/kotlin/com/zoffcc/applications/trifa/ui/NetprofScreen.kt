@file:Suppress("SpellCheckingInspection", "ConvertToStringTemplate", "RemoveSingleExpressionStringTemplate", "LocalVariableName")

package com.zoffcc.applications.trifa.ui

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppSwitch
import com.zoffcc.applications.trifa.design.AppTheme
import CustomVerticalScrollbar
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.TrifaToxService
import globalstore
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.time.Duration.Companion.milliseconds

// HINT: sizes that only this file uses
private val NETPROF_CHART_AXIS_WIDTH = 50.dp
private val NETPROF_CHART_HEIGHT = 250.dp
private val NETPROF_CHART_LABEL_ROW_HEIGHT = 20.dp
private val NETPROF_HEAT_BAR_HEIGHT = 14.dp
private val NETPROF_HEAT_BAR_LABEL_WIDTH = 70.dp
private val NETPROF_HEAT_BAR_VALUE_WIDTH = 90.dp
private val NETPROF_HEAT_LEGEND_BOX_HEIGHT = 10.dp
private val NETPROF_HEAT_LEGEND_BOX_WIDTH = 16.dp
private val NETPROF_LEGEND_LINE_HEIGHT = 4.dp
private val NETPROF_LEGEND_LINE_WIDTH = 12.dp
private val NETPROF_PACKET_BOX_CORNER_RADIUS = 6.dp
private val NETPROF_UPTIME_CARD_BOTTOM_PADDING = 9.dp
private val NETPROF_UPTIME_RATE_WIDTH = 75.dp

// HINT: one point is added per second, so 300 points are the last 5 minutes
private const val NETPROF_HISTORY_MAX_POINTS = 300
private const val BYTES_PER_KB = 1024.0
private const val CYCLES_PER_KILO = 1000.0
private const val MILLIS_PER_SECOND = 1000L
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3600L

/*
 * The network profiler screen: live numbers and charts about the packets Tox sends and receives.
 */

// --- Netprof Color Palette ---

// -----------------------------

@Composable
fun netprofAccent(lightVariant: Color, darkVariant: Color): Color =
    if (AppTheme.look.is_light) lightVariant else darkVariant

/**
 * The last points of the two charts, one point per second.
 */
class NetprofHistory
{
    val sent = mutableStateListOf<Float>()
    val received = mutableStateListOf<Float>()
    val iteration = mutableStateListOf<Float>()
    val sleep = mutableStateListOf<Float>()

    fun add_point(data: NetprofData)
    {
        sent.add(data.sentBytesPerSec / BYTES_PER_KB.toFloat())
        received.add(data.recvBytesPerSec / BYTES_PER_KB.toFloat())
        iteration.add(data.iterationIntervalMs.toFloat())
        sleep.add(TrifaToxService.current_trifa_sleep_ms.toFloat())
        if (sent.size > NETPROF_HISTORY_MAX_POINTS)
        {
            sent.removeAt(0)
            received.removeAt(0)
            iteration.removeAt(0)
            sleep.removeAt(0)
        }
    }

    fun clear()
    {
        sent.clear()
        received.clear()
        iteration.clear()
        sleep.clear()
    }
}

/**
 * The profiler data that stays alive when the user leaves the profiler
 * screen. It is only filled while i18n("ui.profiler.run_in_background") is switched on.
 */
object ProfilerState
{
    val history = NetprofHistory()
    val prevStats = NetprofPrevStats()
    var job: Job? = null

    // Persist the background state across UI navigations
    var backgroundEnabled by mutableStateOf(false)

    // Persist the latest data so it survives navigation when background mode is on
    var latestData by mutableStateOf<NetprofData?>(null)

    fun addPoint(data: NetprofData)
    {
        latestData = data
        history.add_point(data)
    }

    fun clearHistory()
    {
        history.clear()
        latestData = null
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < BYTES_PER_KB) return "$bytes B"
    val kb = bytes / BYTES_PER_KB
    if (kb < BYTES_PER_KB) return String.format("%.1f KB", kb)
    val mb = kb / BYTES_PER_KB
    if (mb < BYTES_PER_KB) return String.format("%.2f MB", mb)
    val gb = mb / BYTES_PER_KB
    return String.format("%.2f GB", gb)
}

fun formatRate(bytesPerSec: Long): String {
    if (bytesPerSec <= 0) return "0 B/s"
    if (bytesPerSec < BYTES_PER_KB) return "$bytesPerSec B/s"
    val kb = bytesPerSec / BYTES_PER_KB
    if (kb < BYTES_PER_KB) return String.format("%.1f KB/s", kb)
    val mb = kb / BYTES_PER_KB
    if (mb < BYTES_PER_KB) return String.format("%.2f MB/s", mb)
    val gb = mb / BYTES_PER_KB
    return String.format("%.2f GB/s", gb)
}

fun formatCycles(cps: Long): String {
    if (cps <= 0) return "0 c/s"
    if (cps < CYCLES_PER_KILO) return "$cps c/s"
    val k = cps / CYCLES_PER_KILO
    if (k < CYCLES_PER_KILO) return String.format("%.1f Kc/s", k)
    val m = k / CYCLES_PER_KILO
    if (m < CYCLES_PER_KILO) return String.format("%.1f Mc/s", m)
    val g = m / CYCLES_PER_KILO
    return String.format("%.2f Gc/s", g)
}

fun formatUptime(millis: Long): String {
    if (millis < 0) return "00:00:00"
    val totalSeconds = millis / MILLIS_PER_SECOND
    val hours = totalSeconds / SECONDS_PER_HOUR
    val minutes = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    return String.format("%02d:%02d:%02d", hours, minutes, seconds)
}

fun valueToHeatRatio(value: Long, maxVal: Double): Float {
    if (value <= 0) return 0f
    val logMax = log10(maxVal)
    val logVal = log10(value.toDouble().coerceAtLeast(1.0))
    val ratio = (logVal / logMax).coerceIn(0.0, 1.0).toFloat()
    return ratio.coerceAtLeast(0.05f)
}

fun rateToHeatRatio(bytesPerSec: Long): Float = valueToHeatRatio(bytesPerSec, 500.0 * 1024.0)

fun cpuToHeatRatio(cps: Long): Float {
    if (cps <= 10_000_000L) return 0f
    val logMax = 3.0
    val logVal = log10(cps.toDouble() / 10_000_000.0)
    val ratio = (logVal / logMax).coerceIn(0.0, 1.0).toFloat()
    return ratio.coerceAtLeast(0.05f)
}

fun lerpColor(c1: Color, c2: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = c1.red + (c2.red - c1.red) * f,
        green = c1.green + (c2.green - c1.green) * f,
        blue = c1.blue + (c2.blue - c1.blue) * f,
        alpha = c1.alpha + (c2.alpha - c1.alpha) * f
    )
}

fun getHeatColor(ratio: Float): Color {
    val r = ratio.coerceIn(0f, 1f)
    return when {
        r == 0f -> AppTheme.colors.netprof.heat_none
        r < 0.25f -> lerpColor(AppTheme.colors.netprof.heat_low_1, AppTheme.colors.netprof.heat_low_2, r / 0.25f)
        r < 0.5f -> lerpColor(AppTheme.colors.netprof.heat_low_2, AppTheme.colors.netprof.heat_medium, (r - 0.25f) / 0.25f)
        r < 0.75f -> lerpColor(AppTheme.colors.netprof.heat_medium, AppTheme.colors.netprof.heat_high, (r - 0.5f) / 0.25f)
        else -> lerpColor(AppTheme.colors.netprof.heat_high, AppTheme.colors.netprof.heat_max, (r - 0.75f) / 0.25f)
    }
}

@Composable
fun RowScope.SummaryCard(
    title: String,
    bytes: String,
    packets: String,
    rate: String,
    accent: Color,
    tcpBytes: String,
    udpBytes: String
) {
    val isLight = AppTheme.look.is_light
    val mainText = MaterialTheme.colorScheme.onSurface
    val secondaryText = mainText.copy(alpha = 0.85f)

    Column(
        modifier = Modifier
            .weight(1f)
            .clip(AppTheme.shapes.medium)
            .background(accent.copy(alpha = if (isLight) 0.10f else 0.20f))
            .padding(AppTheme.spacing.medium)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.small),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(text = title, color = accent, fontWeight = FontWeight.Bold, fontSize = AppTheme.text.caption)
            AppText(text = bytes, style = AppTheme.type.section_title, fontWeight = FontWeight.Bold, color = mainText)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                AppText(text = rate, color = accent, fontWeight = FontWeight.Bold, fontSize = AppTheme.text.body)
                AppText(text = "$packets pkts", color = secondaryText, fontWeight = FontWeight.SemiBold, fontSize = AppTheme.text.small)
            }
            Column(horizontalAlignment = Alignment.Start) {
                AppText(text = "TCP: $tcpBytes", color = secondaryText, fontWeight = FontWeight.SemiBold, fontSize = AppTheme.text.body)
                AppText(text = "UDP: $udpBytes", color = secondaryText, fontWeight = FontWeight.SemiBold, fontSize = AppTheme.text.body)
            }
        }
    }
}

@Composable
fun UptimeCard(
    title: String,
    uptime: String,
    avgSendRate: String,
    avgRecvRate: String,
    estimate24h: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isLight = AppTheme.look.is_light
    val mainText = MaterialTheme.colorScheme.onSurface
    val secondaryText = mainText.copy(alpha = 0.75f)

    Column(
        modifier = modifier
            .clip(AppTheme.shapes.medium)
            .background(accent.copy(alpha = if (isLight) 0.10f else 0.20f))
            .padding(AppTheme.spacing.medium, AppTheme.spacing.medium, AppTheme.spacing.extra_small_plus, NETPROF_UPTIME_CARD_BOTTOM_PADDING),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small_minus)
    ) {
        // Row 1: Tox uptime | 00:00:00
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = title,
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = AppTheme.text.caption
            )
            AppText(
                text = uptime,
                color = mainText,
                fontWeight = FontWeight.Bold,
                fontSize = AppTheme.text.body_large,
                fontFamily = FontFamily.Monospace // Prevents jitter on ticking clock
            )
        }

        // Row 2: average: | S: xx kb/s   R: yy kb/s
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = "average:",
                color = secondaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = AppTheme.text.small
            )

            // Split S and R into their own isolated layout blocks
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(
                    text = "S:",
                    color = secondaryText,
                    fontSize = AppTheme.text.small,
                    modifier = Modifier.padding(end = AppTheme.spacing.extra_small)
                )
                AppText(
                    text = avgSendRate,
                    color = mainText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = AppTheme.text.caption,
                    textAlign = TextAlign.End,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.width(NETPROF_UPTIME_RATE_WIDTH) // Fixed width prevents S from jumping
                )

                Spacer(modifier = Modifier.width(AppTheme.spacing.large))

                AppText(
                    text = "R:",
                    color = secondaryText,
                    fontSize = AppTheme.text.small,
                    modifier = Modifier.padding(end = AppTheme.spacing.extra_small)
                )
                AppText(
                    text = avgRecvRate,
                    color = mainText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = AppTheme.text.caption,
                    textAlign = TextAlign.End,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.width(NETPROF_UPTIME_RATE_WIDTH) // R expands left inside this box only
                )
            }
        }

        // Row 3: 24hrs: | x.xx GB
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = "24hrs:",
                color = secondaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = AppTheme.text.small
            )
            AppText(
                text = estimate24h,
                color = mainText,
                fontWeight = FontWeight.Bold,
                fontSize = AppTheme.text.body_small,
                textAlign = TextAlign.End,
                fontFamily = FontFamily.Monospace // Prevents jitter when bytes roll over
            )
        }
    }
}

@Composable
fun NetworkChart(
    sentHistory: List<Float>,
    recvHistory: List<Float>,
    modifier: Modifier = Modifier
) {
    val maxVal = (sentHistory.maxOrNull() ?: 0f)
        .coerceAtLeast(recvHistory.maxOrNull() ?: 0f)
        .coerceAtLeast(1f)

    // Highly contrasting colors specifically for the chart lines
    val sentColor = AppTheme.colors.netprof.chart_sent
    val recvColor = AppTheme.colors.netprof.chart_received

    val textColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
    val bgColor = if (AppTheme.look.is_light) AppTheme.colors.netprof.chart_background else AppTheme.colors.netprof.chart_background_on_dark

    Column(modifier = modifier.padding(top = AppTheme.spacing.small)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.small, start = AppTheme.spacing.extra_small, end = AppTheme.spacing.extra_small),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(i18n("ui.profiler.network_traffic"), fontWeight = FontWeight.Bold, fontSize = AppTheme.text.body, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.large)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(NETPROF_LEGEND_LINE_WIDTH).height(NETPROF_LEGEND_LINE_HEIGHT).background(sentColor).clip(AppTheme.shapes.tiny))
                    AppText(text = " Sent", fontSize = AppTheme.text.small, color = textColor)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(NETPROF_LEGEND_LINE_WIDTH).height(NETPROF_LEGEND_LINE_HEIGHT).background(recvColor).clip(AppTheme.shapes.tiny))
                    AppText(text = " Recv", fontSize = AppTheme.text.small, color = textColor)
                }
                AppText(text = String.format("Max: %.1f KB/s", maxVal), fontSize = AppTheme.text.small, color = textColor, fontWeight = FontWeight.SemiBold)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(NETPROF_CHART_HEIGHT) // Increased from 180.dp to match IterationChart fix
                .clip(AppTheme.shapes.medium)
                .background(bgColor)
        ) {
            // Y-Axis with unit label
            Column(
                modifier = Modifier.width(NETPROF_CHART_AXIS_WIDTH).fillMaxHeight().padding(end = AppTheme.spacing.tiny)
            ) {
                // 1. Top spacer to align with Canvas top padding
                Spacer(modifier = Modifier.fillMaxWidth().height(AppTheme.spacing.hairline))

                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = AppTheme.spacing.tiny, bottom = AppTheme.spacing.large_plus),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    val steps = 5
                    for (i in steps downTo 0) {
                        val value = maxVal * i / steps
                        AppText(
                            text = String.format("%.0f", value),
                            fontSize = AppTheme.text.tiny,
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        )
                    }
                }

                // 2. Unit label moved to the bottom with fixed 20.dp height to match X-axis labels
                AppText(
                    text = "KB/s",
                    fontSize = AppTheme.text.micro,
                    color = textColor.copy(alpha = 0.6f),
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().height(NETPROF_CHART_LABEL_ROW_HEIGHT).padding(top = AppTheme.spacing.extra_small, start = AppTheme.spacing.tiny, end = AppTheme.spacing.tiny)
                )
            }

            // Canvas and X-Axis
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // 3. Top spacer to align Canvas drawing area with Y-axis labels
                Spacer(modifier = Modifier.fillMaxWidth().height(AppTheme.spacing.large_minus))

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val width = size.width
                    val height = size.height
                    if (width <= 0f || height <= 0f) return@Canvas

                    val maxPoints = NETPROF_HISTORY_MAX_POINTS
                    val pointCount = sentHistory.size
                    val dx = width / (maxPoints - 1)
                    val startOffset = (maxPoints - pointCount) * dx

                    val xAxisLabelHeightPx = 20f * density
                    val drawHeight = height - xAxisLabelHeightPx
                    if (drawHeight <= 0f) return@Canvas
                    val scale = drawHeight / maxVal

                    // Draw grid lines within the drawable area only
                    val gridLines = 5
                    for (i in 0..gridLines) {
                        val y = drawHeight * i / gridLines
                        drawLine(
                            color = gridColor,
                            start = androidx.compose.ui.geometry.Offset(0f, y),
                            end = androidx.compose.ui.geometry.Offset(width, y),
                            strokeWidth = 1f
                        )
                    }

                    if (pointCount < 2) return@Canvas

                    fun drawDataLine(history: List<Float>, color: Color) {
                        val path = androidx.compose.ui.graphics.Path()
                        var started = false
                        for (i in history.indices) {
                            val x = startOffset + i * dx
                            val y = drawHeight - (history[i] * scale)
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                        )
                    }

                    drawDataLine(recvHistory, recvColor)
                    drawDataLine(sentHistory, sentColor)
                }

                // 4. Bottom spacer to separate Canvas from X-axis labels
                Spacer(modifier = Modifier.fillMaxWidth().height(AppTheme.spacing.small_plus))

                Row(
                    modifier = Modifier.fillMaxWidth().height(NETPROF_CHART_LABEL_ROW_HEIGHT).padding(top = AppTheme.spacing.extra_small, start = AppTheme.spacing.tiny, end = AppTheme.spacing.tiny),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val labels = listOf("5m", "4m", "3m", "2m", "1m", "Now")
                    labels.forEachIndexed { index, label ->
                        AppText(
                            text = label,
                            fontSize = AppTheme.text.tiny,
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            textAlign = when (index) {
                                0 -> TextAlign.Start
                                labels.lastIndex -> TextAlign.End
                                else -> TextAlign.Center
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IterationChart(
    iterHistory: List<Float>,
    sleepHistory: List<Float>,
    modifier: Modifier = Modifier
) {
    val maxIter = iterHistory.maxOrNull() ?: 0f
    val maxSleep = sleepHistory.maxOrNull() ?: 0f
    val maxVal = maxIter.coerceAtLeast(maxSleep).coerceAtLeast(1f)

    val iterColor = AppTheme.colors.netprof.chart_iteration
    val sleepColor = AppTheme.colors.netprof.chart_sleep
    val textColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
    val bgColor = if (AppTheme.look.is_light) AppTheme.colors.netprof.chart_background else AppTheme.colors.netprof.chart_background_on_dark

    Column(modifier = modifier.padding(top = AppTheme.spacing.small)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.small, start = AppTheme.spacing.extra_small, end = AppTheme.spacing.extra_small),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(i18n("ui.profiler.timing"), fontWeight = FontWeight.Bold, fontSize = AppTheme.text.body, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.large)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(NETPROF_LEGEND_LINE_WIDTH).height(NETPROF_LEGEND_LINE_HEIGHT).background(iterColor).clip(AppTheme.shapes.tiny))
                    AppText(text = " Interval", fontSize = AppTheme.text.small, color = textColor)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(NETPROF_LEGEND_LINE_WIDTH).height(NETPROF_LEGEND_LINE_HEIGHT).background(sleepColor).clip(AppTheme.shapes.tiny))
                    AppText(text = " Sleep", fontSize = AppTheme.text.small, color = textColor)
                }
                AppText(text = String.format("Max: %.0f ms", maxVal), fontSize = AppTheme.text.small, color = textColor, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(NETPROF_CHART_HEIGHT)
                .clip(AppTheme.shapes.medium)
                .background(bgColor)
        ) {
            Column(
                modifier = Modifier.width(NETPROF_CHART_AXIS_WIDTH).fillMaxHeight().padding(end = AppTheme.spacing.tiny)
            ) {
                Spacer(modifier = Modifier.fillMaxWidth().height(AppTheme.spacing.hairline))
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = AppTheme.spacing.tiny, bottom = AppTheme.spacing.large_plus),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    val steps = 5
                    for (i in steps downTo 0) {
                        val value = maxVal * i / steps
                        AppText(
                            text = String.format("%.0f", value),
                            fontSize = AppTheme.text.tiny,
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        )
                    }
                }
                AppText(
                    text = "ms",
                    fontSize = AppTheme.text.micro,
                    color = textColor.copy(alpha = 0.6f),
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().height(NETPROF_CHART_LABEL_ROW_HEIGHT).padding(top = AppTheme.spacing.extra_small, start = AppTheme.spacing.tiny, end = AppTheme.spacing.tiny)
                )
            }
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Spacer(modifier = Modifier.fillMaxWidth().height(AppTheme.spacing.large_minus))
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val width = size.width
                    val height = size.height
                    if (width <= 0f || height <= 0f) return@Canvas
                    val maxPoints = 300
                    val pointCount = iterHistory.size
                    val dx = width / (maxPoints - 1)
                    val startOffset = (maxPoints - pointCount) * dx

                    val xAxisLabelHeightPx = 20f * density
                    val drawHeight = height - xAxisLabelHeightPx
                    if (drawHeight <= 0f) return@Canvas
                    val scale = drawHeight / maxVal

                    val gridLines = 5
                    for (i in 0..gridLines) {
                        val y = drawHeight * i / gridLines
                        drawLine(
                            color = gridColor,
                            start = androidx.compose.ui.geometry.Offset(0f, y),
                            end = androidx.compose.ui.geometry.Offset(width, y),
                            strokeWidth = 1f
                        )
                    }
                    if (pointCount < 2) return@Canvas
                    fun drawDataLine(history: List<Float>, color: Color) {
                        val path = androidx.compose.ui.graphics.Path()
                        var started = false
                        for (i in history.indices) {
                            val x = startOffset + i * dx
                            val adjustedValue = history[i].coerceAtLeast(0f)
                            val y = drawHeight - (adjustedValue * scale)
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                        )
                    }
                    drawDataLine(sleepHistory, sleepColor)
                    drawDataLine(iterHistory, iterColor)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(NETPROF_CHART_LABEL_ROW_HEIGHT).padding(top = AppTheme.spacing.extra_small, start = AppTheme.spacing.tiny, end = AppTheme.spacing.tiny),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val labels = listOf("5m", "4m", "3m", "2m", "1m", "Now")
                    labels.forEachIndexed { index, label ->
                        AppText(
                            text = label,
                            fontSize = AppTheme.text.tiny,
                            color = textColor,
                            fontWeight = FontWeight.Bold, // <-- Added Bold
                            textAlign = when (index) {
                                0 -> TextAlign.Start
                                labels.lastIndex -> TextAlign.End
                                else -> TextAlign.Center
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.fillMaxWidth().height(AppTheme.spacing.small_plus))
            }
        }
    }
}

/*
 * NetprofScreen         runs the loop that reads the numbers once per second
 * NetprofScreenLayout   only draws what it gets
 */

private val NETPROF_SCREEN_PADDING = 16.dp
private val NETPROF_SCROLL_END_PADDING = 12.dp
private val NETPROF_SCROLL_BOTTOM_PADDING = 16.dp
private val NETPROF_PACKET_BOX_GAP = 4.dp
private val NETPROF_PACKET_BOX_WIDTH = 118.dp
private val NETPROF_PACKET_BOX_HEIGHT = 64.dp
private val NETPROF_SECTION_GAP = 16.dp
private const val NETPROF_READ_INTERVAL_MS = 1000

// HINT: GlobalScope is wanted here, this must go on when the user leaves the screen
@OptIn(DelicateCoroutinesApi::class)
@Composable
fun NetprofScreen(modifier: Modifier = Modifier.padding(NETPROF_SCREEN_PADDING))
{
    val global_store by globalstore.stateFlow.collectAsState()
    if (!global_store.toxRunning)
    {
        ExplainerToxNotRunning()
        return
    }

    var netprofData by remember { mutableStateOf<NetprofData?>(null) }

    // HINT: separate prevStats for foreground and background, to prevent stale delta calculations
    val localPrevStats = remember { NetprofPrevStats() }
    val startTs = global_store.toxStartedTimestamp

    // HINT: the chart history of the foreground mode is thrown away when
    //       the user leaves the screen, so the charts start empty again
    val local_history = remember { NetprofHistory() }

    suspend fun fetchLoop(isBackground: Boolean)
    {
        var activePrevStats = localPrevStats
        if (isBackground)
        {
            activePrevStats = ProfilerState.prevStats
        }

        while (currentCoroutineContext().isActive)
        {
            val currentTime = System.currentTimeMillis()
            val deltaTimeSec = (currentTime - activePrevStats.lastTimestamp) / MILLIS_PER_SECOND.toDouble()

            val data = withContext(Dispatchers.IO) {
                read_netprof_data(activePrevStats, deltaTimeSec, currentTime, startTs)
            }

            // HINT: only the background mode writes into the global state
            if (isBackground)
            {
                if (data != null)
                {
                    ProfilerState.addPoint(data)
                }
            }
            else
            {
                netprofData = data
                if (data != null)
                {
                    local_history.add_point(data)
                }
            }
            delay(NETPROF_READ_INTERVAL_MS.milliseconds)
        }
    }

    // HINT: stop the background job AND clear its history when the switch is turned off
    LaunchedEffect(ProfilerState.backgroundEnabled, global_store.toxRunning) {
        if (global_store.toxRunning && ProfilerState.backgroundEnabled)
        {
            if (ProfilerState.job == null || ProfilerState.job?.isActive != true)
            {
                ProfilerState.job = GlobalScope.launch {
                    fetchLoop(isBackground = true)
                }
            }
        }
        else
        {
            ProfilerState.job?.cancel()
            ProfilerState.job = null
            // Clear global history so charts don't show stale background data when switch is off
            ProfilerState.clearHistory()
        }
    }

    // Foreground loop: only runs when background is disabled
    if (!ProfilerState.backgroundEnabled)
    {
        LaunchedEffect(Unit) {
            fetchLoop(isBackground = false)
        }
    }

    // HINT: what is shown depends on the switch
    var display_data = netprofData
    var display_history = local_history
    if (ProfilerState.backgroundEnabled)
    {
        display_data = ProfilerState.latestData
        display_history = ProfilerState.history
    }

    NetprofScreenLayout(
        data = display_data,
        history = display_history,
        background_enabled = ProfilerState.backgroundEnabled,
        onBackgroundEnabledChange = { ProfilerState.backgroundEnabled = it },
        modifier = modifier
    )
}

/**
 * Draws the profiler screen. [data] is null until the first numbers are
 * there. It only uses its parameters.
 */
@Composable
fun NetprofScreenLayout(data: NetprofData?,
                        history: NetprofHistory,
                        background_enabled: Boolean,
                        onBackgroundEnabledChange: (Boolean) -> Unit,
                        modifier: Modifier = Modifier)
{
    Column(modifier = modifier.fillMaxSize()) {
        NetprofHeader(background_enabled, onBackgroundEnabledChange)

        if (data == null)
        {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Center) {
                AppText(i18n("ui.profiler.loading"), style = AppTheme.type.section_title)
            }
        }
        else
        {
            NetprofSummaryRow(data)

            NetprofHeatBars(data)

            NetprofHeatLegend()

            val scrollState = rememberScrollState()

            // HINT: the packet boxes and the charts scroll together
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(end = NETPROF_SCROLL_END_PADDING, bottom = NETPROF_SCROLL_BOTTOM_PADDING)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(NETPROF_PACKET_BOX_GAP),
                        verticalArrangement = Arrangement.spacedBy(NETPROF_PACKET_BOX_GAP)
                    ) {
                        val itemModifier = Modifier.width(NETPROF_PACKET_BOX_WIDTH).height(NETPROF_PACKET_BOX_HEIGHT)

                        MiddlewarePacketBox(data, itemModifier)

                        for (stat in data.packets)
                        {
                            PacketStatBox(stat, itemModifier)
                        }
                    }

                    Spacer(modifier = Modifier.height(NETPROF_SECTION_GAP))

                    NetworkChart(
                        sentHistory = history.sent,
                        recvHistory = history.received,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(NETPROF_SECTION_GAP))
                    IterationChart(
                        iterHistory = history.iteration,
                        sleepHistory = history.sleep,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                CustomVerticalScrollbar(
                    scrollState = scrollState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MiddlewarePacketBox(data: NetprofData, itemModifier: Modifier)
{
    val totalMidBytes = data.midSentBytes + data.midRecvBytes
    val tooltipTextMid = buildString {
        appendLine("Middleware Custom Packets (NGC)")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("Sent: ${formatBytes(data.midSentBytes)}")
        appendLine("Recv: ${formatBytes(data.midRecvBytes)}")
        appendLine("Rate: ${formatRate(data.midBytesPerSec)}")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("Total: ${formatBytes(totalMidBytes)}")
    }

    Tooltip(text = tooltipTextMid) {
        Column(
            modifier = itemModifier.clip(RoundedCornerShape(NETPROF_PACKET_BOX_CORNER_RADIUS)).background(AppTheme.colors.netprof.middleware_box).padding(AppTheme.spacing.small_minus),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.extra_small)) {
                AppText(text = "MIDDLEWARE", fontSize = AppTheme.text.tiny, fontWeight = FontWeight.Bold, color = AppTheme.colors.netprof.box_text_on_dark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                AppText(text = "NGC", fontSize = AppTheme.text.micro, fontWeight = FontWeight.Bold, color = AppTheme.colors.netprof.box_text_on_dark.copy(alpha = 0.7f))
            }
            Column {
                AppText(text = formatBytes(totalMidBytes), fontSize = AppTheme.text.small, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.netprof.box_text_on_dark)
                AppText(text = "S: ${formatBytes(data.midSentBytes)} | R: ${formatBytes(data.midRecvBytes)}", fontSize = AppTheme.text.micro, color = AppTheme.colors.netprof.box_text_on_dark.copy(alpha = 0.8f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PacketStatBox(stat: PacketStat, itemModifier: Modifier)
{
    val totalBytes = stat.sentBytes + stat.recvBytes
    val totalPkts = stat.sentCount + stat.recvCount
    val heatRatio = rateToHeatRatio(stat.bytesPerSec)
    val bgColor = getHeatColor(heatRatio)
    val textColor = if (heatRatio > 0.6f) AppTheme.colors.netprof.box_text_on_light else AppTheme.colors.netprof.box_text_on_dark

    val tooltipText = buildString {
        appendLine("Packet: ${stat.name}")
        appendLine("Transport: ${stat.transport}")
        appendLine("ID: 0x${stat.id.value.toString(16).uppercase().padStart(2, '0')}")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("Sent: ${stat.sentCount} pkts (${formatBytes(stat.sentBytes)})")
        appendLine("Recv: ${stat.recvCount} pkts (${formatBytes(stat.recvBytes)})")
        appendLine("Rate: ${formatRate(stat.bytesPerSec)}")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("Total: $totalPkts pkts (${formatBytes(totalBytes)})")
    }

    Tooltip(text = tooltipText) {
        Column(
            modifier = itemModifier.clip(RoundedCornerShape(NETPROF_PACKET_BOX_CORNER_RADIUS)).background(bgColor).padding(AppTheme.spacing.small_minus),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.extra_small)) {
                AppText(text = stat.name, fontSize = AppTheme.text.tiny, fontWeight = FontWeight.Bold, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                AppText(text = stat.transport, fontSize = AppTheme.text.micro, fontWeight = FontWeight.Bold, color = textColor.copy(alpha = 0.7f))
            }
            Column {
                AppText(text = formatBytes(totalBytes), fontSize = AppTheme.text.small, fontWeight = FontWeight.SemiBold, color = textColor)
                AppText(text = "${formatRate(stat.bytesPerSec)} | $totalPkts pkts", fontSize = AppTheme.text.micro, color = textColor.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun NetprofHeatLegend()
{
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        AppText("Packet Heat (log scale):", fontWeight = FontWeight.Bold, fontSize = AppTheme.text.small)
        Box(modifier = Modifier.width(NETPROF_HEAT_LEGEND_BOX_WIDTH).height(NETPROF_HEAT_LEGEND_BOX_HEIGHT).background(AppTheme.colors.netprof.heat_none, AppTheme.shapes.tiny))
        AppText("0 B/s", fontSize = AppTheme.text.tiny)
        Box(modifier = Modifier.width(NETPROF_HEAT_LEGEND_BOX_WIDTH).height(NETPROF_HEAT_LEGEND_BOX_HEIGHT).background(AppTheme.colors.netprof.heat_low_1, AppTheme.shapes.tiny))
        AppText("~100 B/s", fontSize = AppTheme.text.tiny)
        Box(modifier = Modifier.width(NETPROF_HEAT_LEGEND_BOX_WIDTH).height(NETPROF_HEAT_LEGEND_BOX_HEIGHT).background(AppTheme.colors.netprof.heat_medium, AppTheme.shapes.tiny))
        AppText("~1 KB/s", fontSize = AppTheme.text.tiny)
        Box(modifier = Modifier.width(NETPROF_HEAT_LEGEND_BOX_WIDTH).height(NETPROF_HEAT_LEGEND_BOX_HEIGHT).background(AppTheme.colors.netprof.heat_high, AppTheme.shapes.tiny))
        AppText("~50 KB/s", fontSize = AppTheme.text.tiny)
        Box(modifier = Modifier.width(NETPROF_HEAT_LEGEND_BOX_WIDTH).height(NETPROF_HEAT_LEGEND_BOX_HEIGHT).background(AppTheme.colors.netprof.heat_max, AppTheme.shapes.tiny))
        AppText("≥500 KB/s", fontSize = AppTheme.text.tiny)
    }
}

// HINT: a heat bar is full at these rates
private const val HEAT_BAR_FULL_BYTES_PER_SEC = 500.0 * 1024.0
private const val HEAT_BAR_FULL_CPU_CYCLES_PER_SEC = 3_000_000_000.0
// HINT: a bar with any activity is at least this wide, so that it can be seen
private const val HEAT_BAR_MIN_WIDTH_RATIO = 0.02

/**
 * How much of the bar is filled (0.0 to 1.0) for [value], when [full_value] fills the whole bar.
 */
private fun heat_bar_width_ratio(value: Long, full_value: Double): Float
{
    if (value <= 0)
    {
        return 0f
    }
    return (value / full_value).coerceIn(HEAT_BAR_MIN_WIDTH_RATIO, 1.0).toFloat()
}

@Composable
private fun NetprofHeatBars(data: NetprofData)
{
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.medium), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small_minus)) {
        HeatBar(
            label = "Sent Heat",
            width_ratio = heat_bar_width_ratio(data.sentBytesPerSec, HEAT_BAR_FULL_BYTES_PER_SEC),
            color = getHeatColor(rateToHeatRatio(data.sentBytesPerSec)),
            value_text = formatRate(data.sentBytesPerSec)
        )
        HeatBar(
            label = "Recv Heat",
            width_ratio = heat_bar_width_ratio(data.recvBytesPerSec, HEAT_BAR_FULL_BYTES_PER_SEC),
            color = getHeatColor(rateToHeatRatio(data.recvBytesPerSec)),
            value_text = formatRate(data.recvBytesPerSec)
        )
        HeatBar(
            label = "CPU Heat",
            width_ratio = heat_bar_width_ratio(data.cpuCyclesPerSec, HEAT_BAR_FULL_CPU_CYCLES_PER_SEC),
            color = getHeatColor(cpuToHeatRatio(data.cpuCyclesPerSec)),
            value_text = formatCycles(data.cpuCyclesPerSec)
        )
    }
}

/**
 * One line of the heat bars: the label, a bar that is filled [width_ratio] (0.0 to 1.0), the value as text.
 */
@Composable
private fun HeatBar(label: String, width_ratio: Float, color: Color, value_text: String)
{
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)) {
        AppText(label, fontSize = AppTheme.text.small, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(NETPROF_HEAT_BAR_LABEL_WIDTH))
        Box(
            modifier = Modifier.weight(1f).height(NETPROF_HEAT_BAR_HEIGHT).clip(AppTheme.shapes.small).background(AppTheme.colors.netprof.heat_none)
        ) {
            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(width_ratio).background(color))
        }
        AppText(value_text, fontSize = AppTheme.text.small, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(NETPROF_HEAT_BAR_VALUE_WIDTH), textAlign = TextAlign.End)
    }
}

@Composable
private fun NetprofSummaryRow(data: NetprofData)
{
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
        verticalAlignment = Alignment.Top // Align to top since card heights vary now
    ) {
        SummaryCard(
            i18n("ui.profiler.total_sent"),
            formatBytes(data.totalSentBytes),
            data.totalSentCount.toString(),
            formatRate(data.sentBytesPerSec),
            netprofAccent(AppTheme.colors.netprof.sent_accent, AppTheme.colors.netprof.sent_accent_on_dark),
            formatBytes(data.tcpSentBytes),
            formatBytes(data.udpSentBytes)
        )
        SummaryCard(
            i18n("ui.profiler.total_received"),
            formatBytes(data.totalRecvBytes),
            data.totalRecvCount.toString(),
            formatRate(data.recvBytesPerSec),
            netprofAccent(AppTheme.colors.netprof.received_accent, AppTheme.colors.netprof.received_accent_on_dark),
            formatBytes(data.tcpRecvBytes),
            formatBytes(data.udpRecvBytes)
        )

        // --- NEW: Calculate averages and 24h estimate ---
        val uptimeSec = data.uptimeMillis / 1000.0
        val avgSentBps = if (uptimeSec > 0) (data.totalSentBytes / uptimeSec).toLong() else 0L
        val avgRecvBps = if (uptimeSec > 0) (data.totalRecvBytes / uptimeSec).toLong() else 0L
        val totalNetBytes = data.totalSentBytes + data.totalRecvBytes
        // Multiply by 86400000 (ms in 24 hours) to get the 24h estimate
        val estimate24hBytes = if (data.uptimeMillis > 0) ((totalNetBytes.toDouble() / data.uptimeMillis) * 86400000.0).toLong() else 0L

        UptimeCard(
            title = i18n("ui.profiler.uptime"),
            uptime = formatUptime(data.uptimeMillis),
            avgSendRate = formatRate(avgSentBps),
            avgRecvRate = formatRate(avgRecvBps),
            estimate24h = formatBytes(estimate24hBytes),
            accent = netprofAccent(AppTheme.colors.netprof.uptime_accent, AppTheme.colors.netprof.uptime_accent_on_dark),
            modifier = Modifier.weight(1f) // Makes it exactly 1/3 of the row width
        )
    }
}

@Composable
private fun NetprofHeader(background_enabled: Boolean, onBackgroundEnabledChange: (Boolean) -> Unit)
{
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.large),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(
            text = i18n("ui.profiler.title"),
            style = AppTheme.type.page_title,
            fontWeight = FontWeight.Bold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(i18n("ui.profiler.run_in_background"), fontSize = AppTheme.text.body)
            Spacer(modifier = Modifier.width(AppTheme.spacing.small))
            AppSwitch(checked = background_enabled, onCheckedChange = onBackgroundEnabledChange)
        }
    }
}
