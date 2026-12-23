@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.zoffcc.applications.ffmpegav.AVActivity
import com.zoffcc.applications.ffmpegav.AVActivity.JAVA_AUDIO_IN_DEVICE_NAME
import com.zoffcc.applications.trifa.AVState
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.TAG
import com.zoffcc.applications.trifa.ui.Tooltip

/*
 * The six selectors at the top right: audio device and source, video device
 * and source, resolution and capture frames per second.
 *
 * A click on a selector opens a dialog with the possible values.
 * The chosen value is saved through avstatestore.state.
 */

private const val TAG = "trifa.AvDeviceSelector"

// the video sizes the user can pick for the camera
val AV_VIDEO_RESOLUTIONS = listOf("480x270", "640x360", "640x480", "480x640", "960x540", "720x720", "1024x768", "1280x720", "720x1280", "1080x1080", "1920x1080", "1080x1920")
// "let the camera decide" is saved as this number
const val AV_CAPTURE_FPS_DEFAULT = -1
// the camera frame rates the user can pick
val AV_CAPTURE_FPS_VALUES = listOf(AV_CAPTURE_FPS_DEFAULT, 5, 10, 15, 20, 24, 25, 30, 60)
// the names ffmpeg uses for the Linux camera device and for grabbing the X11 screen
const val AV_DEVICE_NAME_V4L2_LONG = "video4linux2,v4l2"
const val AV_DEVICE_NAME_V4L2_SHORT = "v4l2"
const val AV_DEVICE_NAME_X11GRAB = "x11grab"
// the X11 displays that are offered for screen grabbing
val AV_X11GRAB_DISPLAYS = listOf(":0.0", ":1.0", ":2.0", ":3.0", ":4.0", ":5.0")
// the source name of the Java audio fallback device
const val AV_JAVA_AUDIO_SOURCE_DEFAULT = "default"
// ffmpeg wants to know if it should list audio (0) or video (1) sources
const val AV_SOURCE_KIND_AUDIO = 0
const val AV_SOURCE_KIND_VIDEO = 1
// the text of the entry that selects nothing
const val AV_NONE_TEXT = "-none-"
val AV_SELECTION_DIALOG_MAX_WIDTH = 360.dp
val AV_SELECTION_DIALOG_MAX_LIST_HEIGHT = 300.dp

/**
 * Which of the six selection dialogs is open. Only one can be open at a time.
 */
private enum class AvSelector
{
    NONE, AUDIO_DEVICE, AUDIO_SOURCE, VIDEO_DEVICE, VIDEO_SOURCE, RESOLUTION, CAPTURE_FPS
}

/**
 * One line in a selection dialog.
 * [single_line] cuts a long text with "..." instead of wrapping it.
 * [onPick] runs when the user clicks the line.
 */
class AvSelectionOption(val text: String, val single_line: Boolean, val onPick: () -> Unit)

/**
 * The text a source selector shows: "description (id)", or only the id.
 */
fun av_source_display_name(sources: ArrayList<AVActivity.ffmpegav_descrid>, selectedId: String?): String
{
    if (selectedId == null || selectedId.isEmpty())
    {
        return ""
    }
    val source = sources.firstOrNull { it.id == selectedId }
    if (source == null)
    {
        return selectedId
    }
    val id = source.id ?: selectedId
    return av_source_text(source.description, id)
}

/**
 * "description (id)", or only the id if there is no description.
 */
fun av_source_text(description: String?, id: String): String
{
    if (description == null || description.isEmpty())
    {
        return id
    }
    return description + " (" + id + ")"
}

/**
 * Makes a source entry that only has an id.
 */
fun av_source_with_id(id: String): AVActivity.ffmpegav_descrid
{
    val source = AVActivity.ffmpegav_descrid()
    source.id = id
    return source
}

/**
 * Copies the usable entries of what ffmpeg returned. ffmpeg can return
 * null, and entries can be null or have no id.
 */
fun av_usable_sources(sources: Array<AVActivity.ffmpegav_descrid?>?): ArrayList<AVActivity.ffmpegav_descrid>
{
    val result = ArrayList<AVActivity.ffmpegav_descrid>()
    if (sources == null)
    {
        return result
    }
    for (source in sources)
    {
        if ((source != null) && (source.id != null))
        {
            result.add(source)
        }
    }
    return result
}

/**
 * The audio sources of an audio device.
 */
fun av_load_audio_sources(audio_device: String?): ArrayList<AVActivity.ffmpegav_descrid>
{
    val result = av_usable_sources(AVActivity.ffmpegav_get_in_sources(audio_device, AV_SOURCE_KIND_AUDIO))
    if (audio_device == JAVA_AUDIO_IN_DEVICE_NAME)
    {
        // HINT: the Java fallback device always has the source "default"
        result.add(av_source_with_id(AV_JAVA_AUDIO_SOURCE_DEFAULT))
    }
    return result
}

/**
 * The video sources of a video device.
 */
fun av_load_video_sources(video_device: String?): ArrayList<AVActivity.ffmpegav_descrid>
{
    var ffmpeg_device_name = video_device
    if (video_device == AV_DEVICE_NAME_V4L2_LONG)
    {
        ffmpeg_device_name = AV_DEVICE_NAME_V4L2_SHORT
    }
    val result = av_usable_sources(AVActivity.ffmpegav_get_in_sources(ffmpeg_device_name, AV_SOURCE_KIND_VIDEO))
    Log.i(TAG, "video_in_device=" + video_device)
    if (video_device == AV_DEVICE_NAME_X11GRAB)
    {
        // HINT: ffmpeg can not list the X11 displays, so offer the usual ones
        for (display in AV_X11GRAB_DISPLAYS)
        {
            result.add(av_source_with_id(display))
        }
    }
    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvDeviceSelectors()
{
    var open_selector by remember { mutableStateOf(AvSelector.NONE) }
    val close_dialog = { open_selector = AvSelector.NONE }
    // HINT: these lists are filled right before a dialog opens.
    //       The device lists come from native code and can contain null entries.
    val audio_in_devices = remember { ArrayList<String?>() }
    val audio_in_sources = remember { ArrayList<AVActivity.ffmpegav_descrid>() }
    val video_in_devices = remember { ArrayList<String?>() }
    val video_in_sources = remember { ArrayList<AVActivity.ffmpegav_descrid>() }

    val audio_source_display = av_source_display_name(audio_in_sources, avstatestore.state.audio_in_source_get())
    val video_source_display = av_source_display_name(video_in_sources, avstatestore.state.video_in_source_get())
    val fps_int = avstatestore.state.video_capture_fps_get()
    var fps_info_str = "" + fps_int
    if (fps_int == AV_CAPTURE_FPS_DEFAULT)
    {
        fps_info_str = "Default"
    }

    Column(modifier = Modifier.randomDebugBorder()) {
        // 2-Column Grid Layout
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // LEFT COLUMN
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactSelectorRow(icon = Icons.Filled.Mic, title = "Audio Device", value = avstatestore.state.audio_in_device_get()) {
                    avstatestore.state.ffmpeg_init_do()
                    val audio_in_devices_get = AVActivity.ffmpegav_get_audio_in_devices_wrapper()
                    println("ffmpeg audio in devices: " + audio_in_devices_get.size)
                    audio_in_devices.clear()
                    audio_in_devices.addAll(audio_in_devices_get)
                    open_selector = AvSelector.AUDIO_DEVICE
                }
                CompactSelectorRow(icon = Icons.Filled.Videocam, title = "Video Device", value = avstatestore.state.video_in_device_get()) {
                    avstatestore.state.ffmpeg_init_do()
                    val video_in_devices_get = AVActivity.ffmpegav_get_video_in_devices()
                    println("ffmpeg video in devices: " + video_in_devices_get.size)
                    video_in_devices.clear()
                    video_in_devices.addAll(video_in_devices_get)
                    open_selector = AvSelector.VIDEO_DEVICE
                }
                CompactSelectorRow(icon = Icons.Filled.AspectRatio, title = "Resolution", value = avstatestore.state.video_in_resolution_get()) {
                    open_selector = AvSelector.RESOLUTION
                }
            }
            // RIGHT COLUMN
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactSelectorRow(icon = Icons.Filled.MusicNote, title = "Audio Source", value = audio_source_display) {
                    val audio_device = avstatestore.state.audio_in_device_get()
                    if ((audio_device != null) && (audio_device != ""))
                    {
                        avstatestore.state.ffmpeg_init_do()
                        val audio_in_sources_get = av_load_audio_sources(audio_device)
                        audio_in_sources.clear()
                        // HINT: with no sources there is nothing to pick, so the dialog stays closed
                        if (audio_in_sources_get.isNotEmpty())
                        {
                            println("ffmpeg audio in sources: " + audio_in_sources_get.size)
                            audio_in_sources.addAll(audio_in_sources_get)
                            open_selector = AvSelector.AUDIO_SOURCE
                        }
                    }
                }
                CompactSelectorRow(icon = Icons.Filled.Camera, title = "Video Source", value = video_source_display) {
                    val video_device = avstatestore.state.video_in_device_get()
                    if ((video_device != null) && (video_device != ""))
                    {
                        avstatestore.state.ffmpeg_init_do()
                        val video_in_sources_get = av_load_video_sources(video_device)
                        video_in_sources.clear()
                        // HINT: with no sources there is nothing to pick, so the dialog stays closed
                        if (video_in_sources_get.isNotEmpty())
                        {
                            println("ffmpeg video in sources: " + video_in_sources_get.size)
                            video_in_sources.addAll(video_in_sources_get)
                            open_selector = AvSelector.VIDEO_SOURCE
                        }
                    }
                }
                CompactSelectorRow(icon = Icons.Filled.Timer, title = "Capture FPS", value = fps_info_str) {
                    open_selector = AvSelector.CAPTURE_FPS
                }
            }
        }

        // ================= the dialog of the open selector =================
        val options = ArrayList<AvSelectionOption>()
        when (open_selector)
        {
            AvSelector.NONE ->
            {
            }
            AvSelector.AUDIO_DEVICE ->
            {
                for (device in audio_in_devices)
                {
                    if (device != null)
                    {
                        options.add(AvSelectionOption(text = device, single_line = false, onPick = {
                            // HINT: a new device has other sources, so forget the selected source
                            avstatestore.state.audio_in_source_set("")
                            audio_in_sources.clear()
                            avstatestore.state.audio_in_device_set(device)
                        }))
                    }
                }
                options.add(AvSelectionOption(text = AV_NONE_TEXT, single_line = true, onPick = {
                    avstatestore.state.audio_in_source_set("")
                    audio_in_sources.clear()
                    avstatestore.state.audio_in_device_set("")
                }))
                AvSelectionDialog(title = "Select Audio Device", hint = "Choose an audio input device from the list below:",
                    options = options, onDismiss = close_dialog)
            }
            AvSelector.AUDIO_SOURCE ->
            {
                for (source in audio_in_sources)
                {
                    options.add(AvSelectionOption(text = av_source_text(source.description, source.id), single_line = false, onPick = {
                        avstatestore.state.audio_in_source_set(source.id)
                    }))
                }
                options.add(AvSelectionOption(text = AV_NONE_TEXT, single_line = true, onPick = {
                    avstatestore.state.audio_in_source_set("")
                }))
                AvSelectionDialog(title = "Select Audio Source", hint = "Choose an audio source for the selected device:",
                    options = options, onDismiss = close_dialog)
            }
            AvSelector.VIDEO_DEVICE ->
            {
                for (device in video_in_devices)
                {
                    if (device != null)
                    {
                        options.add(AvSelectionOption(text = device, single_line = false, onPick = {
                            // HINT: a new device has other sources, so forget the selected source
                            avstatestore.state.video_in_source_set("")
                            video_in_sources.clear()
                            avstatestore.state.video_in_device_set(device)
                        }))
                    }
                }
                options.add(AvSelectionOption(text = AV_NONE_TEXT, single_line = true, onPick = {
                    avstatestore.state.video_in_source_set("")
                    video_in_sources.clear()
                    avstatestore.state.video_in_device_set("")
                }))
                AvSelectionDialog(title = "Select Video Device", hint = "Choose a video input device from the list below:",
                    options = options, onDismiss = close_dialog)
            }
            AvSelector.VIDEO_SOURCE ->
            {
                for (source in video_in_sources)
                {
                    options.add(AvSelectionOption(text = av_source_text(source.description, source.id), single_line = false, onPick = {
                        avstatestore.state.video_in_source_set(source.id)
                    }))
                }
                options.add(AvSelectionOption(text = AV_NONE_TEXT, single_line = true, onPick = {
                    avstatestore.state.video_in_source_set("")
                }))
                AvSelectionDialog(title = "Select Video Source", hint = "Choose a video source for the selected device:",
                    options = options, onDismiss = close_dialog)
            }
            AvSelector.RESOLUTION ->
            {
                for (resolution in AV_VIDEO_RESOLUTIONS)
                {
                    options.add(AvSelectionOption(text = resolution, single_line = true, onPick = {
                        if (avstatestore.state.calling_state_get() != AVState.CALL_STATUS.CALL_STATUS_CALLING)
                        {
                            avstatestore.state.video_in_resolution_set(resolution)
                        }
                        else
                        {
                            SnackBarToast("Resolution change is only allowed when no call is active")
                        }
                    }))
                }
                AvSelectionDialog(title = "Select Resolution", hint = "Choose the video capture resolution:",
                    options = options, onDismiss = close_dialog)
            }
            AvSelector.CAPTURE_FPS ->
            {
                for (fps in AV_CAPTURE_FPS_VALUES)
                {
                    var fps_text = "" + fps
                    if (fps == AV_CAPTURE_FPS_DEFAULT)
                    {
                        fps_text = "Default"
                    }
                    options.add(AvSelectionOption(text = fps_text, single_line = true, onPick = {
                        try
                        {
                            avstatestore.state.video_capture_fps_set(fps)
                        }
                        catch (e: Exception)
                        {
                            IgnoredErrors.log("AvDeviceSelectors.kt:AvDeviceSelectors", e)
                        }
                    }))
                }
                AvSelectionDialog(title = "Select Capture FPS", hint = "Choose the video capture frame rate:",
                    options = options, onDismiss = close_dialog)
            }
        }
    }
}

/**
 * A dialog with a title, a hint, a list of lines to pick from and a Cancel button.
 * A click on a line runs its onPick and then closes the dialog with [onDismiss].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AvSelectionDialog(title: String, hint: String, options: List<AvSelectionOption>, onDismiss: () -> Unit)
{
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(24.dp).wrapContentHeight().widthIn(max = AV_SELECTION_DIALOG_MAX_WIDTH),
    ) {
        androidx.compose.material3.Surface(shape = AppTheme.shapes.sheet, tonalElevation = 6.dp, color = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(text = title, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Text(text = hint, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                val scroll_state = rememberScrollState()
                Row(modifier = Modifier.heightIn(max = AV_SELECTION_DIALOG_MAX_LIST_HEIGHT).padding(vertical = 4.dp)) {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(scroll_state),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (option in options)
                        {
                            AvSelectionDialogLine(option = option, onDismiss = onDismiss)
                        }
                    }
                    CustomVerticalScrollbar(scrollState = scroll_state, modifier = Modifier.padding(start = 4.dp))
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    androidx.compose.material3.TextButton(onClick = onDismiss) {
                        Text(text = "Cancel", style = androidx.compose.material3.MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * One clickable line of a selection dialog.
 */
@Composable
private fun AvSelectionDialogLine(option: AvSelectionOption, onDismiss: () -> Unit)
{
    Row(
        modifier = Modifier.fillMaxWidth().clip(AppTheme.shapes.large).clickable {
            option.onPick()
            onDismiss()
        }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (option.single_line)
            {
                Text(text = option.text, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            }
            else
            {
                Text(text = option.text, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * One selector in the top bar: an icon, a small title, the current value
 * and an arrow button that opens the dialog.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun CompactSelectorRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String?,
    onClick: () -> Unit
)
{
    Tooltip(text = (value ?: "").ifEmpty { "None" })
    {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(AppTheme.shapes.medium)
                .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                .padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    lineHeight = 12.sp,
                    fontSize = AppTheme.text.very_small
                )
                Text(
                    text = (value ?: "").ifEmpty { "None" },
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp,
                    fontSize = AppTheme.text.caption
                )
            }
            androidx.compose.material3.IconButton(
                onClick = onClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Select",
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
