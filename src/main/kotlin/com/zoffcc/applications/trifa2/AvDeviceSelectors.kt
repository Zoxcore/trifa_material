@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import org.briarproject.briar.desktop.ui.Tooltip

/*
 * The six selectors at the top right: audio device and source, video device
 * and source, resolution and capture frames per second.
 *
 * A click on a selector opens a dialog with the possible values.
 * The chosen value is saved through avstatestore.state.
 */

private const val TAG = "trifa.AvDeviceSelector"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvDeviceSelectors()
{
    var expanded_a by remember { mutableStateOf(false) }
    var expanded_v by remember { mutableStateOf(false) }
    var expanded_as by remember { mutableStateOf(false) }
    var expanded_vs by remember { mutableStateOf(false) }
    var resolution_expanded by remember { mutableStateOf(false) }
    var capture_fps_expanded by remember { mutableStateOf(false) }
    val audio_in_devices by remember { mutableStateOf(ArrayList<String>()) }
    val audio_in_sources by remember { mutableStateOf(ArrayList<AVActivity.ffmpegav_descrid>()) }
    val video_in_devices by remember { mutableStateOf(ArrayList<String>()) }
    val video_in_sources by remember { mutableStateOf(ArrayList<AVActivity.ffmpegav_descrid>()) }
    val fps_int = avstatestore.state.video_capture_fps_get()
    var fps_info_str = "" + fps_int
    if (fps_int == -1)
    {
        fps_info_str = "Default"
    }

    fun sourceDisplayName(sources: ArrayList<AVActivity.ffmpegav_descrid>, selectedId: String?): String
    {
        if (selectedId == null || selectedId.isEmpty()) return ""
        val source = sources.firstOrNull { it != null && it.id == selectedId }
        if (source == null) return selectedId
        val id = source.id ?: selectedId
        val desc = source.description
        return if (desc == null || desc.isEmpty()) id else desc + " (" + id + ")"
    }

    val audio_source_display = sourceDisplayName(audio_in_sources, avstatestore.state.audio_in_source_get())
    val video_source_display = sourceDisplayName(video_in_sources, avstatestore.state.video_in_source_get())

    @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
    @Composable
    fun CompactSelectorRow(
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
                    .clip(RoundedCornerShape(8.dp))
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
                        fontSize = 10.sp
                    )
                    Text(
                        text = (value ?: "").ifEmpty { "None" },
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 14.sp,
                        fontSize = 12.sp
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

    Column(modifier = Modifier.randomDebugBorder()) {
        // 2-Column Grid Layout
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // LEFT COLUMN
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // 1. Audio Device (Top Left)
                CompactSelectorRow(icon = Icons.Filled.Mic, title = "Audio Device", value = avstatestore.state.audio_in_device_get()) {
                    avstatestore.state.ffmpeg_init_do()
                    val audio_in_devices_get = AVActivity.ffmpegav_get_audio_in_devices_wrapper()
                    println("ffmpeg audio in devices: " + audio_in_devices_get.size)
                    audio_in_devices.clear()
                    audio_in_devices.addAll(audio_in_devices_get)
                    expanded_a = true
                }
                // 3. Video Device (Middle Left)
                CompactSelectorRow(icon = Icons.Filled.Videocam, title = "Video Device", value = avstatestore.state.video_in_device_get()) {
                    avstatestore.state.ffmpeg_init_do()
                    val video_in_devices_get = AVActivity.ffmpegav_get_video_in_devices()
                    println("ffmpeg video in devices: " + video_in_devices_get.size)
                    video_in_devices.clear()
                    video_in_devices.addAll(video_in_devices_get)
                    expanded_v = true
                }
                // 5. Resolution (Bottom Left)
                CompactSelectorRow(icon = Icons.Filled.AspectRatio, title = "Resolution", value = avstatestore.state.video_in_resolution_get()) {
                    resolution_expanded = true
                }
            }
            // RIGHT COLUMN
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // 2. Audio Source (Top Right)
                CompactSelectorRow(icon = Icons.Filled.MusicNote, title = "Audio Source", value = audio_source_display) {
                    if ((avstatestore.state.audio_in_device_get() != null) && (avstatestore.state.audio_in_device_get() != ""))
                    {
                        avstatestore.state.ffmpeg_init_do()
                        var audio_in_sources_get: Array<AVActivity.ffmpegav_descrid> = emptyArray()
                        val tmp = AVActivity.ffmpegav_get_in_sources(avstatestore.state.audio_in_device_get(), 0)
                        if (tmp == null)
                        {
                            if (avstatestore.state.audio_in_device_get() == JAVA_AUDIO_IN_DEVICE_NAME)
                            {
                                val tmp0 = AVActivity.ffmpegav_descrid(); tmp0.id = "default"
                                val tmp2 = ArrayList<AVActivity.ffmpegav_descrid>(); tmp2.add(tmp0)
                                audio_in_sources_get = tmp2.toTypedArray()
                            } else
                            {
                                audio_in_sources_get = emptyArray()
                            }
                        } else if (avstatestore.state.audio_in_device_get() == JAVA_AUDIO_IN_DEVICE_NAME)
                        {
                            val tmp2 = ArrayList<AVActivity.ffmpegav_descrid>()
                            tmp.iterator().forEach() {
                                if ((it != null) && (it.id != null))
                                {
                                    tmp2.add(it)
                                }
                            }
                            val tmp0 = AVActivity.ffmpegav_descrid(); tmp0.id = "default"; tmp2.add(tmp0)
                            audio_in_sources_get = tmp2.toTypedArray()
                        } else
                        {
                            val tmp2 = ArrayList<AVActivity.ffmpegav_descrid>()
                            tmp.iterator().forEach() {
                                if ((it != null) && (it.id != null))
                                {
                                    tmp2.add(it)
                                }
                            }
                            audio_in_sources_get = tmp2.toTypedArray()
                        }
                        audio_in_sources.clear()
                        if (audio_in_sources_get.isNotEmpty())
                        {
                            println("ffmpeg audio in sources: " + audio_in_sources_get.size)
                            audio_in_sources.addAll(audio_in_sources_get)
                            expanded_as = true
                        }
                    }
                }
                // 4. Video Source (Middle Right)
                CompactSelectorRow(icon = Icons.Filled.Camera, title = "Video Source", value = video_source_display) {
                    if ((avstatestore.state.video_in_device_get() != null) && (avstatestore.state.video_in_device_get() != ""))
                    {
                        avstatestore.state.ffmpeg_init_do()
                        var video_in_sources_get: Array<AVActivity.ffmpegav_descrid> = emptyArray()
                        if (avstatestore.state.video_in_device_get() == "video4linux2,v4l2")
                        {
                            val tmp = AVActivity.ffmpegav_get_in_sources("v4l2", 1)
                            if (tmp == null)
                            {
                                video_in_sources_get = emptyArray()
                            } else
                            {
                                val tmp2 = ArrayList<AVActivity.ffmpegav_descrid>()
                                tmp.iterator().forEach() {
                                    if ((it != null) && (it.id != null))
                                    {
                                        tmp2.add(it)
                                    }
                                }
                                video_in_sources_get = tmp2.toTypedArray()
                            }
                        } else
                        {
                            val tmp = AVActivity.ffmpegav_get_in_sources(avstatestore.state.video_in_device_get(), 1)
                            if (tmp == null)
                            {
                                video_in_sources_get = emptyArray()
                            } else
                            {
                                val tmp2 = ArrayList<AVActivity.ffmpegav_descrid>()
                                tmp.iterator().forEach() {
                                    if ((it != null) && (it.id != null))
                                    {
                                        tmp2.add(it)
                                    }
                                }
                                video_in_sources_get = tmp2.toTypedArray()
                            }
                        }
                        Log.i(TAG, "video_in_device=" + avstatestore.state.video_in_device_get())
                        if (avstatestore.state.video_in_device_get() == "x11grab")
                        {
                            val tmp0 = AVActivity.ffmpegav_descrid(); tmp0.id = ":0.0"; video_in_sources_get += listOf(tmp0)
                            val tmp1 = AVActivity.ffmpegav_descrid(); tmp1.id = ":1.0"; video_in_sources_get += listOf(tmp1)
                            val tmp2 = AVActivity.ffmpegav_descrid(); tmp2.id = ":2.0"; video_in_sources_get += listOf(tmp2)
                            val tmp3 = AVActivity.ffmpegav_descrid(); tmp3.id = ":3.0"; video_in_sources_get += listOf(tmp3)
                            val tmp4 = AVActivity.ffmpegav_descrid(); tmp4.id = ":4.0"; video_in_sources_get += listOf(tmp4)
                            val tmp5 = AVActivity.ffmpegav_descrid(); tmp5.id = ":5.0"; video_in_sources_get += listOf(tmp5)
                        }
                        video_in_sources.clear()
                        if (video_in_sources_get.isNotEmpty())
                        {
                            println("ffmpeg video in sources: " + video_in_sources_get.size)
                            video_in_sources.addAll(video_in_sources_get)
                            expanded_vs = true
                        }
                    }
                }
                // 6. Capture FPS (Bottom Right)
                CompactSelectorRow(icon = Icons.Filled.Timer, title = "Capture FPS", value = fps_info_str) {
                    capture_fps_expanded = true
                }
            }
        }
        // ================= ALL DIALOGS =================
        if (expanded_a)
        {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { expanded_a = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                modifier = Modifier.padding(24.dp).wrapContentHeight().widthIn(max = 360.dp),
            ) {
                androidx.compose.material3.Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 6.dp, color = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(text = "Select Audio Device", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Text(text = "Choose an audio input device from the list below:", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                        val scrollState_a = rememberScrollState()
                        Row(modifier = Modifier.heightIn(max = 300.dp).padding(vertical = 4.dp)) {
                            Column(
                                modifier = Modifier.weight(1f).verticalScroll(scrollState_a),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (audio_in_devices.isNotEmpty())
                                {
                                    audio_in_devices.forEach { device ->
                                        if (device != null)
                                        {
                                            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                                avstatestore.state.audio_in_source_set(""); audio_in_sources.clear(); avstatestore.state.audio_in_device_set(device); expanded_a = false
                                            }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) { Text(text = device, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold) }
                                            }
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                    avstatestore.state.audio_in_source_set(""); audio_in_sources.clear(); avstatestore.state.audio_in_device_set(""); expanded_a = false
                                }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) { Text(text = "-none-", style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) }
                                }
                            }
                            CustomVerticalScrollbar(scrollState = scrollState_a, modifier = Modifier.padding(start = 4.dp))
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { androidx.compose.material3.TextButton(onClick = { expanded_a = false }) { Text(text = "Cancel", style = androidx.compose.material3.MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) } }
                    }
                }
            }
        }

        if (expanded_as)
        {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { expanded_as = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                modifier = Modifier.padding(24.dp).wrapContentHeight().widthIn(max = 360.dp),
            ) {
                androidx.compose.material3.Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 6.dp, color = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(text = "Select Audio Source", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Text(text = "Choose an audio source for the selected device:", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                        val scrollState_as = rememberScrollState()
                        Row(modifier = Modifier.heightIn(max = 300.dp).padding(vertical = 4.dp)) {
                            Column(
                                modifier = Modifier.weight(1f).verticalScroll(scrollState_as),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (audio_in_sources.isNotEmpty())
                                {
                                    audio_in_sources.forEach { source ->
                                        if (source != null)
                                        {
                                            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { avstatestore.state.audio_in_source_set(source.id); expanded_as = false }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) { Text(text = if (source.description.isEmpty()) source.id else source.description + " (" + source.id + ")", style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold) }
                                            }
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { avstatestore.state.audio_in_source_set(""); expanded_as = false }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) { Text(text = "-none-", style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) }
                                }
                            }
                            CustomVerticalScrollbar(scrollState = scrollState_as, modifier = Modifier.padding(start = 4.dp))
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { androidx.compose.material3.TextButton(onClick = { expanded_as = false }) { Text(text = "Cancel", style = androidx.compose.material3.MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) } }
                    }
                }
            }
        }

        if (expanded_v)
        {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { expanded_v = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                modifier = Modifier.padding(24.dp).wrapContentHeight().widthIn(max = 360.dp),
            ) {
                androidx.compose.material3.Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 6.dp, color = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(text = "Select Video Device", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Text(text = "Choose a video input device from the list below:", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                        val scrollState_v = rememberScrollState()
                        Row(modifier = Modifier.heightIn(max = 300.dp).padding(vertical = 4.dp)) {
                            Column(
                                modifier = Modifier.weight(1f).verticalScroll(scrollState_v),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (video_in_devices.isNotEmpty())
                                {
                                    video_in_devices.forEach { device ->
                                        if (device != null)
                                        {
                                            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { avstatestore.state.video_in_source_set(""); video_in_sources.clear(); avstatestore.state.video_in_device_set(device); expanded_v = false }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) { Text(text = device, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold) }
                                            }
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { avstatestore.state.video_in_source_set(""); video_in_sources.clear(); avstatestore.state.video_in_device_set(""); expanded_v = false }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) { Text(text = "-none-", style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) }
                                }
                            }
                            CustomVerticalScrollbar(scrollState = scrollState_v, modifier = Modifier.padding(start = 4.dp))
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { androidx.compose.material3.TextButton(onClick = { expanded_v = false }) { Text(text = "Cancel", style = androidx.compose.material3.MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) } }
                    }
                }
            }
        }

        if (expanded_vs)
        {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { expanded_vs = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                modifier = Modifier.padding(24.dp).wrapContentHeight().widthIn(max = 360.dp),
            ) {
                androidx.compose.material3.Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 6.dp, color = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(text = "Select Video Source", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Text(text = "Choose a video source for the selected device:", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                        val scrollState_vs = rememberScrollState()
                        Row(modifier = Modifier.heightIn(max = 300.dp).padding(vertical = 4.dp)) {
                            Column(
                                modifier = Modifier.weight(1f).verticalScroll(scrollState_vs),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (video_in_sources.isNotEmpty())
                                {
                                    video_in_sources.forEach { source ->
                                        if (source != null)
                                        {
                                            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { avstatestore.state.video_in_source_set(source.id); expanded_vs = false }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) { Text(text = if (source.description.isEmpty()) source.id else source.description + " (" + source.id + ")", style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold) }
                                            }
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { avstatestore.state.video_in_source_set(""); expanded_vs = false }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) { Text(text = "-none-", style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) }
                                }
                            }
                            CustomVerticalScrollbar(scrollState = scrollState_vs, modifier = Modifier.padding(start = 4.dp))
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { androidx.compose.material3.TextButton(onClick = { expanded_vs = false }) { Text(text = "Cancel", style = androidx.compose.material3.MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) } }
                    }
                }
            }
        }

        if (resolution_expanded)
        {
            val items = listOf("480x270", "640x360", "640x480", "480x640", "960x540", "720x720", "1024x768", "1280x720", "720x1280", "1080x1080", "1920x1080", "1080x1920")
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { resolution_expanded = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                modifier = Modifier.padding(24.dp).wrapContentHeight().widthIn(max = 360.dp),
            ) {
                androidx.compose.material3.Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 6.dp, color = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(text = "Select Resolution", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Text(text = "Choose the video capture resolution:", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                        val scrollState_res = rememberScrollState()
                        Row(modifier = Modifier.heightIn(max = 300.dp).padding(vertical = 4.dp)) {
                            Column(
                                modifier = Modifier.weight(1f).verticalScroll(scrollState_res),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items.forEach { res ->
                                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                        if (avstatestore.state.calling_state_get() != AVState.CALL_STATUS.CALL_STATUS_CALLING)
                                        {
                                            avstatestore.state.video_in_resolution_set(res)
                                        } else
                                        {
                                            SnackBarToast("Resolution change is only allowed when no call is active")
                                        }
                                        resolution_expanded = false
                                    }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) { Text(text = res, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) }
                                    }
                                }
                            }
                            CustomVerticalScrollbar(scrollState = scrollState_res, modifier = Modifier.padding(start = 4.dp))
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { androidx.compose.material3.TextButton(onClick = { resolution_expanded = false }) { Text(text = "Cancel", style = androidx.compose.material3.MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) } }
                    }
                }
            }
        }

        if (capture_fps_expanded)
        {
            val items_capture_fps = listOf(-1, 5, 10, 15, 20, 24, 25, 30, 60)
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { capture_fps_expanded = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                modifier = Modifier.padding(24.dp).wrapContentHeight().widthIn(max = 360.dp),
            ) {
                androidx.compose.material3.Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 6.dp, color = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(text = "Select Capture FPS", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Text(text = "Choose the video capture frame rate:", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                        val scrollState_fps = rememberScrollState()
                        Row(modifier = Modifier.heightIn(max = 300.dp).padding(vertical = 4.dp)) {
                            Column(
                                modifier = Modifier.weight(1f).verticalScroll(scrollState_fps),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items_capture_fps.forEach { fps ->
                                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                        try
                                        {
                                            avstatestore.state.video_capture_fps_set(fps)
                                        } catch (_: Exception)
                                        {
                                        }
                                        capture_fps_expanded = false
                                    }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) { Text(text = if (fps == -1) "Default" else "" + fps, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) }
                                    }
                                }
                            }
                            CustomVerticalScrollbar(scrollState = scrollState_fps, modifier = Modifier.padding(start = 4.dp))
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { androidx.compose.material3.TextButton(onClick = { capture_fps_expanded = false }) { Text(text = "Cancel", style = androidx.compose.material3.MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) } }
                    }
                }
            }
        }
    }
}
