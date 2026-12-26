@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.foundation.layout.size
import com.google.gson.Gson
import com.zoffcc.applications.sorm.BootstrapNodeEntryDB
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity.Companion.ORBOT_PROXY_HOST
import com.zoffcc.applications.trifa.MainActivity.Companion.ORBOT_PROXY_PORT
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__orbot_enabled_to_int
import com.zoffcc.applications.trifa.NodeListJS
import com.zoffcc.applications.trifa.TAG
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.*
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request

/*
 * Downloads the list of Tox bootstrap nodes and saves it in the database.
 *
 * Only runs when the user clicks the button in the settings.
 * With Tor enabled the download goes through the Tor proxy.
 */

private const val TAG = "trifa.BootstrapNodesUp"

/**
 * Throws if the download did not work or if nothing could be saved.
 */
fun update_bootstrap_nodes_from_internet()
{
    if (orma == null)
    {
        throw IllegalStateException("the database is not open")
    }
    val NODES_URL = "https://nodes.tox.chat/json"
    var client: OkHttpClient

    if (PREF__orbot_enabled_to_int == 1)
    {
        val proxyAddr = InetSocketAddress(ORBOT_PROXY_HOST, ORBOT_PROXY_PORT.toInt())
        val proxy = Proxy(Proxy.Type.SOCKS, proxyAddr)
        client = OkHttpClient().newBuilder()
            .proxy(proxy)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .connectTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    } else
    {
        client = OkHttpClient().newBuilder()
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .connectTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    }
    val request = Request.Builder()
        .url(NODES_URL)
        .get()
        .header("User-Agent", GENERIC_TOR_USERAGENT)
        .build()
    val response = client.newCall(request).execute()
    val fromJson: NodeListJS = Gson().fromJson(response.body?.string(), NodeListJS::class.java)
    Log.i(TAG, "getLastRefresh=" + fromJson.lastRefresh)
    Log.i(TAG, "getLastScan=" + fromJson.lastScan)
    Log.i(TAG, "getNodes=" + fromJson.nodes.size)
    val bootstrap_nodes_list_from_internet = fromJson.nodes
    val BootstrapNodeEntryDB_ids_full: List<BootstrapNodeEntryDB?>? = orma?.selectFromBootstrapNodeEntryDB()?.orderByIdAsc()?.toList()
    val BootstrapNodeEntryDB_ids: MutableList<Long> = ArrayList()
    if (BootstrapNodeEntryDB_ids_full != null)
    {
        for (bn1 in BootstrapNodeEntryDB_ids_full)
        {
            if (bn1 != null)
            {
                BootstrapNodeEntryDB_ids.add(bn1.id)
            }
        }
    }
    // HINT: set null to GC it soon
    // HINT: set null to GC it soon
    var num_udp = 0
    var num_tcp = 0
    for (nl_entry in bootstrap_nodes_list_from_internet)
    {
        try
        {
            if (nl_entry.statusUdp)
            {
                try
                {
                    val bn2 = BootstrapNodeEntryDB()
                    bn2.ip = nl_entry.ipv4
                    bn2.port = nl_entry.port?.toLong()!!
                    bn2.key_hex = nl_entry.publicKey.uppercase()
                    bn2.udp_node = true
                    bn2.num = num_udp.toLong()
                    if (bn2.ip != null && !bn2.ip.equals("none", ignoreCase = true) && bn2.port > 0 && bn2.key_hex != null)
                    {
                        orma?.insertIntoBootstrapNodeEntryDB(bn2)
                        Log.i(TAG, "add UDP node:" + bn2.toString().trimEnd())
                        num_udp++
                    }
                    val bn2_ip6 = BootstrapNodeEntryDB()
                    bn2_ip6.ip = nl_entry.ipv6
                    bn2_ip6.port = nl_entry.port?.toLong()!!
                    bn2_ip6.key_hex = nl_entry.publicKey.uppercase()
                    bn2_ip6.udp_node = true
                    bn2_ip6.num = num_udp.toLong()
                    if (!bn2_ip6.ip.equals("-", ignoreCase = true) && bn2_ip6.port > 0 && bn2_ip6.key_hex != null)
                    {
                        orma?.insertIntoBootstrapNodeEntryDB(bn2_ip6)
                        Log.i(TAG, "add UDP ipv6 node:" + bn2_ip6.toString().trimEnd())
                        num_udp++
                    }
                } catch (e: java.lang.Exception)
                {
                    Log.i(TAG, "add UDP node:EE4:" + e.message)
                    e.printStackTrace()
                }
            }
            if (nl_entry.statusTcp)
            {
                val k = 0
                try
                {
                    val bn2 = BootstrapNodeEntryDB()
                    bn2.ip = nl_entry.ipv4
                    val tcp_ports_count = nl_entry.tcpPorts.size
                    bn2.port = nl_entry.tcpPorts[k]?.toLong()!!
                    bn2.key_hex = nl_entry.publicKey.uppercase()
                    bn2.udp_node = false
                    if (bn2.ip != null && !bn2.ip.equals("none", ignoreCase = true) && bn2.port > 0 && bn2.key_hex != null)
                    {
                        for (p in 0 until tcp_ports_count)
                        {
                            bn2.num = num_tcp.toLong()
                            bn2.port = nl_entry.tcpPorts[p]?.toLong()!!
                            orma?.insertIntoBootstrapNodeEntryDB(bn2)
                            Log.i(TAG, "add tcp node:" + bn2.toString().trimEnd())
                            num_tcp++
                        }
                    }
                    val bn2_ip6 = BootstrapNodeEntryDB()
                    bn2_ip6.ip = nl_entry.ipv6
                    val tcp_ports_count_ip6 = nl_entry.tcpPorts.size
                    bn2_ip6.key_hex = nl_entry.publicKey.uppercase()
                    bn2_ip6.udp_node = false
                    bn2_ip6.num = num_tcp.toLong()
                    if (!bn2_ip6.ip.equals("-", ignoreCase = true) && tcp_ports_count_ip6 > 0 && bn2_ip6.key_hex != null)
                    {
                        for (p in 0 until tcp_ports_count_ip6)
                        {
                            val bn2_ip6_ = BootstrapNodeEntryDB()
                            bn2_ip6_.ip = nl_entry.ipv6
                            bn2_ip6_.port = nl_entry.tcpPorts[p]?.toLong()!!
                            bn2_ip6_.key_hex = nl_entry.publicKey.uppercase()
                            bn2_ip6_.udp_node = false
                            bn2_ip6_.num = num_tcp.toLong()
                            orma?.insertIntoBootstrapNodeEntryDB(bn2_ip6_)
                            Log.i(TAG, "add tcp ipv6 node:" + bn2_ip6_.toString().trimEnd())
                            num_tcp++
                        }
                    }
                } catch (e: java.lang.Exception)
                {
                    Log.i(TAG, "add tcp node:EE5:" + e.message)
                    e.printStackTrace()
                }
            }
        } catch (e: java.lang.Exception)
        {
            Log.i(TAG, "onConnected:EE3:" + e.message)
            e.printStackTrace()
        }
    }

    try
    {
        if (num_tcp > 1 && num_udp > 1)
        {
            // HINT: we added at least 2 UDP and 2 TCP nodes
            // delete previous nodes from DB
            for (bn_old__id in BootstrapNodeEntryDB_ids)
            {
                orma?.deleteFromBootstrapNodeEntryDB()?.idEq(bn_old__id)?.execute()
            }
        }
    } catch (e: java.lang.Exception)
    {
        Log.i(TAG, "onConnected:EE6:" + e.message)
        e.printStackTrace()
    }

    try
    {
        response.body.close()
    }
    catch(e: Exception)
    {
        IgnoredErrors.log("BootstrapNodesUpdate.kt:update_bootstrap_nodes_from_internet", e)
    }

    if ((num_udp == 0) && (num_tcp == 0))
    {
        throw IllegalStateException("the list from the internet has no usable nodes")
    }
}
