@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppIconButton
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
 *
 *     MainStatusBar        reads the stores and makes a StatusBarState
 *     MainStatusBarLayout  only draws what is in StatusBarState
 */

private val STATUS_BAR_START_PADDING = 5.dp
private val STATUS_BAR_ICON_BOX_WIDTH = 18.dp
private val STATUS_BAR_ICON_SIZE = 16.dp
private val STATUS_BAR_OS_NAME_GAP = 15.dp

/**
 * What the database icon says.
 */
enum class DatabaseLibState
{
    NOT_LOADED,
    PLAIN_SQLITE,
    SQLCIPHER_NO_PASSWORD,
    SQLCIPHER_ENCRYPTED
}

/**
 * Everything the status bar shows.
 */
class StatusBarState(
    val database: DatabaseLibState,
    val ffmpeg_lib_loaded: Boolean,
    // HINT: false on Windows, there is no JNI lib for notifications
    val show_notification_lib: Boolean,
    val notification_lib_loaded: Boolean,
    // HINT: the call statistics, each one is "" when there is nothing to show
    val call_stats: List<String>,
    val os_name_and_version: String
)

@Composable
fun MainStatusBar()
{
    val global_state by globalstore.stateFlow.collectAsState()

    var database = DatabaseLibState.PLAIN_SQLITE
    if (global_state.native_sqlite_type == SQLITE_TYPE.UNLOADED)
    {
        database = DatabaseLibState.NOT_LOADED
    }
    else if (global_state.native_sqlite_type == SQLITE_TYPE.SQLCIPHER)
    {
        database = DatabaseLibState.SQLCIPHER_ENCRYPTED
        if (db_password == db_password_unencrypted_default)
        {
            database = DatabaseLibState.SQLCIPHER_NO_PASSWORD
        }
    }

    val call_stats = ArrayList<String>()
    if (avstatestorecallstate.state.display_av_stats)
    {
        val capture by avstatestorevcapfpsstate.stateFlow.collectAsState()
        val play by avstatestorevplayfpsstate.stateFlow.collectAsState()
        call_stats.add(stat_text(" cap fps: ", capture.videocapfps_state, ""))
        call_stats.add(stat_text(" / BR: ", capture.videocap_enc_bitrate, ""))
        call_stats.add(stat_text("  |  play fps: ", play.videoplayfps_state, ""))
        call_stats.add(stat_text(" / BR: ", play.videocap_dec_bitrate, ""))
        call_stats.add(stat_text("  |  net RTT: ", play.network_rtt, " ms"))
        call_stats.add(stat_text("  |  play delay: ", play.play_delay, " ms"))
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

    MainStatusBarLayout(StatusBarState(
        database = database,
        ffmpeg_lib_loaded = global_state.native_ffmpegav_lib_loaded,
        show_notification_lib = (OperatingSystem.getCurrent() != OperatingSystem.WINDOWS),
        notification_lib_loaded = global_state.native_notification_lib_loaded,
        call_stats = call_stats,
        os_name_and_version = os_name_ver
    ))
}

/**
 * One call statistic as text, or "" when the value is 0 (not known).
 */
private fun stat_text(label: String, value: Number, unit: String): String
{
    if (value.toLong() == 0L)
    {
        return ""
    }
    return label + value + unit
}

/**
 * Draws the status bar. It only uses its parameter.
 */
@Composable
fun MainStatusBarLayout(state: StatusBarState)
{
    Row(
        modifier = Modifier.randomDebugBorder().height(AppTheme.sizes.main_status_bar_height).fillMaxWidth(),
        verticalAlignment = Alignment.Bottom)
    {
        Spacer(modifier = Modifier.width(STATUS_BAR_START_PADDING))

        var database_tooltip = "regular sqlite database"
        var database_icon = Icons.Filled.Info
        var database_tint = AppTheme.colors.base.icon_inactive
        if (state.database == DatabaseLibState.NOT_LOADED)
        {
            database_tooltip = "sqlite lib not yet loaded"
            database_icon = Icons.Filled.Downloading
        }
        else if (state.database == DatabaseLibState.SQLCIPHER_NO_PASSWORD)
        {
            database_tooltip = "using sqlcipher"
            database_icon = Icons.Filled.SafetyCheck
            database_tint = AppTheme.colors.status.database_not_encrypted
        }
        else if (state.database == DatabaseLibState.SQLCIPHER_ENCRYPTED)
        {
            database_tooltip = "using sqlcipher"
            database_icon = Icons.Filled.SafetyCheck
            database_tint = AppTheme.colors.status.database_encrypted
        }
        StatusBarIcon(database_tooltip, database_icon, database_tint)

        StatusBarLibIcon("ffmpeg AV JNI lib", state.ffmpeg_lib_loaded)
        if (state.show_notification_lib)
        {
            StatusBarLibIcon("Notification JNI lib", state.notification_lib_loaded)
        }

        for (stat in state.call_stats)
        {
            StatusBarText(stat)
        }

        Spacer(modifier = Modifier.width(STATUS_BAR_OS_NAME_GAP))
        StatusBarText(state.os_name_and_version)
    }
}

/**
 * The icon of a native library: an info icon when it is loaded, a
 * warning icon when it is not.
 */
@Composable
private fun StatusBarLibIcon(lib_name: String, loaded: Boolean)
{
    if (loaded)
    {
        StatusBarIcon(lib_name + " loaded", Icons.Filled.Info, AppTheme.colors.base.icon_inactive)
    }
    else
    {
        StatusBarIcon(lib_name + " not loaded", Icons.Filled.Error, AppTheme.colors.base.icon_warning)
    }
}

@Composable
private fun StatusBarIcon(tooltip: String, icon: ImageVector, tint: Color)
{
    Tooltip(
        modifier = Modifier.randomDebugBorder().width(STATUS_BAR_ICON_BOX_WIDTH),
        text = tooltip,
        textcolor = AppTheme.colors.base.tooltip_text) {
        AppIconButton(
            icon = icon,
            iconSize = STATUS_BAR_ICON_SIZE,
            enabled = false,
            iconTint = tint,
            contentDescription = "",
            onClick = {},
        )
    }
}

@Composable
private fun StatusBarText(text: String)
{
    AppText(text,
        fontSize = AppTheme.text.small,
        maxLines = 1)
}
