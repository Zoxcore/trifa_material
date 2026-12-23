@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

package org.briarproject.briar.desktop.ui

import com.zoffcc.applications.trifa.MainActivity.Companion.tox_get_estimated_cpu_cycles
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_mid_get_network_stats
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_netprof_get_packet_id_bytes
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_netprof_get_packet_id_count
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_netprof_get_packet_total_bytes
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_netprof_get_packet_total_count
import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.TrifaToxService.Companion.current_tox_sleep_ms

/*
 * Reads the network statistics of the Tox core for the network profiler screen.
 *
 * NetprofScreen -> read_netprof_data() -> Tox core (MainActivity.tox_netprof_...)
 */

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

/**
 * Reads all counters from the Tox core once and works out the rates since
 * the last call. [prev] remembers the values of the last call and is updated.
 * This blocks for a moment, so do not call it from the UI thread.
 */
fun read_netprof_data(prev: NetprofPrevStats, deltaTimeSec: Double, currentTime: Long, startTs: Long): NetprofData
{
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

    val first = !prev.initialized
    fun rateOf(deltaBytes: Long): Long {
        if (first || deltaTimeSec <= 0.0) return 0L
        return (deltaBytes.coerceAtLeast(0L) / deltaTimeSec).toLong()
    }

    val sentBps = rateOf(totalSentBytes - prev.sentBytes)
    val recvBps = rateOf(totalRecvBytes - prev.recvBytes)
    val midBps = rateOf(midTotalBytes - prev.midBytes)
    val cpuCyclesPerSec = rateOf(cpuCycles - prev.cpuCycles)

    val stats = ToxVars.TOX_NETPROF_PACKET_ID.entries.flatMap { id ->
        listOf(typeTcp to "TCP", typeUdp to "UDP").map { (typeVal, transportLabel) ->
            val sC = tox_netprof_get_packet_id_count(typeVal, id.value, dirSent)
            val rC = tox_netprof_get_packet_id_count(typeVal, id.value, dirRecv)
            val sB = tox_netprof_get_packet_id_bytes(typeVal, id.value, dirSent)
            val rB = tox_netprof_get_packet_id_bytes(typeVal, id.value, dirRecv)
            val totalBytesNow = sB + rB
            val mapKey = "${id.name}@$transportLabel"
            val prevB = prev.packetBytes[mapKey] ?: 0L
            val bps = rateOf(totalBytesNow - prevB)
            prev.packetBytes[mapKey] = totalBytesNow
            PacketStat(id, id.name.removePrefix("TOX_NETPROF_PACKET_ID_"), transportLabel, sC, rC, sB, rB, bps)
        }
    }

    prev.initialized = true
    prev.sentBytes = totalSentBytes
    prev.recvBytes = totalRecvBytes
    prev.midBytes = midTotalBytes
    prev.cpuCycles = cpuCycles
    prev.lastTimestamp = currentTime

    val uptimeMillis = currentTime - startTs

    return NetprofData(
        totalSentCount, totalRecvCount, totalSentBytes, totalRecvBytes,
        tcpSentBytes, udpSentBytes, tcpRecvBytes, udpRecvBytes,
        sentBps, recvBps, midSentBytes, midRecvBytes, midBps, stats, uptimeMillis, cpuCycles, cpuCyclesPerSec,
        iterInterval.toLong()
    )
}
