@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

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
        AVState.CALL_STATUS.CALL_STATUS_NONE,
        AVState.CALL_STATUS.CALL_STATUS_CALLING,
        AVState.CALL_STATUS.CALL_STATUS_ENDING ->
        {
            Row(modifier = Modifier.randomDebugBorder().padding(3.dp)) {
                var video_in_box_width by remember { mutableStateOf(VIDEO_IN_BOX_WIDTH_SMALL) }
                var video_in_box_height by remember { mutableStateOf(VIDEO_IN_BOX_HEIGHT_SMALL) }
                val video_in_box_small by remember { mutableStateOf(true) }
                val video_in_box_width_fraction by remember { mutableStateOf(VIDEO_IN_BOX_WIDTH_FRACTION_SMALL) }
                var h265_encoder by remember { mutableStateOf(false) }
                Column(modifier = Modifier.fillMaxHeight(1.0f)) {
                    if ((current_callstate2.call_state == AVState.CALL_STATUS.CALL_STATUS_NONE) &&
                        ((ngc_video_frame_last_incoming_ts + 2000) < System.currentTimeMillis()))
                    {
                        val painter = painterResource("Tv-test-pattern-146649_640.png")
                        Tooltip(text = "incoming Video") {
                            Image(
                                modifier = Modifier.fillMaxWidth(video_in_box_width_fraction)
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
                                modifier = Modifier.fillMaxWidth(video_in_box_width_fraction)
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
                                modifier = Modifier.fillMaxWidth(video_in_box_width_fraction)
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
                Row() {
                    val aux_icons_start_padding = 5.dp
                    val aux_icons_end_padding = 5.dp
                    val aux_icons_top_padding = 3.dp
                    val aux_icons_size = 18.dp
                    Column {
                        Tooltip(text = "toggle large incoming video size") {
                            Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                onClick = {
                                    avstatestorecallstate.video_in_popout_update(!avstatestorecallstate.state.video_in_popout)
                                    /*
                        if (video_in_box_small)
                        {
                            video_in_box_width = VIDEO_IN_BOX_WIDTH_BIG
                            video_in_box_height = VIDEO_IN_BOX_HEIGHT_BIG
                            main_top_tab_height = VIDEO_IN_BOX_HEIGHT_BIG
                            video_in_box_width_fraction = VIDEO_IN_BOX_WIDTH_FRACTION_BIG
                        } else
                        {
                            video_in_box_width = VIDEO_IN_BOX_WIDTH_SMALL
                            video_in_box_height = VIDEO_IN_BOX_HEIGHT_SMALL
                            main_top_tab_height = MAIN_TOP_TAB_HEIGHT
                            video_in_box_width_fraction = VIDEO_IN_BOX_WIDTH_FRACTION_SMALL
                        }
                        video_in_box_small = video_in_box_small.not()
                        Log.i(TAG, "update3: " + video_in_box_small)
                        */
                                }), imageVector = Icons.Default.Fullscreen,
                                contentDescription = "toggle large incoming video size"
                            )
                        }
                        var audio_filter_current_value by remember { mutableStateOf(PREF__audio_input_filter) }
                        Tooltip(text = "enable Noise Suppresion on audio capture") {
                            Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                onClick = {
                                    if (PREF__audio_input_filter == 0)
                                    {
                                        PREF__audio_input_filter = 1
                                    } else
                                    {
                                        PREF__audio_input_filter = 0
                                    }
                                    audio_filter_current_value = PREF__audio_input_filter
                                    AVActivity.ffmpegav_apply_audio_filter(PREF__audio_input_filter)
                                }),
                                imageVector = Icons.Default.NoiseAware,
                                contentDescription = "enable Noise Suppresion on audio capture",
                                tint = if (audio_filter_current_value == 1) Color.Red else Color.DarkGray)
                        }
                        var video_force_mjpeg_value by remember { mutableStateOf(PREF__v4l2_capture_force_mjpeg) }
                        Tooltip(text = "force MJPEG on video capture") {
                            Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                onClick = {
                                    if (PREF__v4l2_capture_force_mjpeg == 0)
                                    {
                                        PREF__v4l2_capture_force_mjpeg = 1
                                    } else
                                    {
                                        PREF__v4l2_capture_force_mjpeg = 0
                                    }
                                    video_force_mjpeg_value = PREF__v4l2_capture_force_mjpeg
                                }),
                                imageVector = Icons.Default.RawOff,
                                contentDescription = "force MJPEG on video capture",
                                tint = if (video_force_mjpeg_value == 1) Color.Red else Color.DarkGray)
                        }
                        var do_not_sync_av_value by remember { mutableStateOf(PREF__do_not_sync_av) }
                        Tooltip(text = "force AV sync OFF") {
                            Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                onClick = {
                                    if (PREF__do_not_sync_av == 0)
                                    {
                                        PREF__do_not_sync_av = 1
                                    } else
                                    {
                                        PREF__do_not_sync_av = 0
                                    }
                                    do_not_sync_av_value = PREF__do_not_sync_av
                                    MainActivity.tox_set_do_not_sync_av(PREF__do_not_sync_av)
                                    println("tox_set_do_not_sync_av:2: " + PREF__do_not_sync_av)
                                }),
                                imageVector = Icons.Default.LinkOff,
                                contentDescription = "force AV sync OFF",
                                tint = if (do_not_sync_av_value == 1) Color.Red else Color.DarkGray)
                        }
                        var video_bitrate_mode_value by remember { mutableStateOf(PREF__video_bitrate_mode) }
                        Tooltip(text = "toggle video capture quality") {
                            Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                onClick = {
                                    if (PREF__video_bitrate_mode == 0)
                                    {
                                        PREF__video_bitrate_mode = 1
                                    } else if (PREF__video_bitrate_mode == 1)
                                    {
                                        PREF__video_bitrate_mode = 2
                                    } else if (PREF__video_bitrate_mode == 2)
                                    {
                                        PREF__video_bitrate_mode = 3
                                    } else // PREF__video_bitrate_mode == 3
                                    {
                                        PREF__video_bitrate_mode = 0
                                    }
                                    video_bitrate_mode_value = PREF__video_bitrate_mode

                                    try
                                    {
                                        if (!savepathstore.isEnabled())
                                        {
                                            set_toxav_video_sending_quality(PREF__video_bitrate_mode)
                                        }
                                    } catch (_: java.lang.Exception)
                                    {
                                    }
                                }),
                                imageVector = Icons.Default.HighQuality,
                                contentDescription = "toggle video capture quality",
                                tint =
                                    if (video_bitrate_mode_value == 0) Color.DarkGray
                                    else if (video_bitrate_mode_value == 1) Color.Green
                                    else if (video_bitrate_mode_value == 2) Color.Red
                                    else Color(0xFFF900FF))
                        }
                        val current_callstate3 by avstatestorecallstate.stateFlow.collectAsState()
                        if (current_callstate3.call_state == AVState.CALL_STATUS.CALL_STATUS_CALLING)
                        {
                            Icon(modifier = Modifier.size(36.dp)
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
                        Tooltip(text = "toggle H265 video encoder") {
                            Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                onClick = {
                                    h265_encoder = h265_encoder.not()
                                    if (h265_encoder)
                                    {
                                        toxav_option_set(
                                            tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get()),
                                            ToxVars.TOXAV_OPTIONS_OPTION.TOXAV_ENCODER_CODEC_USED.value.toLong(),
                                            ToxVars.TOXAV_ENCODER_CODEC_USED_VALUE.TOXAV_ENCODER_CODEC_USED_H265.value.toLong())
                                    } else
                                    {
                                        toxav_option_set(
                                            tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get()),
                                            ToxVars.TOXAV_OPTIONS_OPTION.TOXAV_ENCODER_CODEC_USED.value.toLong(),
                                            ToxVars.TOXAV_ENCODER_CODEC_USED_VALUE.TOXAV_ENCODER_CODEC_USED_VP8.value.toLong())
                                    }
                                }), imageVector = Icons.Default.VideoLabel,
                                tint = if (h265_encoder) Color.Red else Color.DarkGray,
                                contentDescription = "toggle H265 video encoder"
                            )
                        }
                    }
                }
                Column {
                    Spacer(modifier = Modifier.height(5.dp))
                    var video_out_box_width by remember { mutableStateOf(VIDEO_OUT_BOX_WIDTH_SMALL) }
                    var video_out_box_height by remember { mutableStateOf(VIDEO_OUT_BOX_HEIGHT_SMALL) }
                    var video_out_box_small by remember { mutableStateOf(true) }
                    if (current_callstate2.call_state == AVState.CALL_STATUS.CALL_STATUS_NONE)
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
        }
    }
}
