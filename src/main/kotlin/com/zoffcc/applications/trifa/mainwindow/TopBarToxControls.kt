@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.ui.Alignment
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.mainwindow.TOP_BAR_CARD_CONTROL_HEIGHT
import com.zoffcc.applications.trifa.mainwindow.TOP_BAR_CARD_PADDING
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.TAG
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.zoffcc.applications.trifa.ui.Tooltip

// HINT: sizes that only this file uses
private val HEALTH_BUTTON_WIDTH = 36.dp

/*
 * The first row of the top bar: the start/stop button, the online state
 * button and the health button.
 *
 * The values come from ToxStatus.kt. The Tox threads write them there and
 * ToxControlRow() reads them a few times per second.
 */

private const val TAG = "trifa.TopBarToxControl"

/**
 * What the first row of the top bar shows.
 */
class ToxControlRowState(
    val start_button_text: String,
    val self_online: SelfOnlineKind,
    val self_online_text: String,
    val noise_enabled: Boolean,
    val network_health: HealthLevel,
    val network_health_text: String,
    val group_health: HealthLevel,
    val group_health_text: String
)

/**
 * Collects what the row shows and what its button does, and draws it
 * with ToxControlRowLayout. All reading of Tox values is here, the layout
 * function below only draws.
 */
@Composable
fun ToxControlRow(start_state: ToxStartState, modifier: Modifier = Modifier)
{
    // HINT: this runs after the row is drawn. Starting Tox while it is drawn can crash the window
    LaunchedEffect(Unit) {
        auto_connect_on_app_start(start_state)
    }

    // HINT: the Tox threads write these values (see ToxStatus.kt). They are plain
    //       variables, so the UI has to look at them again and again.
    val state = ToxControlRowState(
        start_button_text = start_button_display_text(start_state.start_button_text),
        self_online = rememberPolledValue { self_online_kind_wrapper },
        self_online_text = getOnlineButtonText(rememberPolledValue { online_button_text_wrapper }),
        noise_enabled = (MainActivity.PREF__toxnoise_enabled_to_int_used_for_init == 1),
        network_health = rememberPolledValue { tox_network_health_level_wrapper },
        network_health_text = rememberPolledValue { tox_network_health_text_wrapper },
        group_health = rememberPolledValue { tox_group_health_level_wrapper },
        group_health_text = rememberPolledValue { tox_group_health_text_wrapper }
    )

    ToxControlRowLayout(
        modifier = modifier,
        state = state,
        onStartStop = ui_test_clickable("tox_start_stop") {
            if (start_state.tox_running_state == "running")
            {
                stop_tox(start_state)
            }
            else if (start_state.tox_running_state == "stopped")
            {
                start_tox_or_ask_for_password(start_state)
            }
        }
    )
}

/**
 * Starts Tox once when the app starts, if the user has switched that on.
 */
private fun auto_connect_on_app_start(start_state: ToxStartState)
{
    if (!globalstore.getApp_startup())
    {
        return
    }
    globalstore.setApp_startup(false)

    if (start_state.tox_running_state == "stopped")
    {
        if (global_prefs.getBoolean("main.auto_connect_tox_with_default_profile", false))
        {
            // HINT: the same as a click on the start button, the database can have a password
            start_tox_or_ask_for_password(start_state)
        }
    }
}

/**
 * The text on the start button in the language of the user. The start
 * state itself keeps the English words, other code compares them.
 */
fun start_button_display_text(state_text: String): String
{
    if (state_text == "start")
    {
        return i18n("ui.start_button.start")
    }
    if (state_text == "starting ...")
    {
        return i18n("ui.start_button.starting")
    }
    if (state_text == "stop")
    {
        return i18n("ui.start_button.stop")
    }
    if (state_text == "stopping ...")
    {
        return i18n("ui.start_button.stopping")
    }
    return state_text
}

private val SELF_ONLINE_BUTTON_WIDTH = 64.dp
private val SELF_ONLINE_DOT_SIZE = 12.dp
private val NOISE_BORDER_WIDTH = 3.dp

/**
 * Draws the start/stop button, the online state button and the health
 * button. All three have the same height. The start button takes the
 * width that the other two leave free. It only uses its parameters, so
 * its look can be changed without touching any Tox code.
 */
@Composable
fun ToxControlRowLayout(state: ToxControlRowState, onStartStop: () -> Unit, modifier: Modifier = Modifier)
{
    Row(modifier.wrapContentHeight(), Arrangement.spacedBy(TOP_BAR_CARD_PADDING),
        verticalAlignment = Alignment.CenterVertically) {
        AppButton(modifier = Modifier.weight(1f).height(TOP_BAR_CARD_CONTROL_HEIGHT), onClick = onStartStop) {
            AppText(state.start_button_text, maxLines = 1)
        }

        var noise_border_width = 0.dp
        var noise_border_color = Color.Transparent
        if (state.noise_enabled)
        {
            noise_border_width = NOISE_BORDER_WIDTH
            noise_border_color = AppTheme.colors.status.state_button_noise_border
        }
        Tooltip(text = state.self_online_text) {
            // HINT: the 2 buttons below only show a state, a click does nothing
            Button(
                modifier = Modifier.width(SELF_ONLINE_BUTTON_WIDTH).height(TOP_BAR_CARD_CONTROL_HEIGHT),
                shape = AppTheme.shapes.button,
                onClick = {},
                border = BorderStroke(noise_border_width, noise_border_color),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = AppTheme.colors.status.state_button_background
                ),
                enabled = false) {
                Box(modifier = Modifier.size(SELF_ONLINE_DOT_SIZE)
                    .background(self_online_color(state.self_online), CircleShape))
            }
        }

        Tooltip(text = "Tox Health: Net=" + state.network_health_text + " | Group=" + state.group_health_text) {
            // HINT: a plain box and not a Button. A Button draws a shadow and
            //       a highlight under the mouse, which looked broken on the
            //       two colors. A click on it does nothing anyway
            Row(modifier = Modifier.width(HEALTH_BUTTON_WIDTH)
                .height(TOP_BAR_CARD_CONTROL_HEIGHT)
                .clip(AppTheme.shapes.button)) {
                // left half: the health of the Tox network
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(health_color(state.network_health)))
                // right half: the health of the groups
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(health_color(state.group_health)))
            }
        }
    }
}

/**
 * The color of the "online" dot.
 */
fun self_online_color(kind: SelfOnlineKind): Color
{
    val colors = AppTheme.colors.status
    return when (kind)
    {
        SelfOnlineKind.OFFLINE -> colors.self_offline
        SelfOnlineKind.UDP -> colors.self_online_udp
        SelfOnlineKind.TCP -> colors.self_online_tcp
        SelfOnlineKind.TCP_TOR -> colors.self_online_tcp_tor
        SelfOnlineKind.UNKNOWN -> colors.self_online_unknown
    }
}

/**
 * The color for a health level.
 */
fun health_color(level: HealthLevel): Color
{
    val colors = AppTheme.colors.status
    return when (level)
    {
        HealthLevel.UNKNOWN -> colors.health_unknown
        HealthLevel.VERY_GOOD -> colors.health_very_good
        HealthLevel.GOOD -> colors.health_good
        HealthLevel.MEDIUM -> colors.health_medium
        HealthLevel.BAD -> colors.health_bad
        HealthLevel.VERY_BAD -> colors.health_very_bad
        HealthLevel.NONE -> colors.health_none
    }
}

// how often the top bar looks at the values that the Tox threads write
const val STATUS_POLL_INTERVAL_MS = 200L

/**
 * Returns the current result of [read] and keeps it up to date:
 * [read] is called again every STATUS_POLL_INTERVAL_MS and the UI is
 * drawn again when the result is different.
 */
@Composable
fun <T> rememberPolledValue(read: () -> T): T
{
    var value by remember { mutableStateOf(read()) }
    LaunchedEffect(Unit) {
        while (isActive)
        {
            val new_value = read()
            if (value != new_value)
            {
                value = new_value
            }
            delay(STATUS_POLL_INTERVAL_MS) // Non-blocking delay
        }
    }
    return value
}
