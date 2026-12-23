@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.AVState
import com.zoffcc.applications.trifa.AudioBar
import com.zoffcc.applications.trifa.AudioBar.audio_in_bar
import com.zoffcc.applications.trifa.AudioBar.audio_out_bar
import com.zoffcc.applications.trifa.HelperGeneric.ngc_video_frame_last_incoming_ts
import com.zoffcc.applications.trifa.SingleComponentAspectRatioKeeperLayout
import javax.swing.JPanel

/*
 * The two thin level bars for outgoing and incoming audio.
 * They are only drawn while a call or group video is active.
 */

@Composable
fun AudioLevelBars()
{
    Column(modifier = Modifier.randomDebugBorder().padding(4.dp)) {
        val current_callstate3 by avstatestorecallstate.stateFlow.collectAsState()
        val audio_bar_bgcolor = MaterialTheme.colors.background
        if ((current_callstate3.call_state == AVState.CALL_STATUS.CALL_STATUS_NONE) &&
            ((ngc_video_frame_last_incoming_ts + 2000) < System.currentTimeMillis()))
        {
            Box(modifier = Modifier.size(200.dp, 5.dp))
        } else
        {
            SwingPanel(
                modifier = Modifier.size(200.dp, 5.dp),
                factory = {
                    JPanel(SingleComponentAspectRatioKeeperLayout(), true).apply {
                        add(audio_out_bar)
                        AudioBar.set_bar_bgcolor(audio_bar_bgcolor.toArgb(), audio_out_bar)
                    }
                },
                update = { }
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        if ((current_callstate3.call_state == AVState.CALL_STATUS.CALL_STATUS_NONE) &&
            ((ngc_video_frame_last_incoming_ts + 2000) < System.currentTimeMillis()))
        {
            Box(modifier = Modifier.size(200.dp, 5.dp))
        } else
        {
            SwingPanel(
                modifier = Modifier.size(200.dp, 5.dp),
                factory = {
                    JPanel(SingleComponentAspectRatioKeeperLayout(), true).apply {
                        add(audio_in_bar)
                        AudioBar.set_bar_bgcolor(audio_bar_bgcolor.toArgb(), audio_in_bar)
                    }
                },
                update = { }
            )
        }
    }
}
