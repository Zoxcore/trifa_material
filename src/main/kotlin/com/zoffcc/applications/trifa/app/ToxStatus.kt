@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.TAG
import com.zoffcc.applications.trifa.ToxVars

/*
 * The state of the Tox core for the top bar. Only the state is kept here,
 * the colors for it are chosen where it is drawn (TopBarToxControls.kt).
 *
 * Who writes: TrifaToxService and MainActivity (Tox threads) with the set_...() functions.
 * Who reads:  the top bar, a few times per second.
 */

private const val TAG = "trifa.ToxStatus"

/**
 * How we are connected to the Tox network.
 */
enum class SelfOnlineKind
{
    OFFLINE, UDP, TCP, TCP_TOR, UNKNOWN
}

/**
 * How healthy a connection is, from best to worst. NONE is a value that Tox does not know.
 */
enum class HealthLevel
{
    UNKNOWN, VERY_GOOD, GOOD, MEDIUM, BAD, VERY_BAD, NONE
}

/**
 * Turns a health number of Tox into a HealthLevel. The 5 other
 * parameters are the numbers that Tox uses for the 5 known levels.
 */
fun health_level(health_val: Int, excellent: Int, good: Int, fair: Int, poor: Int, bad: Int): HealthLevel
{
    if (health_val == excellent)
    {
        return HealthLevel.VERY_GOOD
    }
    if (health_val == good)
    {
        return HealthLevel.GOOD
    }
    if (health_val == fair)
    {
        return HealthLevel.MEDIUM
    }
    if (health_val == poor)
    {
        return HealthLevel.BAD
    }
    if (health_val == bad)
    {
        return HealthLevel.VERY_BAD
    }
    return HealthLevel.NONE
}

var tox_running_state_wrapper = "start"

var start_button_text_wrapper = "stopped"

var online_button_text_wrapper = "offline"

var self_online_kind_wrapper = SelfOnlineKind.OFFLINE

var tox_network_health_text_wrapper = "UNKNOWN"

var tox_network_health_level_wrapper = HealthLevel.UNKNOWN

var tox_group_health_text_wrapper = "UNKNOWN"

var tox_group_health_level_wrapper = HealthLevel.UNKNOWN

fun getOnlineButtonText(text_in: String): String
{
    return when (text_in)
    {
        "udp" -> "UDP"
        "tcp" -> "TCP"
        else -> "offline"
    }
}

fun set_tox_running_state(new_state: String)
{
    tox_running_state_wrapper = new_state
    start_button_text_wrapper = tox_running_state_wrapper
    Log.i(TAG, "----> tox_running_state = $tox_running_state_wrapper")
    if (tox_running_state_wrapper == "stopped")
    {
        self_online_kind_wrapper = SelfOnlineKind.OFFLINE
        online_button_text_wrapper = "offline"
    }
}

fun set_tox_network_health(health_val: Int)
{
    val health_text = ToxVars.TOX_NETWORK_HEALTH.value_str(health_val).replace("TOX_NETWORK_HEALTH_", "")
    tox_network_health_text_wrapper = health_text
    tox_network_health_level_wrapper = health_level(health_val,
        ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_EXCELLENT.value,
        ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_GOOD.value,
        ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_FAIR.value,
        ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_POOR.value,
        ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_BAD.value)
    Log.i(TAG, "----> tox_network_health = $tox_network_health_text_wrapper")
}

fun set_tox_group_health(health_val: Int)
{
    val health_text = ToxVars.TOX_GROUP_HEALTH.value_str(health_val).replace("TOX_GROUP_HEALTH_", "")
    tox_group_health_text_wrapper = health_text

    tox_group_health_level_wrapper = health_level(health_val,
        ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_EXCELLENT.value,
        ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_GOOD.value,
        ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_FAIR.value,
        ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_POOR.value,
        ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_BAD.value)
    Log.i(TAG, "----> tox_group_health = $tox_group_health_text_wrapper")
}

fun set_tox_online_state(new_state: String)
{
    online_button_text_wrapper = new_state
    if (online_button_text_wrapper == "udp")
    {
        self_online_kind_wrapper = SelfOnlineKind.UDP
    } else if (online_button_text_wrapper == "tcp")
    {
        if (MainActivity.PREF__orbot_enabled_to_int_used_for_init == 1)
        {
            self_online_kind_wrapper = SelfOnlineKind.TCP_TOR
        }
        else
        {
            self_online_kind_wrapper = SelfOnlineKind.TCP
        }
    } else
    {
        self_online_kind_wrapper = SelfOnlineKind.UNKNOWN
    }
    Log.i(TAG, "----> tox_online_state = $online_button_text_wrapper")

    if ((new_state == "udp") || (new_state == "tcp"))
    {
        PeerlistQuestion.on_tox_online()
    }
}

fun unlock_data_dir_input()
{
    savepathstore.updateEnabled(true)
}

fun lock_data_dir_input()
{
    savepathstore.updateEnabled(false)
}
