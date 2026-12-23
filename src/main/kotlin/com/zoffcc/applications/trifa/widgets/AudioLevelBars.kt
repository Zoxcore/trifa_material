@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.AudioBar
import com.zoffcc.applications.trifa.AudioBar.audio_in_bar
import com.zoffcc.applications.trifa.AudioBar.audio_out_bar
import com.zoffcc.applications.trifa.SingleComponentAspectRatioKeeperLayout
import javax.swing.JPanel

// HINT: sizes that only this file uses
private val AUDIO_LEVEL_BAR_HEIGHT = 5.dp
private val AUDIO_LEVEL_BAR_WIDTH = 200.dp

/*
 * The two thin level bars for outgoing and incoming audio.
 * They are only drawn while a call or group video is active.
 */

@Composable
fun AudioLevelBars()
{
    Column(modifier = Modifier.randomDebugBorder().padding(AppTheme.spacing.extra_small)) {
        val current_callstate3 by avstatestorecallstate.stateFlow.collectAsState()
        val audio_bar_bgcolor = MaterialTheme.colorScheme.background
        if (no_call_and_no_group_video(current_callstate3.call_state))
        {
            Box(modifier = Modifier.size(AUDIO_LEVEL_BAR_WIDTH, AUDIO_LEVEL_BAR_HEIGHT))
        } else
        {
            SwingPanel(
                modifier = Modifier.size(AUDIO_LEVEL_BAR_WIDTH, AUDIO_LEVEL_BAR_HEIGHT),
                factory = {
                    JPanel(SingleComponentAspectRatioKeeperLayout(), true).apply {
                        add(audio_out_bar)
                        AudioBar.set_bar_bgcolor(audio_bar_bgcolor.toArgb(), audio_out_bar)
                    }
                },
                update = { }
            )
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.extra_small_plus))
        if (no_call_and_no_group_video(current_callstate3.call_state))
        {
            Box(modifier = Modifier.size(AUDIO_LEVEL_BAR_WIDTH, AUDIO_LEVEL_BAR_HEIGHT))
        } else
        {
            SwingPanel(
                modifier = Modifier.size(AUDIO_LEVEL_BAR_WIDTH, AUDIO_LEVEL_BAR_HEIGHT),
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
