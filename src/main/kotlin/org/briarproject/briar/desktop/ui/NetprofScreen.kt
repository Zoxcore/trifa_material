@file:Suppress("SpellCheckingInspection", "ConvertToStringTemplate", "RemoveSingleExpressionStringTemplate", "LocalVariableName")

package org.briarproject.briar.desktop.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Switch
import androidx.compose.material.Text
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_get_estimated_cpu_cycles
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_mid_get_network_stats
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_netprof_get_packet_id_bytes
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_netprof_get_packet_id_count
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_netprof_get_packet_total_bytes
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_netprof_get_packet_total_count
import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.TrifaToxService
import com.zoffcc.applications.trifa.TrifaToxService.Companion.current_tox_sleep_ms
import globalstore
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

/*
 * The network profiler screen: live numbers and charts about the packets Tox sends and receives.
 */

// --- Netprof Color Palette ---
private val NetprofSentAccentLight = Color(0xFF0D47A1)
private val NetprofSentAccentDark = Color(0xFF82B1FF)
private val NetprofRecvAccentLight = Color(0xFF1B5E20)
private val NetprofRecvAccentDark = Color(0xFF69F0AE)
private val NetprofUptimeAccentLight = Color(0xFF00695C)
private val NetprofUptimeAccentDark = Color(0xFF64FFDA)

private val NetprofColorMiddleware = Color(0xFF9C27B0)

private val NetprofColorHeatNone = Color(0xFF2C2C2E)
private val NetprofColorHeatLow1 = Color(0xFF1A237E)
private val NetprofColorHeatLow2 = Color(0xFF0288D1)
private val NetprofColorHeatMed = Color(0xFF4CAF50)
private val NetprofColorHeatHigh = Color(0xFFFFEB3B)
private val NetprofColorHeatMax = Color(0xFFF44336)
private val NetprofColorTextDark = Color.Black
private val NetprofColorTextLight = Color.White
// -----------------------------

@Composable
fun netprofAccent(lightVariant: Color, darkVariant: Color): Color =
    if (MaterialTheme.colors.isLight) lightVariant else darkVariant

data class PacketStat(
    val id: ToxVars.TOX_NETPROF_PACKET_ID,
    val name: String,
    val transport: String,
    val sentCount: Long,
    val recvCount: Long,
    val sentBytes: Long,
    val recvBytes: Long,
    val bytesPerSec: Long
)

data class NetprofData(
    val totalSentCount: Long,
    val totalRecvCount: Long,
    val totalSentBytes: Long,
    val totalRecvBytes: Long,
    val tcpSentBytes: Long,
    val udpSentBytes: Long,
    val tcpRecvBytes: Long,
    val udpRecvBytes: Long,
    val sentBytesPerSec: Long,
    val recvBytesPerSec: Long,
    val midSentBytes: Long,
    val midRecvBytes: Long,
    val midBytesPerSec: Long,
    val packets: List<PacketStat>,
    val uptimeMillis: Long,
    val cpuCycles: Long,
    val cpuCyclesPerSec: Long,
    val iterationIntervalMs: Long
)

class NetprofPrevStats {
    var initialized = false
    var lastTimestamp: Long = System.currentTimeMillis()
    var sentBytes: Long = 0L
    var recvBytes: Long = 0L
    var midBytes: Long = 0L
    var cpuCycles: Long = 0L
    val packetBytes = mutableMapOf<String, Long>()
}

object ProfilerState {
    val sentHistory = mutableStateListOf<Float>()
    val recvHistory = mutableStateListOf<Float>()
    val iterHistory = mutableStateListOf<Float>()
    val sleepHistory = mutableStateListOf<Float>()
    val prevStats = NetprofPrevStats()
    var job: Job? = null

    // Persist the background state across UI navigations
    var backgroundEnabled by mutableStateOf(false)

    // FIXED: Persist the latest data so it survives navigation when background mode is on
    var latestData by mutableStateOf<NetprofData?>(null)

    fun addPoint(data: NetprofData) {
        latestData = data
        val sentKBs = data.sentBytesPerSec / 1024f
        val recvKBs = data.recvBytesPerSec / 1024f
        sentHistory.add(sentKBs)
        recvHistory.add(recvKBs)
        iterHistory.add(data.iterationIntervalMs.toFloat())
        sleepHistory.add(TrifaToxService.current_trifa_sleep_ms.toFloat())
        if (sentHistory.size > 300) {
            sentHistory.removeAt(0)
            recvHistory.removeAt(0)
            iterHistory.removeAt(0)
            sleepHistory.removeAt(0)
        }
    }

    fun clearHistory() {
        sentHistory.clear()
        recvHistory.clear()
        iterHistory.clear()
        sleepHistory.clear()
        latestData = null
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.2f MB", mb)
    val gb = mb / 1024.0
    return String.format("%.2f GB", gb)
}

fun formatRate(bytesPerSec: Long): String {
    if (bytesPerSec <= 0) return "0 B/s"
    if (bytesPerSec < 1024) return "$bytesPerSec B/s"
    val kb = bytesPerSec / 1024.0
    if (kb < 1024) return String.format("%.1f KB/s", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.2f MB/s", mb)
    val gb = mb / 1024.0
    return String.format("%.2f GB/s", gb)
}

fun formatCycles(cps: Long): String {
    if (cps <= 0) return "0 c/s"
    if (cps < 1000) return "$cps c/s"
    val k = cps / 1000.0
    if (k < 1000) return String.format("%.1f Kc/s", k)
    val m = k / 1000.0
    if (m < 1000) return String.format("%.1f Mc/s", m)
    val g = m / 1000.0
    return String.format("%.2f Gc/s", g)
}

fun formatUptime(millis: Long): String {
    if (millis < 0) return "00:00:00"
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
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
        r == 0f -> NetprofColorHeatNone
        r < 0.25f -> lerpColor(NetprofColorHeatLow1, NetprofColorHeatLow2, r / 0.25f)
        r < 0.5f -> lerpColor(NetprofColorHeatLow2, NetprofColorHeatMed, (r - 0.25f) / 0.25f)
        r < 0.75f -> lerpColor(NetprofColorHeatMed, NetprofColorHeatHigh, (r - 0.5f) / 0.25f)
        else -> lerpColor(NetprofColorHeatHigh, NetprofColorHeatMax, (r - 0.75f) / 0.25f)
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
    val isLight = MaterialTheme.colors.isLight
    val mainText = MaterialTheme.colors.onSurface
    val secondaryText = mainText.copy(alpha = 0.85f)

    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = if (isLight) 0.10f else 0.20f))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, color = accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(text = bytes, style = MaterialTheme.typography.h6, fontWeight = FontWeight.Bold, color = mainText)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(text = rate, color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(text = "$packets pkts", color = secondaryText, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.Start) {
                Text(text = "TCP: $tcpBytes", color = secondaryText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(text = "UDP: $udpBytes", color = secondaryText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
    val isLight = MaterialTheme.colors.isLight
    val mainText = MaterialTheme.colors.onSurface
    val secondaryText = mainText.copy(alpha = 0.75f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = if (isLight) 0.10f else 0.20f))
            .padding(12.dp, 12.dp, 5.dp, 9.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Tox uptime | 00:00:00
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = uptime,
                color = mainText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                fontFamily = FontFamily.Monospace // Prevents jitter on ticking clock
            )
        }

        // Row 2: average: | S: xx kb/s   R: yy kb/s
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "average:",
                color = secondaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )

            // Split S and R into their own isolated layout blocks
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "S:",
                    color = secondaryText,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(end = 4.dp)
                )
                Text(
                    text = avgSendRate,
                    color = mainText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.width(75.dp) // Fixed width prevents S from jumping
                )

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = "R:",
                    color = secondaryText,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(end = 4.dp)
                )
                Text(
                    text = avgRecvRate,
                    color = mainText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.width(75.dp) // R expands left inside this box only
                )
            }
        }

        // Row 3: 24hrs: | x.xx GB
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "24hrs:",
                color = secondaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
            Text(
                text = estimate24h,
                color = mainText,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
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
    val sentColor = Color(0xFF2196F3) // Bright Blue
    val recvColor = Color(0xFFFF5722) // Bright Deep Orange

    val textColor = MaterialTheme.colors.onSurface.copy(alpha = 0.7f)
    val gridColor = MaterialTheme.colors.onSurface.copy(alpha = 0.15f)
    val bgColor = if (MaterialTheme.colors.isLight) Color(0xFFF5F5F5) else Color(0xFF1E1E1E)

    Column(modifier = modifier.padding(top = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Network Traffic (Last 5 Minutes)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colors.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(12.dp).height(4.dp).background(sentColor).clip(RoundedCornerShape(2.dp)))
                    Text(text = " Sent", fontSize = 11.sp, color = textColor)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(12.dp).height(4.dp).background(recvColor).clip(RoundedCornerShape(2.dp)))
                    Text(text = " Recv", fontSize = 11.sp, color = textColor)
                }
                Text(text = String.format("Max: %.1f KB/s", maxVal), fontSize = 11.sp, color = textColor, fontWeight = FontWeight.SemiBold)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp) // Increased from 180.dp to match IterationChart fix
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
        ) {
            // Y-Axis with unit label
            Column(
                modifier = Modifier.width(50.dp).fillMaxHeight().padding(end = 2.dp)
            ) {
                // 1. Top spacer to align with Canvas top padding
                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp))

                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 2.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    val steps = 5
                    for (i in steps downTo 0) {
                        val value = maxVal * i / steps
                        Text(
                            text = String.format("%.0f", value),
                            fontSize = 9.sp,
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        )
                    }
                }

                // 2. Unit label moved to the bottom with fixed 20.dp height to match X-axis labels
                Text(
                    text = "KB/s",
                    fontSize = 8.sp,
                    color = textColor.copy(alpha = 0.6f),
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().height(20.dp).padding(top = 4.dp, start = 2.dp, end = 2.dp)
                )
            }

            // Canvas and X-Axis
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // 3. Top spacer to align Canvas drawing area with Y-axis labels
                Spacer(modifier = Modifier.fillMaxWidth().height(15.dp))

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val width = size.width
                    val height = size.height
                    if (width <= 0f || height <= 0f) return@Canvas

                    val maxPoints = 300 // always represent 5 minutes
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
                Spacer(modifier = Modifier.fillMaxWidth().height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().height(20.dp).padding(top = 4.dp, start = 2.dp, end = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val labels = listOf("5m", "4m", "3m", "2m", "1m", "Now")
                    labels.forEachIndexed { index, label ->
                        Text(
                            text = label,
                            fontSize = 9.sp,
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

    val iterColor = Color(0xFF9C27B0)  // Purple for interval
    val sleepColor = Color(0xFFFF9800) // Orange for actual sleep
    val textColor = MaterialTheme.colors.onSurface.copy(alpha = 0.7f)
    val gridColor = MaterialTheme.colors.onSurface.copy(alpha = 0.15f)
    val bgColor = if (MaterialTheme.colors.isLight) Color(0xFFF5F5F5) else Color(0xFF1E1E1E)

    Column(modifier = modifier.padding(top = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tox Timing (Last 5 Minutes)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colors.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(12.dp).height(4.dp).background(iterColor).clip(RoundedCornerShape(2.dp)))
                    Text(text = " Interval", fontSize = 11.sp, color = textColor)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(12.dp).height(4.dp).background(sleepColor).clip(RoundedCornerShape(2.dp)))
                    Text(text = " Sleep", fontSize = 11.sp, color = textColor)
                }
                Text(text = String.format("Max: %.0f ms", maxVal), fontSize = 11.sp, color = textColor, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
        ) {
            Column(
                modifier = Modifier.width(50.dp).fillMaxHeight().padding(end = 2.dp)
            ) {
                Spacer(modifier = Modifier.fillMaxWidth().height(1.dp))
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 2.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    val steps = 5
                    for (i in steps downTo 0) {
                        val value = maxVal * i / steps
                        Text(
                            text = String.format("%.0f", value),
                            fontSize = 9.sp,
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        )
                    }
                }
                Text(
                    text = "ms",
                    fontSize = 8.sp,
                    color = textColor.copy(alpha = 0.6f),
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().height(20.dp).padding(top = 4.dp, start = 2.dp, end = 2.dp)
                )
            }
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Spacer(modifier = Modifier.fillMaxWidth().height(15.dp))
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
                    modifier = Modifier.fillMaxWidth().height(20.dp).padding(top = 4.dp, start = 2.dp, end = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val labels = listOf("5m", "4m", "3m", "2m", "1m", "Now")
                    labels.forEachIndexed { index, label ->
                        Text(
                            text = label,
                            fontSize = 9.sp,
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
                Spacer(modifier = Modifier.fillMaxWidth().height(10.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NetprofScreen(modifier: Modifier = Modifier.padding(16.dp)) {
    val global_store by globalstore.stateFlow.collectAsState()
    if (global_store.toxRunning) {
        var netprofData by remember { mutableStateOf<NetprofData?>(null) }

        // FIXED: Use separate prevStats for foreground vs background to prevent stale delta calculations
        val localPrevStats = remember { NetprofPrevStats() }
        val startTs = global_store.toxStartedTimestamp

        // FIXED: Local chart history for foreground-only mode.
        // This is destroyed when navigating away, so charts reset properly.
        val localSentHistory = remember { mutableStateListOf<Float>() }
        val localRecvHistory = remember { mutableStateListOf<Float>() }
        val localIterHistory = remember { mutableStateListOf<Float>() }
        val localSleepHistory = remember { mutableStateListOf<Float>() }

        suspend fun fetchLoop(isBackground: Boolean) {
            // Select the correct prevStats tracker based on execution mode
            val activePrevStats = if (isBackground) ProfilerState.prevStats else localPrevStats

            while (currentCoroutineContext().isActive) {
                val currentTime = System.currentTimeMillis()
                val deltaTimeSec = (currentTime - activePrevStats.lastTimestamp) / 1000.0

                val data = withContext(Dispatchers.IO) {
                    val typeTcp = ToxVars.TOX_NETPROF_PACKET_TYPE.TOX_NETPROF_PACKET_TYPE_TCP.value
                    val typeUdp = ToxVars.TOX_NETPROF_PACKET_TYPE.TOX_NETPROF_PACKET_TYPE_UDP.value
                    val dirSent = ToxVars.TOX_NETPROF_DIRECTION.TOX_NETPROF_DIRECTION_SENT.value
                    val dirRecv = ToxVars.TOX_NETPROF_DIRECTION.TOX_NETPROF_DIRECTION_RECV.value

                    val tcpSentCount = tox_netprof_get_packet_total_count(typeTcp, dirSent)
                    val tcpRecvCount = tox_netprof_get_packet_total_count(typeTcp, dirRecv)
                    val udpSentCount = tox_netprof_get_packet_total_count(typeUdp, dirSent)
                    val udpRecvCount = tox_netprof_get_packet_total_count(typeUdp, dirRecv)

                    val tcpSentBytes = tox_netprof_get_packet_total_bytes(typeTcp, dirSent)
                    val tcpRecvBytes = tox_netprof_get_packet_total_bytes(typeTcp, dirRecv)
                    val udpSentBytes = tox_netprof_get_packet_total_bytes(typeUdp, dirSent)
                    val udpRecvBytes = tox_netprof_get_packet_total_bytes(typeUdp, dirRecv)

                    val totalSentCount = tcpSentCount + udpSentCount
                    val totalRecvCount = tcpRecvCount + udpRecvCount
                    val totalSentBytes = tcpSentBytes + udpSentBytes
                    val totalRecvBytes = tcpRecvBytes + udpRecvBytes

                    val midStats = tox_group_mid_get_network_stats()
                    val midSentBytes = midStats?.getOrNull(0) ?: 0L
                    val midRecvBytes = midStats?.getOrNull(1) ?: 0L
                    val midTotalBytes = midSentBytes + midRecvBytes

                    val cpuCyclesRaw = tox_get_estimated_cpu_cycles()
                    val cpuCycles = if (cpuCyclesRaw < 0) 0L else cpuCyclesRaw

                    val iterInterval = current_tox_sleep_ms

                    val first = !activePrevStats.initialized
                    fun rateOf(deltaBytes: Long): Long {
                        if (first || deltaTimeSec <= 0.0) return 0L
                        return (deltaBytes.coerceAtLeast(0L) / deltaTimeSec).toLong()
                    }

                    val sentBps = rateOf(totalSentBytes - activePrevStats.sentBytes)
                    val recvBps = rateOf(totalRecvBytes - activePrevStats.recvBytes)
                    val midBps = rateOf(midTotalBytes - activePrevStats.midBytes)
                    val cpuCyclesPerSec = rateOf(cpuCycles - activePrevStats.cpuCycles)

                    val stats = ToxVars.TOX_NETPROF_PACKET_ID.entries.flatMap { id ->
                        listOf(typeTcp to "TCP", typeUdp to "UDP").map { (typeVal, transportLabel) ->
                            val sC = tox_netprof_get_packet_id_count(typeVal, id.value, dirSent)
                            val rC = tox_netprof_get_packet_id_count(typeVal, id.value, dirRecv)
                            val sB = tox_netprof_get_packet_id_bytes(typeVal, id.value, dirSent)
                            val rB = tox_netprof_get_packet_id_bytes(typeVal, id.value, dirRecv)
                            val totalBytesNow = sB + rB
                            val mapKey = "${id.name}@$transportLabel"
                            val prevB = activePrevStats.packetBytes[mapKey] ?: 0L
                            val bps = rateOf(totalBytesNow - prevB)
                            activePrevStats.packetBytes[mapKey] = totalBytesNow
                            PacketStat(id, id.name.removePrefix("TOX_NETPROF_PACKET_ID_"), transportLabel, sC, rC, sB, rB, bps)
                        }
                    }

                    activePrevStats.initialized = true
                    activePrevStats.sentBytes = totalSentBytes
                    activePrevStats.recvBytes = totalRecvBytes
                    activePrevStats.midBytes = midTotalBytes
                    activePrevStats.cpuCycles = cpuCycles
                    activePrevStats.lastTimestamp = currentTime

                    val uptimeMillis = currentTime - startTs

                    NetprofData(
                        totalSentCount, totalRecvCount, totalSentBytes, totalRecvBytes,
                        tcpSentBytes, udpSentBytes, tcpRecvBytes, udpRecvBytes,
                        sentBps, recvBps, midSentBytes, midRecvBytes, midBps, stats, uptimeMillis, cpuCycles, cpuCyclesPerSec,
                        iterInterval.toLong()
                    )
                }

                // FIXED: Only update global state when running in background mode
                if (isBackground) {
                    data?.let { ProfilerState.addPoint(it) }
                } else {
                    netprofData = data
                    data?.let { d ->
                        val sentKBs = d.sentBytesPerSec / 1024f
                        val recvKBs = d.recvBytesPerSec / 1024f
                        localSentHistory.add(sentKBs)
                        localRecvHistory.add(recvKBs)
                        localIterHistory.add(d.iterationIntervalMs.toFloat())
                        localSleepHistory.add(TrifaToxService.current_trifa_sleep_ms.toFloat())
                        if (localSentHistory.size > 300) {
                            localSentHistory.removeAt(0)
                            localRecvHistory.removeAt(0)
                            localIterHistory.removeAt(0)
                            localSleepHistory.removeAt(0)
                        }
                    }
                }
                delay(1000.milliseconds)
            }
        }

        // FIXED: Properly cancel background job AND clear stale history when switch is turned OFF
        LaunchedEffect(ProfilerState.backgroundEnabled, global_store.toxRunning) {
            if (global_store.toxRunning && ProfilerState.backgroundEnabled) {
                if (ProfilerState.job == null || ProfilerState.job?.isActive != true) {
                    ProfilerState.job = GlobalScope.launch {
                        fetchLoop(isBackground = true)
                    }
                }
            } else {
                ProfilerState.job?.cancel()
                ProfilerState.job = null
                // Clear global history so charts don't show stale background data when switch is off
                ProfilerState.clearHistory()
            }
        }

        // Foreground loop: only runs when background is disabled
        if (!ProfilerState.backgroundEnabled && global_store.toxRunning) {
            LaunchedEffect(Unit) {
                fetchLoop(isBackground = false)
            }
        }

        // FIXED: Choose data source based on current switch state
        val displayData = if (ProfilerState.backgroundEnabled) ProfilerState.latestData else netprofData
        val displaySentHistory = if (ProfilerState.backgroundEnabled) ProfilerState.sentHistory else localSentHistory
        val displayRecvHistory = if (ProfilerState.backgroundEnabled) ProfilerState.recvHistory else localRecvHistory
        val displayIterHistory = if (ProfilerState.backgroundEnabled) ProfilerState.iterHistory else localIterHistory
        val displaySleepHistory = if (ProfilerState.backgroundEnabled) ProfilerState.sleepHistory else localSleepHistory

        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tox Profiler",
                    style = MaterialTheme.typography.h4,
                    fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Run in background", fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(checked = ProfilerState.backgroundEnabled, onCheckedChange = { ProfilerState.backgroundEnabled = it })
                }
            }

            val data = displayData
            if (data == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Center) {
                    Text("Loading network statistics...", style = MaterialTheme.typography.h6)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top // Align to top since card heights vary now
                ) {
                    SummaryCard(
                        "Total Sent",
                        formatBytes(data.totalSentBytes),
                        data.totalSentCount.toString(),
                        formatRate(data.sentBytesPerSec),
                        netprofAccent(NetprofSentAccentLight, NetprofSentAccentDark),
                        formatBytes(data.tcpSentBytes),
                        formatBytes(data.udpSentBytes)
                    )
                    SummaryCard(
                        "Total Received",
                        formatBytes(data.totalRecvBytes),
                        data.totalRecvCount.toString(),
                        formatRate(data.recvBytesPerSec),
                        netprofAccent(NetprofRecvAccentLight, NetprofRecvAccentDark),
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
                        title = "Tox Uptime",
                        uptime = formatUptime(data.uptimeMillis),
                        avgSendRate = formatRate(avgSentBps),
                        avgRecvRate = formatRate(avgRecvBps),
                        estimate24h = formatBytes(estimate24hBytes),
                        accent = netprofAccent(NetprofUptimeAccentLight, NetprofUptimeAccentDark),
                        modifier = Modifier.weight(1f) // Makes it exactly 1/3 of the row width
                    )
                }

                val sentHeatRatio = rateToHeatRatio(data.sentBytesPerSec)
                val recvHeatRatio = rateToHeatRatio(data.recvBytesPerSec)
                val maxCpsLinear = 3_000_000_000.0
                val cpuHeatRatio = cpuToHeatRatio(data.cpuCyclesPerSec)

                val sentHeatColor = getHeatColor(sentHeatRatio)
                val recvHeatColor = getHeatColor(recvHeatRatio)
                val cpuHeatColor = getHeatColor(cpuHeatRatio)

                val maxBpsLinear = 500.0 * 1024.0
                val sentWidthRatio = if (data.sentBytesPerSec > 0) (data.sentBytesPerSec / maxBpsLinear).coerceIn(0.02, 1.0).toFloat() else 0f
                val recvWidthRatio = if (data.recvBytesPerSec > 0) (data.recvBytesPerSec / maxBpsLinear).coerceIn(0.02, 1.0).toFloat() else 0f
                val cpuWidthRatio = if (data.cpuCyclesPerSec > 0) (data.cpuCyclesPerSec / maxCpsLinear).coerceIn(0.02, 1.0).toFloat() else 0f

                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sent Heat", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(70.dp))
                        Box(
                            modifier = Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(NetprofColorHeatNone)
                        ) {
                            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(sentWidthRatio).background(sentHeatColor))
                        }
                        Text(formatRate(data.sentBytesPerSec), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(90.dp), textAlign = TextAlign.End)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recv Heat", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(70.dp))
                        Box(
                            modifier = Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(NetprofColorHeatNone)
                        ) {
                            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(recvWidthRatio).background(recvHeatColor))
                        }
                        Text(formatRate(data.recvBytesPerSec), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(90.dp), textAlign = TextAlign.End)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("CPU Heat", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(70.dp))
                        Box(
                            modifier = Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(NetprofColorHeatNone)
                        ) {
                            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(cpuWidthRatio).background(cpuHeatColor))
                        }
                        Text(formatCycles(data.cpuCyclesPerSec), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(90.dp), textAlign = TextAlign.End)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Packet Heat (log scale):", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Box(modifier = Modifier.width(16.dp).height(10.dp).background(NetprofColorHeatNone, RoundedCornerShape(2.dp)))
                    Text("0 B/s", fontSize = 9.sp)
                    Box(modifier = Modifier.width(16.dp).height(10.dp).background(NetprofColorHeatLow1, RoundedCornerShape(2.dp)))
                    Text("~100 B/s", fontSize = 9.sp)
                    Box(modifier = Modifier.width(16.dp).height(10.dp).background(NetprofColorHeatMed, RoundedCornerShape(2.dp)))
                    Text("~1 KB/s", fontSize = 9.sp)
                    Box(modifier = Modifier.width(16.dp).height(10.dp).background(NetprofColorHeatHigh, RoundedCornerShape(2.dp)))
                    Text("~50 KB/s", fontSize = 9.sp)
                    Box(modifier = Modifier.width(16.dp).height(10.dp).background(NetprofColorHeatMax, RoundedCornerShape(2.dp)))
                    Text("≥500 KB/s", fontSize = 9.sp)
                }

                val scrollState = rememberScrollState()

                // Scroll container now includes BOTH the FlowRow boxes AND the Chart
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(end = 12.dp, bottom = 16.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val itemModifier = Modifier.width(118.dp).height(64.dp)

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
                                    modifier = itemModifier.clip(RoundedCornerShape(6.dp)).background(NetprofColorMiddleware).padding(6.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(text = "MIDDLEWARE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = NetprofColorTextLight, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        Text(text = "NGC", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = NetprofColorTextLight.copy(alpha = 0.7f))
                                    }
                                    Column {
                                        Text(text = formatBytes(totalMidBytes), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = NetprofColorTextLight)
                                        Text(text = "S: ${formatBytes(data.midSentBytes)} | R: ${formatBytes(data.midRecvBytes)}", fontSize = 8.sp, color = NetprofColorTextLight.copy(alpha = 0.8f))
                                    }
                                }
                            }

                            data.packets.forEach { stat ->
                                val totalBytes = stat.sentBytes + stat.recvBytes
                                val totalPkts = stat.sentCount + stat.recvCount
                                val heatRatio = rateToHeatRatio(stat.bytesPerSec)
                                val bgColor = getHeatColor(heatRatio)
                                val textColor = if (heatRatio > 0.6f) NetprofColorTextDark else NetprofColorTextLight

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
                                        modifier = itemModifier.clip(RoundedCornerShape(6.dp)).background(bgColor).padding(6.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(text = stat.name, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                            Text(text = stat.transport, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = textColor.copy(alpha = 0.7f))
                                        }
                                        Column {
                                            Text(text = formatBytes(totalBytes), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                                            Text(text = "${formatRate(stat.bytesPerSec)} | $totalPkts pkts", fontSize = 8.sp, color = textColor.copy(alpha = 0.8f))
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Chart is now inside the scrollable area, below the boxes
                        NetworkChart(
                            sentHistory = displaySentHistory,
                            recvHistory = displayRecvHistory,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        IterationChart(
                            iterHistory = displayIterHistory,
                            sleepHistory = displaySleepHistory,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    CustomVerticalScrollbar2(
                        scrollState = scrollState,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }
        }
    } else {
        ExplainerToxNotRunning()
    }
}

@Composable
fun CustomVerticalScrollbar2(
    scrollState: androidx.compose.foundation.ScrollState,
    modifier: Modifier = Modifier
) {
    if (scrollState.maxValue > 0) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = modifier
                .fillMaxHeight()
                .width(6.dp)
                .padding(vertical = 4.dp)
        ) {
            val totalContent = scrollState.maxValue + scrollState.viewportSize
            if (totalContent > 0 && scrollState.viewportSize > 0) {
                val density = androidx.compose.ui.platform.LocalDensity.current
                val trackHeightPx = with(density) { maxHeight.toPx() }
                val thumbHeightPx = (scrollState.viewportSize.toFloat() / totalContent) * trackHeightPx
                val thumbOffsetPx = (scrollState.value.toFloat() / totalContent) * trackHeightPx

                val thumbHeight = thumbHeightPx / density.density
                val thumbOffset = thumbOffsetPx / density.density

                val draggableDistance = trackHeightPx - thumbHeightPx
                val scrollRatio = if (draggableDistance > 0) scrollState.maxValue.toFloat() / draggableDistance else 0f

                Box(
                    modifier = Modifier
                        .offset(y = thumbOffset.dp)
                        .height(thumbHeight.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        .pointerInput(scrollState.maxValue, trackHeightPx, scrollRatio) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                if (scrollRatio > 0f) {
                                    val scrollDelta = dragAmount.y * scrollRatio
                                    scrollState.dispatchRawDelta(scrollDelta)
                                }
                            }
                        }
                )
            }
        }
    }
}