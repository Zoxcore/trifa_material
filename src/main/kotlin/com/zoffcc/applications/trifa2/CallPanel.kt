@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.material.LocalContentAlpha
import androidx.compose.material.LocalContentColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.RawOff
import androidx.compose.material.icons.filled.VideoLabel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import com.zoffcc.applications.ffmpegav.AVActivity
import com.zoffcc.applications.trifa.AVState
import com.zoffcc.applications.trifa.FriendAlias
import com.zoffcc.applications.trifa.HelperGeneric.ngc_video_frame_last_incoming_ts
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__audio_input_filter
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__do_not_sync_av
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__v4l2_capture_force_mjpeg
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__video_bitrate_mode
import com.zoffcc.applications.trifa.MainActivity.Companion.accept_incoming_av_call
import com.zoffcc.applications.trifa.MainActivity.Companion.decline_incoming_av_call
import com.zoffcc.applications.trifa.MainActivity.Companion.set_toxav_video_sending_quality
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_name
import com.zoffcc.applications.trifa.MainActivity.Companion.toxav_option_set
import com.zoffcc.applications.trifa.TAG
import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.VideoBox
import org.briarproject.briar.desktop.ui.Tooltip

/*
 * The call area in the top bar.
 *
 * Incoming call: shows who calls, with an accept and a decline button.
 * Otherwise:     shows the incoming video, the small call option icons and our own video.
 */

private const val TAG = "trifa.CallPanel"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CallPanel(videoInProcessor: VideoStreamProcessor)
{
    val current_callstate2 by avstatestorecallstate.stateFlow.collectAsState()
    when (current_callstate2.call_state)
    {
        AVState.CALL_STATUS.CALL_STATUS_INCOMING ->
        {
            IncomingCallBox()
        }
        AVState.CALL_STATUS.CALL_STATUS_NONE,
        AVState.CALL_STATUS.CALL_STATUS_CALLING,
        AVState.CALL_STATUS.CALL_STATUS_ENDING ->
        {
            Row(modifier = Modifier.randomDebugBorder().padding(3.dp)) {
                IncomingVideoBox(call_state = current_callstate2.call_state, videoInProcessor = videoInProcessor)
                CallOptionIcons()
                OwnVideoBox(call_state = current_callstate2.call_state)
            }
        }
    }
}

@Composable
private fun IncomingCallBox()
{
    Row() {
        Column(modifier = Modifier.fillMaxHeight(1.0f).width(400.dp)
            .padding(10.dp)
            .dashedBorder(color = Color.Red,
                strokeWidth = 5.dp,
                cornerRadiusDp = 25.dp)) {
            Row(modifier = Modifier.padding(15.dp)) {
                Spacer(Modifier.size(2.dp).weight(0.3f))
                var fname: String? = ""
                try
                {
                    val call_pubkey = avstatestore.state.call_with_friend_pubkey_get()
                    fname = FriendAlias.display_name(call_pubkey, tox_friend_get_name(tox_friend_by_public_key(call_pubkey)))
                } catch (_: Exception)
                {
                }
                var text_value = "incoming Call"
                if ((fname != null) && (fname != ""))
                {
                    text_value = "incoming Call from: " + fname
                }
                Text(modifier = Modifier.align(Alignment.CenterVertically),
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    text = text_value)
                Spacer(Modifier.size(2.dp).weight(0.3f))
            }
            Row(modifier = Modifier.padding(15.dp)) {
                Spacer(Modifier.width(70.dp))
                IconButton(
                    icon = Icons.Filled.Check,
                    iconTint = Color.Green,
                    iconSize = 30.dp,
                    contentDescription = "start",
                    onClick = {
                        val calling_friend_pk = avstatestore.state.call_with_friend_pubkey_get()
                        if (calling_friend_pk != null)
                        {
                            accept_incoming_av_call(calling_friend_pk)
                        }
                    }
                )
                Spacer(Modifier.width(2.dp).weight(0.3f))
                IconButton(
                    icon = Icons.Filled.Cancel,
                    iconTint = Color.Red,
                    iconSize = 30.dp,
                    contentDescription = "cancel",
                    onClick = {
                        if (avstatestore.state.call_with_friend_pubkey_get() != null)
                        {
                            decline_incoming_av_call()
                        }
                    }
                )
                Spacer(Modifier.width(70.dp))
            }
            Row()
            {
                Spacer(Modifier.size(10.dp))
            }
        }
    }
}

@Composable
private fun IncomingVideoBox(call_state: AVState.CALL_STATUS, videoInProcessor: VideoStreamProcessor)
{
            Column(modifier = Modifier.fillMaxHeight(1.0f)) {
                if (no_call_and_no_group_video(call_state))
                {
                    val painter = painterResource("Tv-test-pattern-146649_640.png")
                    Tooltip(text = "incoming Video") {
                        Image(
                            modifier = Modifier.fillMaxWidth(VIDEO_IN_BOX_WIDTH_FRACTION_SMALL)
                                .padding(5.dp)
                                .weight(80.0f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, color = Color.Gray, RoundedCornerShape(10.dp)),
                            alpha = VIDEO_PLACEHOLDER_ALPHA,
                            contentScale = ContentScale.Crop,
                            painter = painter,
                            contentDescription = "incoming Video"
                        )
                    }
                } else
                {
                    if (avstatestorecallstate.state.video_in_popout)
                    {
                        IconButton(
                            modifier = Modifier.fillMaxWidth(VIDEO_IN_BOX_WIDTH_FRACTION_SMALL)
                                .padding(5.dp)
                                .weight(80.0f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, color = Color.Gray, RoundedCornerShape(10.dp)),
                            icon = Icons.Filled.Check,
                            iconTint = DELIVERY_CHECKMARK_COLOR,
                            enabled = false,
                            iconSize = 20.dp,
                            contentDescription = "Video in popout Window",
                            onClick = {}
                        )
                    } else
                    {
                        VideoBox(
                            processor = videoInProcessor,
                            modifier = Modifier.fillMaxWidth(VIDEO_IN_BOX_WIDTH_FRACTION_SMALL)
                                    .padding(5.dp)
                                    .weight(80.0f)
                        )
                    }
                }
                val current_vplayfps_state by avstatestorevplayfpsstate.stateFlow.collectAsState()
                /*
    // !! IMPORTANT !!
    // because for some reason the whole UI and all chat messages will repaint when this
    // element changes. i do not know why :-(
    Text(if (current_vplayfps_state.videoplayfps_state == 0) "" else (" fps: " + current_vplayfps_state.videoplayfps_state),
        fontSize = 11.sp,
        modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
        maxLines = 1)
    // !! IMPORTANT !!
    // because for some reason the whole UI and all chat messages will repaint when this
    // element changes. i do not know why :-(
    Text(if (current_vplayfps_state.videocap_dec_bitrate == 0) "" else (" BR: " + current_vplayfps_state.videocap_dec_bitrate),
        fontSize = 11.sp,
        modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
        maxLines = 1)
    */
                // !! IMPORTANT !!
                // because for some reason the whole UI and all chat messages will repaint when this
                // element changes. i do not know why :-(
                Text(" " + current_vplayfps_state.incomingResolution,
                    fontSize = 11.sp,
                    modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                    maxLines = 1)
            }
}

// the small option icons between the two video boxes
val CALL_OPTION_ICON_SIZE = 18.dp
val CALL_OPTION_ICON_SIDE_PADDING = 5.dp
val CALL_OPTION_ICON_TOP_PADDING = 3.dp
val CALL_STOP_ICON_SIZE = 36.dp
// an option that is switched on is drawn in this color, otherwise in the other one
val CALL_OPTION_ON_COLOR = Color.Red
val CALL_OPTION_OFF_COLOR = Color.DarkGray
// the video quality has four steps: 0 (low) to 3 (super high)
const val VIDEO_BITRATE_MODE_COUNT = 4
val VIDEO_BITRATE_MODE_COLORS = listOf(Color.DarkGray, Color.Green, Color.Red, Color(0xFFF900FF))

/**
 * Options are saved as the numbers 0 (off) and 1 (on). This returns the other one.
 */
fun toggled_zero_one(value: Int): Int
{
    if (value == 0)
    {
        return 1
    }
    return 0
}

/**
 * The color of an option icon for an option that is saved as 0 (off) or 1 (on).
 */
fun call_option_color(value: Int): Color
{
    if (value == 1)
    {
        return CALL_OPTION_ON_COLOR
    }
    return CALL_OPTION_OFF_COLOR
}

/**
 * One small clickable option icon with a tooltip.
 * Without [tint] the icon has the normal icon color.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CallOptionIcon(tooltip: String, icon: ImageVector, tint: Color = LocalContentColor.current.copy(alpha = LocalContentAlpha.current), onClick: () -> Unit)
{
    Tooltip(text = tooltip) {
        Icon(
            modifier = Modifier
                .padding(start = CALL_OPTION_ICON_SIDE_PADDING, end = CALL_OPTION_ICON_SIDE_PADDING, top = CALL_OPTION_ICON_TOP_PADDING)
                .size(CALL_OPTION_ICON_SIZE)
                .combinedClickable(onClick = onClick),
            imageVector = icon,
            contentDescription = tooltip,
            tint = tint
        )
    }
}

/**
 * The option icons between the incoming video and our own video,
 * and the red button that ends a running call.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CallOptionIcons()
{
    // HINT: the options live in MainActivity (PREF__...). These copies only make the icons redraw.
    var audio_filter_current_value by remember { mutableStateOf(PREF__audio_input_filter) }
    var video_force_mjpeg_value by remember { mutableStateOf(PREF__v4l2_capture_force_mjpeg) }
    var do_not_sync_av_value by remember { mutableStateOf(PREF__do_not_sync_av) }
    var video_bitrate_mode_value by remember { mutableStateOf(PREF__video_bitrate_mode) }
    var h265_encoder by remember { mutableStateOf(false) }

    Row() {
        Column {
            CallOptionIcon(tooltip = "toggle large incoming video size", icon = Icons.Default.Fullscreen, onClick = {
                avstatestorecallstate.video_in_popout_update(!avstatestorecallstate.state.video_in_popout)
            })
            CallOptionIcon(tooltip = "enable Noise Suppresion on audio capture", icon = Icons.Default.NoiseAware,
                tint = call_option_color(audio_filter_current_value), onClick = {
                    PREF__audio_input_filter = toggled_zero_one(PREF__audio_input_filter)
                    audio_filter_current_value = PREF__audio_input_filter
                    AVActivity.ffmpegav_apply_audio_filter(PREF__audio_input_filter)
                })
            CallOptionIcon(tooltip = "force MJPEG on video capture", icon = Icons.Default.RawOff,
                tint = call_option_color(video_force_mjpeg_value), onClick = {
                    PREF__v4l2_capture_force_mjpeg = toggled_zero_one(PREF__v4l2_capture_force_mjpeg)
                    video_force_mjpeg_value = PREF__v4l2_capture_force_mjpeg
                })
            CallOptionIcon(tooltip = "force AV sync OFF", icon = Icons.Default.LinkOff,
                tint = call_option_color(do_not_sync_av_value), onClick = {
                    PREF__do_not_sync_av = toggled_zero_one(PREF__do_not_sync_av)
                    do_not_sync_av_value = PREF__do_not_sync_av
                    MainActivity.tox_set_do_not_sync_av(PREF__do_not_sync_av)
                    println("tox_set_do_not_sync_av:2: " + PREF__do_not_sync_av)
                })
            CallOptionIcon(tooltip = "toggle video capture quality", icon = Icons.Default.HighQuality,
                tint = VIDEO_BITRATE_MODE_COLORS[video_bitrate_mode_value.coerceIn(0, VIDEO_BITRATE_MODE_COUNT - 1)], onClick = {
                    // HINT: go to the next quality step, after the last step start again with the first
                    var next_mode = PREF__video_bitrate_mode + 1
                    if ((next_mode >= VIDEO_BITRATE_MODE_COUNT) || (next_mode < 0))
                    {
                        next_mode = 0
                    }
                    PREF__video_bitrate_mode = next_mode
                    video_bitrate_mode_value = PREF__video_bitrate_mode
                    try
                    {
                        if (!savepathstore.isEnabled())
                        {
                            set_toxav_video_sending_quality(PREF__video_bitrate_mode)
                        }
                    }
                    catch (_: java.lang.Exception)
                    {
                    }
                })
            val current_callstate3 by avstatestorecallstate.stateFlow.collectAsState()
            if (current_callstate3.call_state == AVState.CALL_STATUS.CALL_STATUS_CALLING)
            {
                Icon(modifier = Modifier.size(CALL_STOP_ICON_SIZE)
                    .align(Alignment.CenterHorizontally)
                    .combinedClickable(
                        onClick = {
                            val friendnum = tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get())
                            Log.i(TAG, "ffmpeg_devices_stop:002")
                            avstatestore.state.ffmpeg_devices_stop()
                            MainActivity.toxav_call_control(friendnum, ToxVars.TOXAV_CALL_CONTROL.TOXAV_CALL_CONTROL_CANCEL.value)
                            MainActivity.on_call_ended_actions()
                        }),
                    imageVector = Icons.Filled.Cancel,
                    tint = Color.Red,
                    contentDescription = "stop Call")
            }
        }
        Column {
            var h265_color = CALL_OPTION_OFF_COLOR
            if (h265_encoder)
            {
                h265_color = CALL_OPTION_ON_COLOR
            }
            CallOptionIcon(tooltip = "toggle H265 video encoder", icon = Icons.Default.VideoLabel, tint = h265_color, onClick = {
                h265_encoder = h265_encoder.not()
                var codec = ToxVars.TOXAV_ENCODER_CODEC_USED_VALUE.TOXAV_ENCODER_CODEC_USED_VP8
                if (h265_encoder)
                {
                    codec = ToxVars.TOXAV_ENCODER_CODEC_USED_VALUE.TOXAV_ENCODER_CODEC_USED_H265
                }
                toxav_option_set(
                    tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get()),
                    ToxVars.TOXAV_OPTIONS_OPTION.TOXAV_ENCODER_CODEC_USED.value.toLong(),
                    codec.value.toLong())
            })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OwnVideoBox(call_state: AVState.CALL_STATUS)
{
            Column {
                Spacer(modifier = Modifier.height(5.dp))
                var video_out_box_width by remember { mutableStateOf(VIDEO_OUT_BOX_WIDTH_SMALL) }
                var video_out_box_height by remember { mutableStateOf(VIDEO_OUT_BOX_HEIGHT_SMALL) }
                var video_out_box_small by remember { mutableStateOf(true) }
                if (call_state == AVState.CALL_STATUS.CALL_STATUS_NONE)
                {
                    val painter = painterResource("Tv-test-pattern-146649_640.png")
                    Tooltip(text = "own Video") {
                        Image(
                            modifier = Modifier.size(video_out_box_width, video_out_box_height)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, color = Color.Gray, RoundedCornerShape(10.dp)),
                            alpha = VIDEO_PLACEHOLDER_ALPHA,
                            contentScale = ContentScale.Crop,
                            painter = painter,
                            contentDescription = "own Video"
                        )
                    }
                } else
                {
                    VideoManager.outgoingProcessor?.let {
                        VideoBox(
                            processor = it,
                            backgroundColor = Color(VIDEO_BOX_BG_COLOR.red, VIDEO_BOX_BG_COLOR.green, VIDEO_BOX_BG_COLOR.blue),
                            modifier = Modifier.size(video_out_box_width, video_out_box_height)
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        if (video_out_box_small)
                                        {
                                            video_out_box_width = VIDEO_OUT_BOX_WIDTH_BIG
                                            video_out_box_height = VIDEO_OUT_BOX_HEIGHT_BIG
                                        } else
                                        {
                                            video_out_box_width = VIDEO_OUT_BOX_WIDTH_SMALL
                                            video_out_box_height = VIDEO_OUT_BOX_HEIGHT_SMALL
                                        }
                                        video_out_box_small = !video_out_box_small
                                        Log.i(TAG, "update1: " + video_out_box_small)
                                    }
                                )
                        )
                    }
                }
                val current_vicfps_state by avstatestorevcapfpsstate.stateFlow.collectAsState()
                /*
    // !! IMPORTANT !!
    // because for some reason the whole UI and all chat messages will repaint when this
    // element changes. i do not know why :-(
    Text(if (current_vicfps_state.videocapfps_state == 0) "" else ("fps: " + current_vicfps_state.videocapfps_state),
        fontSize = 11.sp,
        modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
        maxLines = 1)
    // !! IMPORTANT !!
    // because for some reason the whole UI and all chat messages will repaint when this
    // element changes. i do not know why :-(
    Text(if (current_vicfps_state.videocap_enc_bitrate == 0) "" else (" BR: " + current_vicfps_state.videocap_enc_bitrate),
        fontSize = 11.sp,
        modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
        maxLines = 1)
    */
                // !! IMPORTANT !!
                // because for some reason the whole UI and all chat messages will repaint when this
                // element changes. i do not know why :-(
                Text("" + current_vicfps_state.sourceResolution,
                    fontSize = 11.sp,
                    modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                    maxLines = 1)
                // !! IMPORTANT !!
                // because for some reason the whole UI and all chat messages will repaint when this
                // element changes. i do not know why :-(
                Text("" + current_vicfps_state.sourceFormat,
                    fontSize = 11.sp,
                    modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                    maxLines = 1)
            }
}

// a group video counts as "running" until no video frame came in for this long
const val NGC_VIDEO_IDLE_AFTER_MS = 2000L

/**
 * True if there is no call and no group video right now. Then the video
 * boxes show the test picture and the audio level bars are hidden.
 */
fun no_call_and_no_group_video(call_state: AVState.CALL_STATUS): Boolean
{
    val no_call = (call_state == AVState.CALL_STATUS.CALL_STATUS_NONE)
    val group_video_idle = ((ngc_video_frame_last_incoming_ts + NGC_VIDEO_IDLE_AFTER_MS) < System.currentTimeMillis())
    return (no_call && group_video_idle)
}
