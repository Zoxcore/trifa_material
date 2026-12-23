@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.TAG
import com.zoffcc.applications.trifa.ToxVars

/*
 * The state of the Tox core as text and color for the top bar.
 *
 * Who writes: TrifaToxService and MainActivity (Tox threads) with the set_...() functions.
 * Who reads:  the top bar, a few times per second.
 */

private const val TAG = "trifa.ToxStatus"

var tox_running_state_wrapper = "start"

var start_button_text_wrapper = "stopped"

var online_button_text_wrapper = "offline"

var online_button_color_wrapper = Color.White.toArgb()

var tox_network_health_text_wrapper = "UNKNOWN"

var tox_network_health_color_wrapper = Color.Gray.toArgb()

var tox_group_health_text_wrapper = "UNKNOWN"

var tox_group_health_color_wrapper = Color.Gray.toArgb()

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
        online_button_color_wrapper = Color.White.toArgb()
        online_button_text_wrapper = "offline"
    }
}

fun set_tox_network_health(health_val: Int)
{
    val health_text = ToxVars.TOX_NETWORK_HEALTH.value_str(health_val).replace("TOX_NETWORK_HEALTH_", "")
    tox_network_health_text_wrapper = health_text
    if (health_val == ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_EXCELLENT.value)
    {
        tox_network_health_color_wrapper = Color(0xFF388E3C).toArgb() // md_green_700
    }
    else if (health_val == ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_GOOD.value)
    {
        tox_network_health_color_wrapper = Color(0xFF689F38).toArgb() // md_light_green_700
    }
    else if (health_val == ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_FAIR.value)
    {
        tox_network_health_color_wrapper = Color(0xFFFBC02D).toArgb() // md_yellow_700
    }
    else if (health_val == ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_POOR.value)
    {
        tox_network_health_color_wrapper = Color(0xFFF57C00).toArgb() // md_orange_700
    }
    else if (health_val == ToxVars.TOX_NETWORK_HEALTH.TOX_NETWORK_HEALTH_BAD.value)
    {
        tox_network_health_color_wrapper = Color(0xFFD32F2F).toArgb() // md_red_700
    }
    else
    {
        tox_network_health_color_wrapper = Color(0xFF616161).toArgb() // md_grey_700
    }
    Log.i(TAG, "----> tox_network_health = $tox_network_health_text_wrapper")
}

fun set_tox_group_health(health_val: Int)
{
    val health_text = ToxVars.TOX_GROUP_HEALTH.value_str(health_val).replace("TOX_GROUP_HEALTH_", "")
    tox_group_health_text_wrapper = health_text

    if (health_val == ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_EXCELLENT.value)
    {
        tox_group_health_color_wrapper = Color(0xFF388E3C).toArgb() // md_green_700
    }
    else if (health_val == ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_GOOD.value)
    {
        tox_group_health_color_wrapper = Color(0xFF689F38).toArgb() // md_light_green_700
    }
    else if (health_val == ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_FAIR.value)
    {
        tox_group_health_color_wrapper = Color(0xFFFBC02D).toArgb() // md_yellow_700
    }
    else if (health_val == ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_POOR.value)
    {
        tox_group_health_color_wrapper = Color(0xFFF57C00).toArgb() // md_orange_700
    }
    else if (health_val == ToxVars.TOX_GROUP_HEALTH.TOX_GROUP_HEALTH_BAD.value)
    {
        tox_group_health_color_wrapper = Color(0xFFD32F2F).toArgb() // md_red_700
    }
    else
    {
        tox_group_health_color_wrapper = Color(0xFF616161).toArgb() // md_grey_700
    }

    Log.i(TAG, "----> tox_group_health = $tox_group_health_text_wrapper")
}

fun set_tox_online_state(new_state: String)
{
    online_button_text_wrapper = new_state
    if (online_button_text_wrapper == "udp")
    {
        online_button_color_wrapper = Color.Green.toArgb()
    } else if (online_button_text_wrapper == "tcp")
    {
        if (MainActivity.PREF__orbot_enabled_to_int_used_for_init == 1)
        {
            online_button_color_wrapper = Color.Magenta.toArgb()
        }
        else
        {
            online_button_color_wrapper = Color.Yellow.toArgb()
        }
    } else
    {
        online_button_color_wrapper = Color.Red.toArgb()
    }
    Log.i(TAG, "----> tox_online_state = $online_button_text_wrapper")
}

fun unlock_data_dir_input()
{
    savepathstore.updateEnabled(true)
}

fun lock_data_dir_input()
{
    savepathstore.updateEnabled(false)
}
