@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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

/*
 * The first row of the top bar: the start/stop button, the online state
 * button and the health button.
 *
 * The texts come from ToxStatus.kt. The Tox threads write them there and
 * this row reads them a few times per second.
 */

private const val TAG = "trifa.TopBarToxControl"

@Composable
fun ToxControlRow(start_state: ToxStartState)
{
    Row(Modifier.wrapContentHeight(), Arrangement.spacedBy(5.dp)) {
        if (globalstore.getApp_startup())
        {
            Log.i(TAG, "XXXXXXXXX:00:" + globalstore.getApp_startup())
            globalstore.setApp_startup(false)
            Log.i(TAG, "XXXXXXXXX:11:" + globalstore.getApp_startup())

            if (start_state.tox_running_state == "stopped")
            {
                if (global_prefs.getBoolean("main.auto_connect_tox_with_default_profile", false))
                {
                    start_tox_core(start_state)
                }
            }
        }

        AppButton(modifier = Modifier.width(140.dp), onClick = ui_test_clickable("tox_start_stop") { // start/stop tox button
            if (start_state.tox_running_state == "running")
            {
                stop_tox(start_state)
            }
            else if (start_state.tox_running_state == "stopped")
            {
                start_tox_or_ask_for_password(start_state)
            }
        }) {
            Text(start_state.start_button_text)
        }
        // HINT: the Tox threads write these values (see ToxStatus.kt). They are plain
        //       variables, so the UI has to look at them again and again.
        val online_button_text = rememberPolledValue { online_button_text_wrapper }
        val online_button_color = rememberPolledValue { online_button_color_wrapper }
        val tox_network_health_text = rememberPolledValue { tox_network_health_text_wrapper }
        val tox_network_health_color = rememberPolledValue { tox_network_health_color_wrapper }
        val tox_gc_health_text = rememberPolledValue { tox_group_health_text_wrapper }
        val tox_gc_health_color = rememberPolledValue { tox_group_health_color_wrapper }

        Tooltip(text = getOnlineButtonText(online_button_text)) {
            // HINT: the 2 buttons below only show a state, a click does nothing
            Button( // self connection state button
                modifier = Modifier.width(85.dp),
                shape = AppTheme.shapes.button,
                onClick = {},
                border = BorderStroke(
                    if (MainActivity.PREF__toxnoise_enabled_to_int_used_for_init == 1)
                        3.dp
                    else
                        0.dp,
                    if (MainActivity.PREF__toxnoise_enabled_to_int_used_for_init == 1)
                        AppTheme.colors.status.state_button_noise_border
                    else
                        Color.Transparent
                ),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = AppTheme.colors.status.state_button_background
                ),
                enabled = false) {
                Box(modifier = Modifier.size(16.dp).border(1.dp,
                    AppTheme.colors.base.outline,
                    CircleShape).background(Color(online_button_color), CircleShape))
                // HINT: if you remove the next 2 lines, the button wont update!!
                val dummy = getOnlineButtonText(online_button_text)
                Text(text = dummy.take(0),
                    fontSize = AppTheme.text.micro)
            }
        }

        Tooltip(text = "Tox Health: Net=$tox_network_health_text | Group=$tox_gc_health_text") {
            Button(
                modifier = Modifier.width(35.dp), // No explicit height, just like the original
                shape = AppTheme.shapes.button,
                onClick = {},
                // Transparent so our inner Row handles the colors edge-to-edge
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                // Remove default padding so the colors touch the edges of the button
                contentPadding = PaddingValues(0.dp),
                enabled = true
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Ensure it respects the standard Material button minimum height
                        .heightIn(min = 36.dp)
                        // Clip to the button's rounded corners so colors don't poke out
                        .clip(MaterialTheme.shapes.small)
                ) {
                    // 1. The split colors: matches the exact size of the content Box below
                    Row(modifier = Modifier.matchParentSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(tox_network_health_color))
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(tox_gc_health_color))
                        )
                    }
                    // 2. The invisible content: defines the natural height exactly like your original code
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            val dummyNet = tox_network_health_text
                            Text(text = dummyNet.take(0), fontSize = AppTheme.text.micro, color = Color.Transparent)
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            val dummyGc = tox_gc_health_text
                            Text(text = dummyGc.take(0), fontSize = AppTheme.text.micro, color = Color.Transparent)
                        }
                    }
                }
            }
        }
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
