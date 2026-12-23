@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.components.AppIconButton
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SafetyCheck
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.HelperGeneric.get_java_os_name
import com.zoffcc.applications.trifa.HelperGeneric.get_java_os_version
import com.zoffcc.applications.trifa.MainActivity.Companion.db_password
import com.zoffcc.applications.trifa.MainActivity.Companion.db_password_unencrypted_default
import com.zoffcc.applications.trifa.OperatingSystem
import com.zoffcc.applications.trifa.SQLITE_TYPE
import kotlinx.coroutines.delay
import com.zoffcc.applications.trifa.ui.Tooltip

/*
 * The thin line at the bottom of the main window.
 *
 * It shows which native libraries are loaded (database, audio/video, notifications),
 * optional call statistics, and the operating system.
 */

@Composable
fun MainStatusBar()
{
    Row(
        modifier = Modifier.randomDebugBorder().height(AppTheme.sizes.main_status_bar_height).fillMaxWidth(),
        verticalAlignment = Alignment.Bottom)
    {
        Spacer(modifier = Modifier.width(5.dp))
        val globalstore2 by globalstore.stateFlow.collectAsState()
        Tooltip(
            modifier = Modifier.randomDebugBorder().width(18.dp),
            text = if (globalstore2.native_sqlite_type == SQLITE_TYPE.SQLCIPHER) "using sqlcipher"
            else if (globalstore2.native_sqlite_type == SQLITE_TYPE.UNLOADED) "sqlite lib not yet loaded"
            else "regular sqlite database",
            textcolor = AppTheme.colors.base.tooltip_text) {
            AppIconButton(
                modifier = Modifier.padding(vertical = 0.dp),
                icon = if (globalstore2.native_sqlite_type == SQLITE_TYPE.SQLCIPHER) Icons.Filled.SafetyCheck
                    else if (globalstore2.native_sqlite_type == SQLITE_TYPE.UNLOADED) Icons.Filled.Downloading
                    else Icons.Filled.Info,
                iconSize = 16.dp,
                enabled = false,
                iconTint = if (globalstore2.native_sqlite_type == SQLITE_TYPE.SQLCIPHER) {
                    if (db_password == db_password_unencrypted_default) {
                        AppTheme.colors.status.database_not_encrypted
                    }
                    else
                    {
                        AppTheme.colors.status.database_encrypted
                    }
                }
                    else if (globalstore2.native_sqlite_type == SQLITE_TYPE.UNLOADED) AppTheme.colors.base.icon_inactive
                    else AppTheme.colors.base.icon_inactive,
                contentDescription = "",
                onClick = {},
            )
        }
        Tooltip(
            modifier = Modifier.randomDebugBorder().width(18.dp),
            text = if (globalstore2.native_ffmpegav_lib_loaded) "ffmpeg AV JNI lib loaded"
        else "ffmpeg AV JNI lib not loaded",
            textcolor = AppTheme.colors.base.tooltip_text) {
            AppIconButton(
                modifier = Modifier.padding(vertical = 0.dp),
                icon = if (globalstore2.native_ffmpegav_lib_loaded) Icons.Filled.Info else Icons.Filled.Error,
                iconSize = 16.dp,
                enabled = false,
                iconTint = if (globalstore2.native_ffmpegav_lib_loaded) AppTheme.colors.base.icon_inactive else AppTheme.colors.base.icon_warning,
                contentDescription = "",
                onClick = {},
            )
        }
        // HINT: on Windows we do NOT have a JNI lib for notifications. java can handle it just fine.
        if (OperatingSystem.getCurrent() != OperatingSystem.WINDOWS)
        {
            Tooltip(
                modifier = Modifier.randomDebugBorder().width(18.dp),
                text = if (globalstore2.native_notification_lib_loaded) "Notification JNI lib loaded"
            else "Notification JNI lib not loaded",
                textcolor = AppTheme.colors.base.tooltip_text) {
                AppIconButton(
                    modifier = Modifier.padding(vertical = 0.dp),
                    icon = if (globalstore2.native_notification_lib_loaded) Icons.Filled.Info else Icons.Filled.Error,
                    iconSize = 16.dp,
                    enabled = false,
                    iconTint = if (globalstore2.native_notification_lib_loaded) AppTheme.colors.base.icon_inactive else AppTheme.colors.base.icon_warning,
                    contentDescription = "",
                    onClick = {},
                )
            }
        }

        if (avstatestorecallstate.state.display_av_stats)
        {
            val current_vicfps_state by avstatestorevcapfpsstate.stateFlow.collectAsState()
            Text(if (current_vicfps_state.videocapfps_state == 0) "" else (" cap fps: " + current_vicfps_state.videocapfps_state),
                fontSize = AppTheme.text.small,
                maxLines = 1)
            Text(if (current_vicfps_state.videocap_enc_bitrate == 0) "" else (" / BR: " + current_vicfps_state.videocap_enc_bitrate),
                fontSize = AppTheme.text.small,
                maxLines = 1)

            val current_vplayfps_state by avstatestorevplayfpsstate.stateFlow.collectAsState()
            Text(if (current_vplayfps_state.videoplayfps_state == 0) "" else ("  |  play fps: " + current_vplayfps_state.videoplayfps_state),
                fontSize = AppTheme.text.small,
                maxLines = 1)
            Text(if (current_vplayfps_state.videocap_dec_bitrate == 0) "" else (" / BR: " + current_vplayfps_state.videocap_dec_bitrate),
                fontSize = AppTheme.text.small,
                maxLines = 1)
            Text(if (current_vplayfps_state.network_rtt == 0) "" else ("  |  net RTT: " + current_vplayfps_state.network_rtt + " ms"),
                fontSize = AppTheme.text.small,
                maxLines = 1)
            Text(if (current_vplayfps_state.play_delay == 0) "" else ("  |  play delay: " + current_vplayfps_state.play_delay + " ms"),
                fontSize = AppTheme.text.small,
                maxLines = 1)
        }

        var os_name_ver = ""
        try
        {
            os_name_ver = "" + get_java_os_name() + " " + get_java_os_version()
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("MainStatusBar.kt:MainStatusBar", e)
        }
        Spacer(modifier = Modifier.width(15.dp))
        Text(os_name_ver,
            fontSize = AppTheme.text.small,
            maxLines = 1)
    }
}
